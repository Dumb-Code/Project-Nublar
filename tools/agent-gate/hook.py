"""Agent gate for Project Nublar: Claude Code hook modes and the same build gate as a plain command.

Usage (the hook input JSON arrives on stdin):
  python hook.py command    PreToolUse on Bash and PowerShell
  python hook.py path       PreToolUse on Edit, Write and NotebookEdit
  python hook.py handback   PreToolUse on SubagentHandback
  python hook.py loaded     InstructionsLoaded
  python hook.py check [--dir PATH]
                            the gate without a hook, for the controller and the Codex lane

The gate (GATE_TASKS) compiles common and both loaders, runs the unit tests, and runs every
module's formatter check (spotlessCheck) and Checkstyle (checkstyleMain, checkstyleTest). The
last two cover only Java files added after the formatter's baseline commit. Check mode first
runs the formatter (spotlessApply, FORMAT_TASKS) in every module, because the Codex sandbox
cannot run it.

Shell command matching is best effort, as the Claude Code hook documentation says: a shell can
build a command in ways a small tokenizer cannot see. Out of scope: eval, backtick and $( )
command substitution inside quotes, aliases, functions, variables that hold a command, and
scripts that the command runs. The rules stay narrow, so they stop the plain spellings of the
forbidden commands without blocking ordinary ones.

The hook modes fail open on an internal error that happens before a build result is known: they
print nothing to stdout, write one line to stderr and exit 0. Once a gate build has failed, only
the third-strike rule can turn that into an allow. A deny is a PreToolUse JSON decision on stdout
with exit code 0.

Test seams (environment variables):
  AGENT_GATE_GRADLE   replaces the Gradle wrapper: a JSON list of words or a plain command line
  AGENT_GATE_TIMEOUT  replaces the Gradle time limit (480 s in handback, 1,500 s in check)
  AGENT_GATE_FALLBACK_DIR  replaces <temp>/nublar-agent-gate, the strike store used when
                      build/agent-gate/ cannot be written
"""

import argparse
import hashlib
import json
import os
import re
import shlex
import signal
import subprocess
import sys
import tempfile
import time
import uuid
from pathlib import Path

HANDBACK_TIMEOUT_SECONDS = 480  # the hook itself is cut off at 600 s
CHECK_TIMEOUT_SECONDS = 1500
DAEMON_IDLE_MS = 10 * 60 * 1000
FAILURES_BEFORE_ALLOW = 3
PASSES_MAX = 50
EXCERPT_MAX_LINES = 60
HISTORY_MAX = 20
LOADED_LOG_MAX_LINES = 5000
LOADED_LOG_TRIM_BYTES = 256 * 1024
BUILDER_AGENT_TYPE = "nublar-builder"
LAUNCHER = "tools/client-gametest/run_on_hidden_desktop.py"
JDK25_FOLDER = "eclipse_adoptium-25-amd64-windows.2"
# The gate compiles common and both loaders, runs the unit tests, and runs the formatter check and
# Checkstyle of every module. Those two check only Java files added after the baseline commit in
# gradle/quality/format-baseline.txt, so a builder's badly formatted new file is refused here.
MODULES = ("common", "nublar-gui", "fabric", "neoforge")
GATE_TASKS = ((":common:compileJava", ":common:compileTestJava", ":fabric:compileJava",
               ":neoforge:compileJava", ":common:test")
              + tuple(f":{module}:spotlessCheck" for module in MODULES)
              + tuple(f":{module}:{task}" for module in MODULES
                      for task in ("checkstyleMain", "checkstyleTest")))
# Check mode runs these first, so a builder that could not run the formatter (the Codex sandbox)
# is not failed for format alone. The hook modes do not: a Claude builder formats its own work.
FORMAT_TASKS = tuple(f":{module}:spotlessApply" for module in MODULES)

CLIENT_GAMETEST_REASON = (
    "Never run the Gradle task runClientGameTest directly: its game window opens on the lead's "
    f"screen. Run the client GameTests only through the hidden-desktop launcher {LAUNCHER} "
    "with tools/client-gametest/run_client_gametest.cmd (see the run-package skill, Agent playtest)."
)
SUBAGENT_GIT_REASON = "Subagents never push, merge or delete a branch. Put it in your report."
GATE_FAILED_PREFIX = "Agent gate failed: fix this before you report."

GRADLE_NAMES = {"gradlew", "gradlew.bat", "gradlew.cmd", "gradle", "gradle.bat", "gradle.cmd"}
ECHO_NAMES = {"echo", "printf", "write-output", "write-host"}
SHELL_KEYWORDS = {"then", "do", "else", "elif", "if", "while", "until", "{", "!", "time", "nohup",
                  "command", "exec", "call"}
SHELL_NAMES = {"bash", "sh", "zsh", "dash"}
POWERSHELL_NAMES = {"powershell", "pwsh"}
# Options of the prefix programs that take the next word as their value.
ENV_VALUE_OPTIONS = {"-u", "--unset", "-C", "--chdir", "-S", "--split-string"}
SUDO_VALUE_OPTIONS = {"-u", "-g", "-h", "-p", "-C", "-D", "-r", "-t", "-U", "-T", "-R",
                      "--user", "--group", "--host", "--prompt", "--close-from", "--chdir",
                      "--role", "--type", "--other-user", "--command-timeout", "--chroot"}
TIMEOUT_VALUE_OPTIONS = {"-k", "-s", "--kill-after", "--signal"}
GIT_OPTIONS_WITH_VALUE = {"-C", "-c", "--git-dir", "--work-tree", "--namespace", "--config-env", "--super-prefix"}
# git branch options that read the next word as their value, so a value such as -committerdate is not a flag.
BRANCH_OPTIONS_WITH_VALUE = {"--sort", "--format", "--contains", "--no-contains", "--merged", "--no-merged",
                             "--points-at", "--set-upstream-to", "-u"}
GH_OPTIONS_WITH_VALUE = {"-R", "--repo"}
CLIENT_GAMETEST_WORDS = ("run", "Client", "Game", "Test")
NESTING_LIMIT = 3

JAVAC_ERROR = re.compile(r"\.java:\d+: error:")
CHECKSTYLE_ERROR = re.compile(r"\[ant:checkstyle\] \[ERROR\]")
TEST_FAILED = re.compile(r"^\S.* > .+ FAILED\s*$")


class GitNotFound(Exception):
    pass


# ---------------------------------------------------------------- hook input and output

def read_input():
    return json.loads(sys.stdin.buffer.read().decode("utf-8-sig"))


def deny(reason):
    say(json.dumps({"hookSpecificOutput": {
        "hookEventName": "PreToolUse",
        "permissionDecision": "deny",
        "permissionDecisionReason": reason,
    }}))


def is_subagent(data):
    return bool(data.get("agent_type"))


def warn(text):
    try:
        sys.stderr.write(f"agent-gate: {text}\n")
    except Exception:
        try:
            sys.stderr.buffer.write(f"agent-gate: {text}\n".encode("ascii", "backslashreplace"))
        except Exception:
            pass


# ---------------------------------------------------------------- shell tokenizer

def split_commands(text, escape):
    """Splits a command line into simple commands: lists of words with the quotes removed.

    Separators: && || ; | & newline ( ). `escape` is the escape character: a backslash for
    Bash, a backtick for PowerShell, None for cmd.exe. A redirection (> < 2>&1) ends a word but
    not a command. A Bash here-document body is skipped up to its closing word, and a PowerShell
    here-string (@' '@, @" "@) is one word, so the text inside them is never read as commands.
    """
    commands, words, word = [], [], None
    heredocs = []  # (closing word, strip leading tabs) still to skip at the next newline
    i, n = 0, len(text)
    bash = escape == "\\"

    def end_word():
        nonlocal word
        if word is not None:
            words.append("".join(word))
            word = None

    def end_command():
        nonlocal words
        end_word()
        if words:
            commands.append(words)
        words = []

    def add(part):
        nonlocal word
        word = (word or []) + [part]

    while i < n:
        c = text[i]
        if escape and c == escape and i + 1 < n:
            if text[i + 1] != "\n":
                add(text[i + 1])
            i += 2
            continue
        if not bash and escape and c == "@" and word is None and text[i + 1:i + 2] in ("'", '"'):
            quote = text[i + 1]
            close = text.find("\n" + quote + "@", i + 2)
            close = n if close < 0 else close
            add(text[i + 2:close])
            i = close + 3
            continue
        if c == "'":
            close = text.find("'", i + 1)
            close = n if close < 0 else close
            add(text[i + 1:close])
            i = close + 1
            continue
        if c == '"':
            part, i = read_double_quoted(text, i + 1, escape)
            add(part)
            continue
        if c == "#" and word is None:
            newline = text.find("\n", i)
            i = n if newline < 0 else newline
            continue
        if bash and c == "(" and text[i + 1:i + 2] == "(":
            # Arithmetic, as in $((1<<2)) or ((x<<1)): one word of data, so << there is a shift.
            close = arithmetic_end(text, i)
            add(text[i:close])
            i = close
            continue
        if bash and text.startswith("<<<", i):
            end_word()  # a here-string: the next word is data, not a here-document
            i += 3
            continue
        if bash and text.startswith("<<", i):
            end_word()
            i, delimiter, strip_tabs = read_heredoc_word(text, i + 2)
            if delimiter:
                heredocs.append((delimiter, strip_tabs))
            continue
        if c in " \t\r":
            end_word()
        elif c == "&" and ((i > 0 and text[i - 1] in "<>") or (i + 1 < n and text[i + 1] == ">")):
            add(c)
        elif c in "<>":
            end_word()
        elif c == "\n":
            end_command()
            i = skip_heredoc_bodies(text, i + 1, heredocs)
            heredocs = []
            continue
        elif c in ";|&()":
            end_command()
        else:
            add(c)
        i += 1
    end_command()
    return commands


def read_heredoc_word(text, i):
    """Reads the closing word after << (or <<-). Returns (next index, word, strip leading tabs)."""
    n = len(text)
    strip_tabs = text[i:i + 1] == "-"
    if strip_tabs:
        i += 1
    while i < n and text[i] in " \t":
        i += 1
    parts = []
    while i < n and text[i] not in " \t\r\n;|&<>()":
        c = text[i]
        if c in "'\"":
            close = text.find(c, i + 1)
            close = n if close < 0 else close
            parts.append(text[i + 1:close])
            i = close + 1
        elif c == "\\" and i + 1 < n:
            parts.append(text[i + 1])
            i += 2
        else:
            parts.append(c)
            i += 1
    return i, "".join(parts), strip_tabs


def arithmetic_end(text, i):
    """Index just after the )) that closes the (( at i; the end of the text if it never closes."""
    depth, n = 0, len(text)
    while i < n:
        if text[i] == "(":
            depth += 1
        elif text[i] == ")":
            depth -= 1
            if depth == 0:
                return i + 1
        i += 1
    return n


def skip_heredoc_bodies(text, i, heredocs):
    """Skips each pending here-document body, line by line, up to its closing word. A body whose
    closing word never appears is not skipped: the lines after it are read as commands."""
    n = len(text)
    for delimiter, strip_tabs in heredocs:
        j = i
        while j < n:
            end = text.find("\n", j)
            end = n if end < 0 else end
            line = text[j:end].rstrip("\r")
            j = end + 1
            if (line.lstrip("\t") if strip_tabs else line) == delimiter:
                i = min(j, n)
                break
        else:
            return i
    return i


def read_double_quoted(text, i, escape):
    """Reads a double-quoted string from just after its opening quote; returns (text, next index)."""
    out, n = [], len(text)
    while i < n and text[i] != '"':
        c = text[i]
        if escape == "\\" and c == "\\" and i + 1 < n and text[i + 1] in '$`"\\\n':
            out.append(text[i + 1])
            i += 2
        elif escape == "`" and c == "`" and i + 1 < n:
            out.append(text[i + 1])
            i += 2
        else:
            out.append(c)
            i += 1
    return "".join(out), i + 1


def base_name(word):
    name = word.replace("\\", "/").rstrip("/").rsplit("/", 1)[-1].lower()
    return name[:-4] if name.endswith(".exe") else name


def skip_options(words, i, value_options):
    """Skips the options that follow a prefix program; returns the index after them."""
    while i < len(words) and words[i].startswith("-") and words[i] != "-":
        option = words[i]
        i += 1
        if option == "--":
            break
        if option in value_options:
            i += 1
    return i


def command_word_index(words):
    """Index of the program word, after variable assignments, shell keywords and prefix programs
    such as env, sudo and timeout with their options."""
    i = 0
    while i < len(words):
        word = words[i]
        name = base_name(word)
        if re.match(r"^[A-Za-z_][A-Za-z0-9_]*=", word) or name in SHELL_KEYWORDS:
            i += 1
        elif name == "env":
            i = skip_options(words, i + 1, ENV_VALUE_OPTIONS)
        elif name == "sudo":
            i = skip_options(words, i + 1, SUDO_VALUE_OPTIONS)
        elif name == "timeout":
            i = skip_options(words, i + 1, TIMEOUT_VALUE_OPTIONS)
            if i < len(words) and re.match(r"^\d+(\.\d+)?[smhd]?$", words[i]):
                i += 1
        else:
            return i
    return None


def nested_command_line(words, index):
    """The command text that a shell wrapper (cmd /c, bash -c, powershell -Command) runs, or None."""
    name = base_name(words[index])
    rest = words[index + 1:]
    for j, word in enumerate(rest):
        lowered = word.lower()
        if name == "cmd" and lowered in ("/c", "/k"):
            return " ".join(rest[j + 1:]), None
        if name in SHELL_NAMES and re.match(r"^-[a-z]*c[a-z]*$", word) and j + 1 < len(rest):
            return rest[j + 1], "\\"
        if name in POWERSHELL_NAMES and len(lowered) >= 2 and "-command".startswith(lowered):
            return " ".join(rest[j + 1:]), "`"
    return None


def all_commands(text, escape, depth=0):
    """Every simple command in the text, including the ones inside shell wrappers."""
    for words in split_commands(text, escape):
        yield words
        index = command_word_index(words)
        if index is not None and depth < NESTING_LIMIT:
            nested = nested_command_line(words, index)
            if nested:
                yield from all_commands(nested[0], nested[1], depth + 1)


# ---------------------------------------------------------------- command rules

def is_client_gametest_task(arg):
    """True for runClientGameTest, any project path to it, and Gradle's camel-case abbreviations
    of it that reach at least the word Game (such as rCGT); runClient is a different task."""
    name = arg.rsplit(":", 1)[-1]
    if name.lower() == "runclientgametest":
        return True
    parts = re.findall(r"[a-z0-9]+|[A-Z][a-z0-9]*", name)
    if "".join(parts) != name or not 3 <= len(parts) <= len(CLIENT_GAMETEST_WORDS):
        return False
    return all(target.startswith(part) for part, target in zip(parts, CLIENT_GAMETEST_WORDS))


def runs_client_gametest(words):
    for i, word in enumerate(words):
        if base_name(word) in GRADLE_NAMES:
            skip_next = False
            for arg in words[i + 1:]:
                if skip_next:
                    skip_next = False
                elif arg in ("-x", "--exclude-task"):
                    skip_next = True
                elif not arg.startswith("-") and is_client_gametest_task(arg):
                    return True
            return False
    return False


def git_subcommand(words, index):
    i = index + 1
    while i < len(words):
        word = words[i]
        if word in GIT_OPTIONS_WITH_VALUE:
            i += 2
        elif word.startswith("-"):
            i += 1
        else:
            return word.lower(), words[i + 1:]
    return None, []


def is_branch_delete(args):
    i = 0
    while i < len(args):
        arg = args[i]
        i += 1
        if arg == "--":
            return False
        if arg in BRANCH_OPTIONS_WITH_VALUE:
            i += 1
        elif arg.startswith("--"):
            if len(arg) >= 4 and "--delete".startswith(arg):
                return True
        elif arg.startswith("-"):
            for letter in arg[1:]:
                if letter in "dD":
                    return True
                if letter == "u":  # -u takes the rest of the word, or the next word, as its value
                    if arg.endswith("u"):
                        i += 1
                    break
    return False


def forbidden_git(words, index):
    """git push, git pull and git merge (any form; not merge-base or mergetool), and branch deletion."""
    sub, args = git_subcommand(words, index)
    return sub in ("push", "pull", "merge") or (sub == "branch" and is_branch_delete(args))


def forbidden_gh(words, index):
    """gh pr merge, with any options."""
    plain, i = [], index + 1
    while i < len(words) and len(plain) < 2:
        word = words[i]
        if word in GH_OPTIONS_WITH_VALUE:
            i += 2
            continue
        if not word.startswith("-"):
            plain.append(word.lower())
        i += 1
    return plain == ["pr", "merge"]


def mode_command(data):
    tool_input = data.get("tool_input") or {}
    text = tool_input.get("command")
    if not isinstance(text, str) or not text.strip():
        return
    escape = "`" if data.get("tool_name") == "PowerShell" else "\\"
    subagent = is_subagent(data)
    for words in all_commands(text, escape):
        index = command_word_index(words)
        if index is None:
            continue
        program = base_name(words[index])
        if program in ECHO_NAMES:
            continue
        if runs_client_gametest(words):
            deny(CLIENT_GAMETEST_REASON)
            return
        if subagent and ((program == "git" and forbidden_git(words, index))
                         or (program == "gh" and forbidden_gh(words, index))):
            deny(SUBAGENT_GIT_REASON)
            return


# ---------------------------------------------------------------- path rule

PROTECTED_PLACES = (".claude", "CLAUDE.md", "docs/plan", "tools/plan-tracker")


def repository_of(path):
    """(top level, common git folder) of the checkout that holds the path, found from the .git
    marker without running git; a worktree's .git file points at the main repository."""
    path = Path(path)
    for folder in (path, *path.parents):
        marker = folder / ".git"
        if marker.is_dir():
            return folder, os.path.normcase(str(marker.resolve()))
        if marker.is_file():
            text = marker.read_text(encoding="utf-8", errors="replace").strip()
            if not text.startswith("gitdir:"):
                return None, None
            gitdir = Path(text[len("gitdir:"):].strip())
            gitdir = gitdir if gitdir.is_absolute() else folder / gitdir
            common_file = gitdir / "commondir"
            common = gitdir / common_file.read_text(encoding="utf-8").strip() if common_file.is_file() else gitdir
            return folder, os.path.normcase(str(common.resolve()))
    return None, None


def plain_windows_path(target):
    """Drops a \\\\?\\ prefix and NTFS stream suffixes (CLAUDE.md::$DATA is CLAUDE.md).
    UNC spellings of a local drive (\\\\localhost\\c$\\...) are out of scope."""
    if os.name != "nt":
        return target
    for prefix in ("\\\\?\\", "//?/"):
        if target.startswith(prefix) and not target[len(prefix):].upper().startswith("UNC"):
            target = target[len(prefix):]
    drive, rest = os.path.splitdrive(target)
    parts = re.split(r"[\\/]", rest)
    return drive + "\\".join(part.split(":", 1)[0] for part in parts)


def real_path(full):
    """The path with junctions and symbolic links resolved through its nearest existing parent."""
    existing, tail = full, []
    while not os.path.exists(existing):
        parent = os.path.dirname(existing)
        if parent == existing:
            return full
        tail.insert(0, os.path.basename(existing))
        existing = parent
    return os.path.join(os.path.realpath(existing), *tail)


def protected_relative_path(full, cwd):
    """The repository-relative path when `full` is a controller-only file, else None.

    The path is resolved inside its own checkout, so a builder in a worktree under
    .claude/worktrees/<name>/ edits its own sources there, and only that worktree's own
    .claude/, CLAUDE.md, docs/plan/ and tools/plan-tracker/ are protected. A path in a
    different repository from the one that holds cwd counts as outside the repo.
    """
    top, common = repository_of(full)
    if top is None:
        return None
    _, cwd_common = repository_of(os.path.abspath(cwd))
    if cwd_common is not None and cwd_common != common:
        return None
    try:
        relative = os.path.relpath(full, top)
    except ValueError:
        return None
    key = os.path.normcase(relative).replace("\\", "/")
    for protected in PROTECTED_PLACES:
        normal = os.path.normcase(protected).replace("\\", "/")
        if key == normal or key.startswith(normal + "/"):
            return relative.replace("\\", "/")
    return None


def mode_path(data):
    if not is_subagent(data):
        return
    tool_input = data.get("tool_input") or {}
    # Edit and Write name the file in file_path; NotebookEdit names it in notebook_path.
    target = tool_input.get("file_path") or tool_input.get("notebook_path")
    if not isinstance(target, str) or not target:
        return
    cwd = data.get("cwd") or os.getcwd()
    full = os.path.normpath(os.path.join(cwd, plain_windows_path(target)))
    # Both the literal path and the real one count: a junction or link must not lead around the rule.
    for candidate in (full, real_path(full)):
        relative = protected_relative_path(candidate, cwd)
        if relative is not None:
            deny(f"{relative} is a controller file (.claude/, the root CLAUDE.md, docs/plan/ and "
                 "tools/plan-tracker/ are off limits to subagents). "
                 "Put this change in your report; the controller makes it.")
            return


# ---------------------------------------------------------------- git and the source stamp

def git(top, *args, stdin_bytes=None):
    try:
        return subprocess.run(["git", "-C", str(top), *args], capture_output=True, check=True,
                              input=stdin_bytes if stdin_bytes is not None else b"").stdout
    except FileNotFoundError as error:
        raise GitNotFound("git was not found on PATH.") from error


def git_paths(top, *args):
    return [p.decode("utf-8") for p in git(top, *args).split(b"\0") if p]


def git_toplevel(folder):
    try:
        out = git(folder, "rev-parse", "--show-toplevel").decode("utf-8").strip()
    except subprocess.CalledProcessError:
        return None
    return Path(out) if out else None


def source_pathspecs(top):
    """Git pathspecs for everything the compile and the unit tests read: the src/ folder of each
    project and included build named in settings.gradle (or, if it names none, of every top-level
    folder that has a src/ folder), the Gradle build inputs, and the two reference pages that
    common/build.gradle declares as test inputs."""
    try:
        settings = (top / "settings.gradle").read_text(encoding="utf-8")
    except OSError:
        settings = ""
    folders = []
    for statement in re.findall(r"^\s*include(?:Build)?\b(.*)$", settings, re.MULTILINE):
        for name in re.findall(r"""['"]([^'"]+)['"]""", statement):
            folder = name.strip(":").replace(":", "/")
            if folder and not folder.startswith("."):
                folders.append(folder)
    if not folders:
        folders = sorted(p.name for p in top.iterdir() if (p / "src").is_dir() and p.name != ".git")
    return [f"{folder}/src/" for folder in folders] + [
        "*.gradle", "gradle.properties", "gradle/", "docs/config-reference.md", "docs/species-data-reference.md"]


def source_file_hashes(top):
    """path -> git blob id for every tracked and untracked-not-ignored source file. The same bytes
    give the same id whether the file is untracked, modified, staged or committed: unchanged files
    use the index entry, and changed and untracked files go through git hash-object, which applies
    git's own line-ending and filter rules."""
    specs = source_pathspecs(top)
    files = {}
    for entry in git_paths(top, "ls-files", "-s", "-z", "--", *specs):
        meta, path = entry.split("\t", 1)
        files[path] = meta.split()[1]
    changed = set(git_paths(top, "ls-files", "-m", "-z", "--", *specs))
    changed.update(git_paths(top, "ls-files", "-o", "--exclude-standard", "-z", "--", *specs))
    on_disk = sorted(p for p in changed if (top / p).is_file())
    for path in changed.difference(on_disk):
        files.pop(path, None)
    if on_disk:
        ids = git(top, "hash-object", "--stdin-paths", stdin_bytes="\n".join(on_disk).encode("utf-8") + b"\n")
        for path, blob in zip(on_disk, ids.decode("ascii").split()):
            files[path] = blob
    return files


def source_stamp(top):
    digest = hashlib.sha256()
    files = source_file_hashes(top)
    for path in sorted(files):
        digest.update(f"{path}\0{files[path]}\n".encode("utf-8"))
    return digest.hexdigest()


# ---------------------------------------------------------------- state files

def load_json(path, valid):
    """The file's JSON when `valid` accepts its shape; otherwise None (missing, corrupt or wrong)."""
    try:
        value = json.loads(Path(path).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None
    return value if valid(value) else None


def save_json(path, value):
    """Writes through a uniquely named temporary file and retries the replace briefly, because a
    concurrent gate or a virus scanner can hold the target open on Windows."""
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary = path.with_name(f"{path.name}.{os.getpid()}.{uuid.uuid4().hex}.tmp")
    try:
        temporary.write_text(json.dumps(value, indent=1, sort_keys=True), encoding="utf-8")
        for attempt in range(20):
            try:
                os.replace(temporary, path)
                return
            except PermissionError:
                if attempt == 19:
                    raise
                time.sleep(0.05)
    finally:
        if temporary.exists():
            temporary.unlink()


def guarded(action, *args):
    """Runs a state write after the build result is known; a failure is reported, never raised."""
    try:
        return action(*args)
    except Exception as error:
        warn(f"state write failed ({type(error).__name__}: {error}); the decision stands.")
        return None


def passes_file(top):
    """Passing stamps live under the git common folder, shared by the main checkout and all its
    worktrees: a pass belongs to the content, not to the folder."""
    common = Path(git(top, "rev-parse", "--git-common-dir").decode("utf-8").strip())
    common = common if common.is_absolute() else top / common
    return common / "agent-gate" / "passes.json"


def is_passes(value):
    return isinstance(value, dict) and isinstance(value.get("passes"), list) and all(
        isinstance(stamp, str) for stamp in value["passes"])


def load_passes(file):
    value = load_json(file, is_passes)
    return value["passes"] if value else []


def store_pass(file, stamp):
    passes = [p for p in load_passes(file) if p != stamp] + [stamp]
    save_json(file, {"passes": passes[-PASSES_MAX:]})


def state_file(top):
    return top / "build" / "agent-gate" / "state.json"


def load_state(top):
    """The folder's own state: failure counts per agent and the run history. A wrong shape is empty."""
    value = load_json(state_file(top), lambda v: isinstance(v, dict)) or {}
    failures = value.get("failures")
    history = value.get("history")
    return {
        "failures": {k: v for k, v in failures.items() if isinstance(k, str) and type(v) is int}
        if isinstance(failures, dict) else {},
        "history": [h for h in history if isinstance(h, dict)] if isinstance(history, list) else [],
    }


def update_state(top, change):
    state = load_state(top)
    change(state)
    save_json(state_file(top), state)


# ---------------------------------------------------------------- the gate

def java_major(home):
    try:
        release = (Path(home) / "release").read_text(encoding="utf-8", errors="replace")
    except (OSError, TypeError):
        return 0
    match = re.search(r'JAVA_VERSION="(\d+)', release)
    return int(match.group(1)) if match else 0


def gradle_environment():
    """The environment with JAVA_HOME on a JDK 25 or later; Gradle for this repo needs it."""
    env = dict(os.environ)
    if java_major(env.get("JAVA_HOME")) >= 25:
        return env
    jdks = Path.home() / ".gradle" / "jdks"
    candidates = [jdks / JDK25_FOLDER]
    if jdks.is_dir():
        candidates += sorted(p for p in jdks.iterdir() if p.is_dir())
    for candidate in candidates:
        if java_major(candidate) == 25:
            env["JAVA_HOME"] = str(candidate)
            break
    return env


def gradle_command(top):
    override = os.environ.get("AGENT_GATE_GRADLE")
    if override:
        return json.loads(override) if override.lstrip().startswith("[") else shlex.split(override)
    if os.name == "nt":
        # A relative path from the working folder needs no quoting for spaces, and the explicit .\ still
        # works when NoDefaultCurrentDirectoryInExePath is set, as it is in Claude Code's shells.
        return ["cmd", "/c", r".\gradlew.bat"]
    return [str(top / "gradlew")]


def daemon_registry(top):
    """A daemon registry folder of the gate's own for this worktree."""
    key = hashlib.sha1(str(Path(top).resolve()).lower().encode("utf-8")).hexdigest()[:12]
    return (Path.home() / ".gradle" / "agent-gate-daemons" / key).as_posix()


def kill_tree(process):
    if os.name == "nt":
        subprocess.run(["taskkill", "/F", "/T", "/PID", str(process.pid)], capture_output=True)
    else:
        os.killpg(process.pid, signal.SIGKILL)


def run_gradle(top, limit, tasks=GATE_TASKS):
    """Returns (exit code or None on timeout, output text)."""
    # A daemon makes repeat gates fast, but the project sets org.gradle.daemon=false and the client
    # GameTest launcher relies on --no-daemon so it never shares a daemon on the visible desktop;
    # so a daemon this gate starts stops itself after 10 idle minutes instead of Gradle's 3 hours.
    # Each worktree gets its own daemon registry: an idle daemon started from another session's sandbox
    # cannot write into this worktree ("fileHashes.lock (Access is denied)").
    args = gradle_command(top) + list(tasks) + [
        "--offline", "--daemon", f"-Dorg.gradle.daemon.idletimeout={DAEMON_IDLE_MS}",
        f"-Dorg.gradle.daemon.registry.base={daemon_registry(top)}", "--continue", "--console=plain"]
    extra = {"creationflags": 0x08000000} if os.name == "nt" else {"start_new_session": True}
    process = subprocess.Popen(args, cwd=str(top), env=gradle_environment(), stdin=subprocess.DEVNULL,
                               stdout=subprocess.PIPE, stderr=subprocess.STDOUT, **extra)
    try:
        out, _ = process.communicate(timeout=limit)
        return process.returncode, out.decode("utf-8", errors="replace")
    except subprocess.TimeoutExpired:
        kill_tree(process)
        try:
            out, _ = process.communicate(timeout=30)
        except subprocess.TimeoutExpired:
            out = b""
        return None, (out or b"").decode("utf-8", errors="replace")


def failure_excerpt(output):
    """Compiler errors, Checkstyle errors, failed tests with their messages, and Gradle's 'What
    went wrong' block (which holds the formatter's file list and diff)."""
    lines = output.splitlines()
    block, in_block = [], False
    for line in lines:
        if line.startswith("* What went wrong:"):
            in_block = True
        elif line.startswith("* Try:"):
            in_block = False
        if in_block:
            block.append(line)
    # Gradle 9 repeats the compiler errors inside 'What went wrong'; then the block alone is enough.
    errors_in_block = any(JAVAC_ERROR.search(line) for line in block)
    picked = []
    for i, line in enumerate(lines):
        if line.startswith("* What went wrong:"):
            break
        if JAVAC_ERROR.search(line) and not errors_in_block:
            picked.extend(lines[i:i + 4])
        elif CHECKSTYLE_ERROR.search(line):
            picked.append(line)
        elif TEST_FAILED.search(line):
            picked.append(line)
            j = i + 1
            while j < len(lines) and j <= i + 6 and lines[j].startswith(("    ", "\t")):
                picked.append(lines[j])
                j += 1
    picked += block
    if not picked:
        picked = lines[-EXCERPT_MAX_LINES:]
    if len(picked) > EXCERPT_MAX_LINES:
        picked = picked[:EXCERPT_MAX_LINES] + ["... (cut; run the gate yourself for the full output)"]
    return "\n".join(picked)


def safe_excerpt(output):
    try:
        return failure_excerpt(output)
    except Exception:
        return "\n".join(output.splitlines()[-EXCERPT_MAX_LINES:])


def store_pass_if_unchanged(top, file, stamp):
    """Stores the pass only when the sources still match the stamp taken before the run."""
    if source_stamp(top) != stamp:
        return "Sources changed while Gradle ran, so this pass was not stored."
    store_pass(file, stamp)
    return ""


def apply_format(top, limit):
    """Runs FORMAT_TASKS unless these sources passed the gate before. Returns a line to print, or
    "". A failed or timed-out formatter is only reported: the gate then judges the files as they are."""
    if source_stamp(top) in load_passes(passes_file(top)):
        return ""
    code, _ = run_gradle(top, limit, FORMAT_TASKS)
    if code is None:
        return "Formatter timed out; the gate checks the files as they are."
    if code != 0:
        return "Formatter failed; the gate checks the files as they are."
    return "Formatter applied (spotlessApply) before the gate."


def run_gate(top, limit, agent_id=None):
    """Runs the full gate (every task in GATE_TASKS: compiles, format, style, unit tests) in `top` unless the
    current source stamp has passed before. Returns (status, message, excerpt): status is skip,
    pass, fail or timeout. Errors before the build result propagate; after it, none do."""
    file = passes_file(top)
    stamp = source_stamp(top)
    if stamp in load_passes(file):
        return "skip", "These sources passed the gate before.", ""
    started = time.time()
    code, output = run_gradle(top, limit)
    # The build result is known: nothing below may raise.
    seconds = round(time.time() - started, 1)
    status = "timeout" if code is None else ("pass" if code == 0 else "fail")
    tasks = " ".join(GATE_TASKS)
    excerpt = ""
    if status == "pass":
        note = guarded(store_pass_if_unchanged, top, file, stamp)
        message = f"Gate passed in {seconds} s: {tasks}." + (f" {note}" if note else "")
    elif status == "timeout":
        message = f"Gate timed out after {seconds} s; nothing was proved and no pass was stored."
        excerpt = safe_excerpt(output)
    else:
        message = f"Gate failed in {seconds} s: {tasks}."
        excerpt = safe_excerpt(output)
    entry = {"time": started, "status": status, "seconds": seconds, "agent_id": agent_id}
    guarded(update_state, top, lambda state: state.update(history=(state["history"] + [entry])[-HISTORY_MAX:]))
    return status, message, excerpt


def attempt(action, *args):
    """Runs a write after the build result is known; True when it worked. Never raises."""
    try:
        action(*args)
        return True
    except Exception as error:
        warn(f"state write failed ({type(error).__name__}: {error}).")
        return False


def write_text_file(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def fallback_strike_file(top, agent_id):
    """Where the strike count goes when build/agent-gate/ cannot be written: the system temp folder,
    one file per checkout and agent, so a failing builder still reaches its third strike."""
    folder = Path(os.environ.get("AGENT_GATE_FALLBACK_DIR") or Path(tempfile.gettempdir()) / "nublar-agent-gate")
    checkout = hashlib.sha256(os.path.normcase(str(top)).encode("utf-8")).hexdigest()[:16]
    return folder / f"{checkout}-{re.sub(r'[^A-Za-z0-9_.-]', '_', agent_id)[:80]}.json"


def read_strikes(top, agent_id):
    """The larger of the normal and the fallback strike count; 0 where a count cannot be read."""
    counts = [0]
    try:
        counts.append(load_state(top)["failures"].get(agent_id, 0))
    except Exception:
        pass
    try:
        value = load_json(fallback_strike_file(top, agent_id),
                          lambda v: isinstance(v, dict) and type(v.get("failures")) is int)
        counts.append(value["failures"] if value else 0)
    except Exception:
        pass
    return max(counts)


def clear_strikes(top, agent_id):
    attempt(update_state, top, lambda state: state["failures"].pop(agent_id, None))
    attempt(lambda: fallback_strike_file(top, agent_id).unlink(missing_ok=True))


def decide_failure(top, agent_id, message, excerpt):
    """Deny the first and second failure of an agent; allow the third, because a hook that keeps
    denying makes the agent end with no report at all (the controller runs the gate itself).
    A count that cannot be read or written anywhere stays at the first strike: deny."""
    count = read_strikes(top, agent_id) + 1
    if count >= FAILURES_BEFORE_ALLOW:
        text = f"agent_id: {agent_id}\n{message}\n\n{excerpt}\n"
        where = top / "build" / "agent-gate" / "last-failure.txt"
        if not attempt(write_text_file, where, text):
            where = None
            try:
                fallback = fallback_strike_file(top, agent_id).with_suffix(".last-failure.txt")
                where = fallback if attempt(write_text_file, fallback, text) else None
            except Exception:
                pass
        warn(f"third gate failure for {agent_id}: report allowed; the failure text is in {where}.")
        clear_strikes(top, agent_id)
        return
    deny(f"{GATE_FAILED_PREFIX}\n{message}\n{excerpt}\n\n"
         "Run the gate again with: python tools/agent-gate/hook.py check")
    if not attempt(update_state, top, lambda state: state["failures"].__setitem__(agent_id, count)):
        attempt(lambda: save_json(fallback_strike_file(top, agent_id), {"failures": count}))


def mode_handback(data):
    if data.get("agent_type") != BUILDER_AGENT_TYPE:
        return
    top = git_toplevel(data.get("cwd") or os.getcwd())
    if top is None:
        warn("no git checkout at the hook's cwd; gate not run.")
        return
    agent_id = data.get("agent_id") or "unknown"
    limit = float(os.environ.get("AGENT_GATE_TIMEOUT") or HANDBACK_TIMEOUT_SECONDS)
    status, message, excerpt = run_gate(top, limit, agent_id)
    if status == "fail":
        decide_failure(top, agent_id, message, excerpt)
        return
    if status == "pass":
        clear_strikes(top, agent_id)
    if status == "timeout":
        warn(f"{message} Report allowed.")


# ---------------------------------------------------------------- InstructionsLoaded log

LOADED_FIELDS = ("session_id", "prompt_id", "agent_type", "agent_id", "hook_event_name", "cwd",
                 "transcript_path", "file_path", "memory_type", "load_reason", "globs",
                 "trigger_file_path", "parent_file_path")


def mode_loaded(data):
    project = os.environ.get("CLAUDE_PROJECT_DIR") or data.get("cwd") or os.getcwd()
    log = Path(project) / "build" / "agent-gate" / "instructions-loaded.jsonl"
    log.parent.mkdir(parents=True, exist_ok=True)
    record = {"time": time.strftime("%Y-%m-%dT%H:%M:%S%z")}
    record.update({key: data[key] for key in LOADED_FIELDS if key in data})
    with log.open("a", encoding="utf-8") as out:
        out.write(json.dumps(record, sort_keys=True) + "\n")
    if log.stat().st_size > LOADED_LOG_TRIM_BYTES:
        lines = log.read_text(encoding="utf-8").splitlines(keepends=True)
        if len(lines) > LOADED_LOG_MAX_LINES:
            log.write_text("".join(lines[-LOADED_LOG_MAX_LINES:]), encoding="utf-8")


# ---------------------------------------------------------------- entry points

def safe_streams():
    """Gradle output can hold any character; a pipe with a narrow code page (cp1252) must not turn
    printing it into an error, so both streams write UTF-8 and escape what they cannot encode."""
    for stream in (sys.stdout, sys.stderr):
        try:
            stream.reconfigure(encoding="utf-8", errors="backslashreplace")
        except (AttributeError, ValueError, OSError):
            pass


def say(text):
    """Prints a line to stdout; if even that fails, writes it as escaped ASCII bytes."""
    try:
        print(text, flush=True)
    except Exception:
        try:
            sys.stdout.buffer.write(text.encode("ascii", "backslashreplace") + b"\n")
            sys.stdout.flush()
        except Exception:
            pass


def main_check(argv):
    parser = argparse.ArgumentParser(prog="hook.py check", description="Run the agent gate.")
    parser.add_argument("--dir", default=".", help="folder inside the checkout to check (default: here)")
    args = parser.parse_args(argv)
    try:
        top = git_toplevel(Path(args.dir).resolve())
        if top is None:
            say(f"agent gate: ERROR: {args.dir} is not inside a git checkout.")
            return 1
        limit = float(os.environ.get("AGENT_GATE_TIMEOUT") or CHECK_TIMEOUT_SECONDS)
        note = apply_format(top, limit)
        if note:
            say(f"agent gate: {note}")
        status, message, excerpt = run_gate(top, limit)
        say(f"agent gate: {status.upper()}: {message}")
        if excerpt:
            say(excerpt)
        return 0 if status in ("pass", "skip") else 1
    except GitNotFound as error:
        say(f"agent gate: ERROR: {error}")
        return 1
    except Exception as error:
        say(f"agent gate: ERROR: {type(error).__name__}: {error}")
        return 1


HOOK_MODES = {"command": mode_command, "path": mode_path, "handback": mode_handback, "loaded": mode_loaded}


def main(argv):
    safe_streams()
    if len(argv) >= 1 and argv[0] == "check":
        return main_check(argv[1:])
    if len(argv) != 1 or argv[0] not in HOOK_MODES:
        warn("usage: hook.py {command|path|handback|loaded} < hook-input.json, or hook.py check [--dir PATH]")
        return 0
    try:
        HOOK_MODES[argv[0]](read_input())
    except Exception as error:
        # Fail open. In handback mode this is reached only before a build result exists:
        # every step after the build is guarded and cannot raise.
        warn(f"{argv[0]}: internal error, allowed: {type(error).__name__}: {error}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
