"""Tests for hook.py. Run from tools/agent-gate with: python -m unittest

Most tests feed the script real-shaped hook input on stdin through a subprocess and check its
stdout and exit code. The gate tests replace Gradle with a small fake (AGENT_GATE_GRADLE), so no
build runs. The stamp tests call hook.py's functions directly.
"""

import json
import os
import shutil
import subprocess
import sys
import tempfile
import textwrap
import time
import unittest
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent))
import hook  # noqa: E402

HOOK = Path(__file__).resolve().parent / "hook.py"
BUILDER = "nublar-builder"
WINDOWS = os.name == "nt"

FAKE_GRADLE = textwrap.dedent("""
    import json, os, subprocess, sys, time
    with open(os.environ["FAKE_GRADLE_LOG"], "a", encoding="utf-8") as log:
        log.write(json.dumps(sys.argv[1:]) + "\\n")
    mode = os.environ.get("FAKE_GRADLE_MODE", "pass")
    if mode == "sleep":
        time.sleep(60)
    if mode == "sleep_child":
        child = subprocess.Popen([sys.executable, "-c", "import time; time.sleep(90)"],
                                 stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, stdin=subprocess.DEVNULL)
        with open(os.environ["FAKE_CHILD_PID"], "w") as out:
            out.write(str(child.pid))
        time.sleep(60)
    if mode == "pass_edit":
        with open(os.path.join("common", "src", "main", "java", "A.java"), "a") as out:
            out.write("// edited while the build ran\\n")
    if mode == "fail_unicode":
        sys.stdout.buffer.write(b"> Task :common:test FAILED\\n\\xe2\\x86\\x92 \\xe4\\xb8\\xad \\x81 caf\\xc3\\xa9\\n"
                                b"* What went wrong:\\nboom \\xe2\\x86\\x92 \\xe4\\xb8\\xad \\x81\\n* Try:\\n")
        sys.exit(1)
    if mode == "fail":
        print("> Task :common:compileJava FAILED")
        print("C:\\\\repo\\\\common\\\\src\\\\main\\\\java\\\\A.java:3: error: cannot find symbol")
        print("        missingCall();")
        print("        ^")
        print("  symbol:   method missingCall()")
        print("1 error")
        print("")
        print("FAILURE: Build failed with an exception.")
        print("")
        print("* What went wrong:")
        print("Execution failed for task ':common:compileJava'.")
        print("")
        print("* Try:")
        sys.exit(1)
    print("BUILD SUCCESSFUL")
""")


def run_hook(mode, payload=None, raw=None, env=None, extra_args=()):
    data = raw if raw is not None else json.dumps(payload)
    if isinstance(data, str):
        data = data.encode("utf-8")
    full_env = dict(os.environ)
    full_env.pop("AGENT_GATE_GRADLE", None)
    full_env.update(env or {})
    # Run outside this repository, so a hook that falls back to its own folder never reaches the real build.
    result = subprocess.run([sys.executable, str(HOOK), mode, *extra_args], input=data,
                            capture_output=True, env=full_env, timeout=180, cwd=tempfile.gettempdir())
    return result.returncode, result.stdout.decode("utf-8"), result.stderr.decode("utf-8")


def decision(stdout):
    if not stdout.strip():
        return None
    output = json.loads(stdout)["hookSpecificOutput"]
    assert output["hookEventName"] == "PreToolUse"
    return output["permissionDecision"], output["permissionDecisionReason"]


def git(folder, *args):
    subprocess.run(["git", "-C", str(folder), *args], check=True, capture_output=True)


REPO_FILES = {
    "common/src/main/java/A.java": "class A {}\n",
    "fabric/src/main/java/B.java": "class B {}\n",
    "neoforge/src/main/java/C.java": "class C {}\n",
    "common/src/main/resources/data/x.json": "{}\n",
    "settings.gradle": "include('common')\ninclude('fabric')\ninclude('neoforge')\n",
    "build.gradle": "// root\n",
    "common/build.gradle": "// common\n",
    "gradle.properties": "org.gradle.daemon=false\n",
    "gradle/wrapper/gradle-wrapper.properties": "distributionUrl=x\n",
    "docs/config-reference.md": "config\n",
    "docs/species-data-reference.md": "species\n",
    "docs/superpowers/notes.md": "notes\n",
}


def make_repo(folder, files=REPO_FILES, autocrlf="false"):
    folder.mkdir(parents=True, exist_ok=True)
    git(folder, "init", "-q")
    git(folder, "config", "user.email", "gate@test")
    git(folder, "config", "user.name", "gate test")
    git(folder, "config", "core.autocrlf", autocrlf)
    (folder / ".gitignore").write_text("build/\n")
    for path, text in files.items():
        (folder / path).parent.mkdir(parents=True, exist_ok=True)
        (folder / path).write_text(text)
    git(folder, "add", "-A")
    git(folder, "commit", "-q", "-m", "start")
    return folder


def append(folder, path, text="// changed\n"):
    with (folder / path).open("a", encoding="utf-8") as out:
        out.write(text)


# ---------------------------------------------------------------- command mode

GAMETEST = "deny-gametest"
GIT = "deny-git"
ALLOW = "allow"
NL, BS = "\n", "\\"

# (tool, agent_type, command, expected). Every example named in the brief and in the review.
COMMAND_CASES = [
    # runClientGameTest: denied for every caller.
    ("Bash", "", "./gradlew :fabric:runClientGameTest", GAMETEST),
    ("Bash", BUILDER, "gradlew.bat fabric:runClientGameTest --offline", GAMETEST),
    ("Bash", None, 'cd "C:/Users/x/Project Nublar" && ./gradlew  runClientGameTest --no-daemon', GAMETEST),
    ("Bash", BUILDER, "JAVA_HOME=/c/jdk25 ./gradlew :fabric:runClientGameTest -PclientGameTests=A", GAMETEST),
    ("Bash", "", 'cmd /c "gradlew.bat :fabric:runClientGameTest"', GAMETEST),
    ("Bash", BUILDER, "timeout 600 ./gradlew build\n./gradlew :fabric:rCGT", GAMETEST),
    ("Bash", BUILDER, 'bash -c "./gradlew :fabric:runClientGame"', GAMETEST),
    ("Bash", BUILDER, "./gradlew " + BS + NL + "  :fabric:runClientGameTest", GAMETEST),
    ("Bash", BUILDER, "./gradlew help --task runClientGameTest", GAMETEST),
    ("PowerShell", "", r"& .\gradlew.bat :fabric:runClientGameTest --offline", GAMETEST),
    ("PowerShell", BUILDER, r"Set-Location 'C:\x'; .\gradlew.bat fabric:runClientGameTest", GAMETEST),
    ("PowerShell", BUILDER, r'& "C:\Users\x\Project Nublar\gradlew.bat" :fabric:runClientGameTest', GAMETEST),
    # The launcher route and other tasks pass.
    ("Bash", BUILDER, 'NUBLAR_DIR="C:/repo" python tools/client-gametest/run_on_hidden_desktop.py . build/log.txt '
                      '"C:\\repo\\tools\\client-gametest\\run_client_gametest.cmd"', ALLOW),
    ("PowerShell", BUILDER, r"python tools\client-gametest\run_on_hidden_desktop.py . build\log.txt "
                            r"tools\client-gametest\run_client_gametest.cmd", ALLOW),
    ("Bash", BUILDER, "cat tools/client-gametest/run_client_gametest.cmd", ALLOW),
    ("Bash", BUILDER, "./gradlew :fabric:runGameTest --offline", ALLOW),
    ("Bash", BUILDER, "./gradlew :neoforge:runClient", ALLOW),
    ("Bash", BUILDER, "./gradlew build -x runClientGameTest", ALLOW),
    ("Bash", BUILDER, "grep -rn runClientGameTest fabric/build.gradle", ALLOW),
    ("Bash", BUILDER, 'echo "./gradlew :fabric:runClientGameTest"', ALLOW),
    ("Bash", BUILDER, "echo ./gradlew :fabric:runClientGameTest", ALLOW),
    ("Bash", BUILDER, 'git commit -m "never call gradlew runClientGameTest directly"', ALLOW),
    ("Bash", "", "cat > run.sh <<'EOF'" + NL + "./gradlew :fabric:runClientGameTest" + NL + "EOF", ALLOW),
    # Subagents: push, pull, merge, branch deletion, gh pr merge.
    ("Bash", BUILDER, "git push", GIT),
    ("Bash", BUILDER, 'git -C "C:/Users/x/Project Nublar" push origin HEAD', GIT),
    ("Bash", BUILDER, "git status && git  push --force-with-lease", GIT),
    ("Bash", BUILDER, "cd repo; git push -u origin m1/fossil-to-egg", GIT),
    ("Bash", BUILDER, "git add -A\ngit commit -m done\ngit push", GIT),
    ("Bash", BUILDER, 'bash -c "git push origin main"', GIT),
    ("Bash", BUILDER, "git -c core.askpass=x push", GIT),
    ("Bash", BUILDER, "git " + BS + NL + " push", GIT),
    ("Bash", BUILDER, "git push>out.txt", GIT),
    ("Bash", BUILDER, "git push 2>&1 | tail -3", GIT),
    ("PowerShell", "Explore", "git push origin m1", GIT),
    ("PowerShell", "Explore", '& git -C "C:\\repo" push', GIT),
    ("PowerShell", "Explore", "cd C:\\repo; git push", GIT),
    ("PowerShell", BUILDER, "git `" + NL + " push", GIT),
    ("Bash", BUILDER, "git merge main", GIT),
    ("Bash", BUILDER, "git -C x merge --no-ff feature", GIT),
    ("Bash", BUILDER, "git fetch && git merge origin/main", GIT),
    ("Bash", BUILDER, "git merge --abort | cat", GIT),
    ("Bash", BUILDER, "git pull", GIT),
    ("Bash", BUILDER, "git pull --rebase origin main", GIT),
    ("Bash", BUILDER, "git branch -d old", GIT),
    ("Bash", BUILDER, "git branch -D old", GIT),
    ("Bash", BUILDER, "git branch --delete old", GIT),
    ("Bash", BUILDER, "git branch -dr origin/old", GIT),
    ("Bash", BUILDER, "git branch --del old", GIT),
    ("Bash", BUILDER, "git branch --list --delete", GIT),
    ("Bash", BUILDER, "git push origin --delete old", GIT),
    ("Bash", BUILDER, "git push origin :old", GIT),
    ("Bash", BUILDER, "gh pr merge 12", GIT),
    ("Bash", BUILDER, "gh pr merge --squash --delete-branch 12", GIT),
    ("Bash", BUILDER, "gh -R owner/repo pr merge 3", GIT),
    ("PowerShell", BUILDER, "gh pr merge 12 --auto", GIT),
    # Shell keywords and prefix programs before the command word.
    ("Bash", BUILDER, "if true; then git push; fi", GIT),
    ("Bash", BUILDER, "for x in a; do git push; done", GIT),
    ("Bash", BUILDER, "if false; then :; else git merge main; fi", GIT),
    ("Bash", BUILDER, "if false; then :; elif true; then git pull; fi", GIT),
    ("Bash", BUILDER, "{ git push; }", GIT),
    ("Bash", BUILDER, "(git push)", GIT),
    ("Bash", BUILDER, "! git push", GIT),
    ("Bash", BUILDER, "time git push", GIT),
    ("Bash", BUILDER, "env -i git push", GIT),
    ("Bash", BUILDER, "env -u HOME GIT_TRACE=1 git push", GIT),
    ("Bash", BUILDER, "sudo -u kash git push", GIT),
    ("Bash", BUILDER, "sudo -E git push", GIT),
    ("Bash", BUILDER, "timeout 60 git push", GIT),
    ("Bash", BUILDER, "timeout -k 5 60 git push", GIT),
    ("Bash", BUILDER, "timeout --signal=KILL 60 git push", GIT),
    ("Bash", BUILDER, "timeout -s KILL 60 git push", GIT),
    # A here-string and an arithmetic shift are not here-documents, and a here-document that never
    # closes does not swallow the lines after it.
    ("Bash", "", 'grep -c x <<< "$out"' + NL + "./gradlew :fabric:runClientGameTest", GAMETEST),
    ("Bash", "", 'grep -c x <<<"$out"' + NL + "./gradlew :fabric:runClientGameTest", GAMETEST),
    ("Bash", BUILDER, "read v <<< yes" + NL + "git push", GIT),
    ("Bash", "", "echo $((1<<2))" + NL + "./gradlew :fabric:runClientGameTest", GAMETEST),
    ("Bash", BUILDER, "((x<<1))" + NL + "git push", GIT),
    ("Bash", "", "echo $((x<<y))" + NL + "./gradlew :fabric:runClientGameTest" + NL + "y", GAMETEST),
    ("Bash", BUILDER, "cat <<EOF" + NL + "text with no closing word" + NL + "git push", GIT),
    # A here-document body ends at its closing word: what follows is read again.
    ("Bash", BUILDER, "cat <<'EOF'" + NL + "git status" + NL + "EOF" + NL + "git push", GIT),
    # Subagents: ordinary git and text that only mentions the words.
    ("Bash", BUILDER, "git merge-base HEAD integration/1.20.1", ALLOW),
    ("Bash", BUILDER, 'git commit -m "merge the two lists"', ALLOW),
    ("Bash", BUILDER, 'git commit -m "push the fence back; git push later"', ALLOW),
    ("Bash", BUILDER, "git commit -m 'git merge main'", ALLOW),
    ("Bash", BUILDER, "git commit -F - <<'EOF'" + NL + "Merge fixes" + NL + "git merge was wrong" + NL
     + "git push later" + NL + "EOF", ALLOW),
    ("Bash", BUILDER, "git commit -F - <<EOF" + NL + "then git push" + NL + "EOF", ALLOW),
    ("Bash", BUILDER, "git commit -F - <<-\"EOF\"" + NL + "\tgit branch -D x" + NL + "\tEOF", ALLOW),
    ("Bash", BUILDER, "cat > notes.txt <<EOF" + NL + "then git merge main" + NL + "EOF", ALLOW),
    ("Bash", BUILDER, 'git commit -m "$(cat <<\'EOF\'' + NL + "fix" + NL + NL + "git push later" + NL + "EOF" + NL + ')"',
     ALLOW),
    ("PowerShell", BUILDER, "git commit -m @'" + NL + "git push later" + NL + "'@", ALLOW),
    ("Bash", BUILDER, 'echo "git push"', ALLOW),
    ("Bash", BUILDER, "echo git branch -D x", ALLOW),
    ("Bash", BUILDER, "git log --grep=push --oneline", ALLOW),
    ("Bash", BUILDER, "git branch -v", ALLOW),
    ("Bash", BUILDER, "git branch --list 'm1/*'", ALLOW),
    ("Bash", BUILDER, "git branch --sort -committerdate", ALLOW),
    ("Bash", BUILDER, "git branch --sort=-committerdate", ALLOW),
    ("Bash", BUILDER, "git branch --contains -d", ALLOW),
    ("Bash", BUILDER, "git branch --format=-d", ALLOW),
    ("Bash", BUILDER, "git branch -- -d", ALLOW),
    ("Bash", BUILDER, "git branch -m old new", ALLOW),
    ("Bash", BUILDER, "git status && git diff", ALLOW),
    ("Bash", BUILDER, "git mergetool", ALLOW),
    ("Bash", BUILDER, "git stash push -m wip", ALLOW),
    ("Bash", BUILDER, "git config push.default simple", ALLOW),
    ("Bash", BUILDER, "git -C push status", ALLOW),
    ("Bash", BUILDER, "gh pr view 12", ALLOW),
    ("Bash", BUILDER, "gh pr list --search merge", ALLOW),
    # The main session may push, pull, merge and delete.
    ("Bash", "", "git push", ALLOW),
    ("Bash", None, "git merge main", ALLOW),
    ("Bash", "", "git branch -D old", ALLOW),
    ("Bash", None, "git pull", ALLOW),
    ("PowerShell", "", "gh pr merge 12", ALLOW),
]


class CommandModeTest(unittest.TestCase):

    def check(self, command, agent_type="", tool="Bash", raw_prefix=b""):
        payload = {"session_id": "s", "cwd": str(HOOK.parent), "hook_event_name": "PreToolUse",
                   "tool_name": tool, "tool_input": {"command": command, "description": "x"},
                   "tool_use_id": "toolu_1"}
        if agent_type is not None:
            payload["agent_type"] = agent_type
            payload["agent_id"] = "agent-1" if agent_type else ""
        code, out, err = run_hook("command", raw=raw_prefix + json.dumps(payload).encode("utf-8"))
        self.assertEqual(code, 0)
        self.assertEqual(err, "")
        return decision(out)

    def test_command_table(self):
        for tool, agent_type, command, expected in COMMAND_CASES:
            with self.subTest(tool=tool, agent_type=agent_type, command=command):
                result = self.check(command, agent_type=agent_type, tool=tool)
                if expected == ALLOW:
                    self.assertIsNone(result)
                else:
                    self.assertIsNotNone(result)
                    self.assertEqual(result[0], "deny")
                    marker = "run_on_hidden_desktop.py" if expected == GAMETEST else \
                        "Subagents never push, merge or delete a branch. Put it in your report."
                    self.assertIn(marker, result[1])

    def test_input_with_a_byte_order_mark(self):
        result = self.check("git push", agent_type=BUILDER, raw_prefix=b"\xef\xbb\xbf")
        self.assertEqual(result[0], "deny")


# ---------------------------------------------------------------- path mode

class PathModeTest(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.temp = Path(tempfile.mkdtemp(prefix="agent-gate-path-"))
        cls.main = make_repo(cls.temp / "repo")
        cls.worktree = cls.main / ".claude" / "worktrees" / "w1"
        git(cls.main, "worktree", "add", "-q", "--detach", str(cls.worktree))
        cls.outside = cls.temp / "outside"
        cls.outside.mkdir()

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.temp, ignore_errors=True)

    def check(self, file_path, cwd=None, agent_type=BUILDER, tool="Write", key="file_path"):
        payload = {"session_id": "s", "cwd": str(cwd or self.main), "hook_event_name": "PreToolUse",
                   "tool_name": tool, "tool_input": {key: str(file_path), "content": "x"},
                   "agent_type": agent_type, "agent_id": "agent-1"}
        code, out, _ = run_hook("path", payload)
        self.assertEqual(code, 0)
        return decision(out)

    def assert_denied(self, file_path, **kwargs):
        result = self.check(file_path, **kwargs)
        self.assertIsNotNone(result, f"not denied: {file_path}")
        self.assertEqual(result[0], "deny")
        self.assertIn("Put this change in your report; the controller makes it.", result[1])

    def assert_allowed(self, file_path, **kwargs):
        self.assertIsNone(self.check(file_path, **kwargs), f"denied: {file_path}")

    def test_protected_paths_denied(self):
        main_windows = str(self.main).replace("/", "\\")
        main_forward = str(self.main).replace("\\", "/")
        for path in (
            main_windows + "\\.claude\\settings.json",
            main_forward + "/.claude/settings.json",
            main_windows + "\\CLAUDE.md",
            main_forward + "/docs/plan/engineering-backlog.md",
            main_windows + "\\tools\\plan-tracker\\status.json",
            main_windows + "\\common\\..\\.claude\\agents\\builder.md",
        ):
            with self.subTest(path=path):
                self.assert_denied(path)

    def test_relative_paths_denied(self):
        for path in (".claude/settings.json", "docs\\plan\\art-list.md", "CLAUDE.md"):
            with self.subTest(path=path):
                self.assert_denied(path)

    def test_notebook_path_denied(self):
        self.assert_denied(self.main / "docs" / "plan" / "a.ipynb", tool="NotebookEdit", key="notebook_path")

    @unittest.skipUnless(WINDOWS, "Windows path spellings")
    def test_windows_spellings_denied(self):
        main = str(self.main)
        for path in (main.upper() + "\\.Claude\\Settings.json",
                     "\\\\?\\" + main + "\\CLAUDE.md",
                     "\\\\?\\" + main + "\\.claude\\settings.json",
                     main + "\\CLAUDE.md::$DATA",
                     main + "\\CLAUDE.md:extra",
                     main + "\\.claude:stream\\settings.json"):
            with self.subTest(path=path):
                self.assert_denied(path)

    @unittest.skipUnless(WINDOWS, "directory junctions")
    def test_junction_into_a_protected_place_denied(self):
        outside_link = self.outside / "into-claude"
        inside_link = self.main / "common" / "into-plan"
        (self.main / "docs" / "plan").mkdir(parents=True, exist_ok=True)
        (self.main / ".claude").mkdir(exist_ok=True)
        for link, target in ((outside_link, self.main / ".claude"), (inside_link, self.main / "docs" / "plan")):
            subprocess.run(["cmd", "/c", "mklink", "/J", str(link), str(target)], check=True, capture_output=True)
        try:
            self.assert_denied(outside_link / "settings.json")
            self.assert_denied(inside_link / "new-plan.md")
        finally:
            for link in (outside_link, inside_link):
                os.rmdir(link)

    def test_other_paths_pass(self):
        for path in (
            self.main / "common" / "src" / "main" / "java" / "A.java",
            self.main / "docs" / "CLAUDE.md",
            self.main / "docs" / "planning.md",
            self.main / "tools" / "agent-gate" / "hook.py",
            "common/src/main/java/A.java",
            self.outside / ".claude" / "settings.json",
            self.outside / "CLAUDE.md",
        ):
            with self.subTest(path=path):
                self.assert_allowed(path)

    def test_worktree_sources_pass_from_either_folder(self):
        source = self.worktree / "common" / "src" / "main" / "java" / "A.java"
        for cwd in (self.worktree, self.main):
            with self.subTest(cwd=cwd):
                self.assert_allowed(source, cwd=cwd)
                self.assert_allowed(str(source).replace("\\", "/"), cwd=cwd)
        self.assert_allowed("common\\src\\main\\java\\A.java", cwd=self.worktree)

    def test_worktree_controller_files_denied(self):
        for path in (self.worktree / ".claude" / "settings.json", self.worktree / "CLAUDE.md",
                     self.worktree / "docs" / "plan" / "x.md", self.worktree / "tools" / "plan-tracker" / "a.py"):
            with self.subTest(path=path):
                self.assert_denied(path, cwd=self.worktree)
        self.assert_denied(self.main / ".claude" / "settings.json", cwd=self.worktree)

    def test_main_session_may_edit_anything(self):
        self.assert_allowed(self.main / ".claude" / "settings.json", agent_type="")


class MalformedInputTest(unittest.TestCase):

    def test_bad_json_fails_open(self):
        for mode in ("command", "path", "handback", "loaded"):
            for raw in ("", "{not json", "[]", '{"tool_input": "x", "agent_type": "Explore"}'):
                with self.subTest(mode=mode, raw=raw):
                    code, out, _ = run_hook(mode, raw=raw, env={"CLAUDE_PROJECT_DIR": tempfile.gettempdir()})
                    self.assertEqual(code, 0)
                    self.assertEqual(out.strip(), "")


# ---------------------------------------------------------------- the source stamp

class StampTest(unittest.TestCase):

    def setUp(self):
        self.temp = Path(tempfile.mkdtemp(prefix="agent-gate-stamp-"))
        self.repo = make_repo(self.temp / "repo")

    def tearDown(self):
        shutil.rmtree(self.temp, ignore_errors=True)

    def test_build_inputs_change_the_stamp(self):
        for path in ("common/src/main/java/A.java", "common/src/main/resources/data/x.json", "gradle.properties",
                     "build.gradle", "common/build.gradle", "settings.gradle", "gradle/wrapper/gradle-wrapper.properties",
                     "docs/config-reference.md", "docs/species-data-reference.md"):
            with self.subTest(path=path):
                before = hook.source_stamp(self.repo)
                append(self.repo, path, "\n// changed\n")
                self.assertNotEqual(hook.source_stamp(self.repo), before)

    def test_unrelated_files_do_not_change_the_stamp(self):
        before = hook.source_stamp(self.repo)
        append(self.repo, "docs/superpowers/notes.md")
        (self.repo / "docs" / "superpowers" / "new.md").write_text("new\n")
        (self.repo / "build").mkdir()
        (self.repo / "build" / "out.txt").write_text("ignored\n")
        self.assertEqual(hook.source_stamp(self.repo), before)

    def test_same_bytes_same_stamp_whether_untracked_staged_or_committed(self):
        new = self.repo / "common" / "src" / "main" / "java" / "New.java"
        new.write_text("class New {}\n")
        append(self.repo, "common/src/main/java/A.java", "// modified\n")
        untracked = hook.source_stamp(self.repo)
        git(self.repo, "add", "-A")
        staged = hook.source_stamp(self.repo)
        git(self.repo, "commit", "-q", "-m", "same bytes")
        committed = hook.source_stamp(self.repo)
        self.assertEqual(untracked, staged)
        self.assertEqual(staged, committed)

    def test_crlf_file_gives_one_stamp_under_autocrlf(self):
        repo = make_repo(self.temp / "crlf", autocrlf="true")
        (repo / "common" / "src" / "main" / "java" / "Crlf.java").write_bytes(b"class Crlf {\r\n}\r\n")
        untracked = hook.source_stamp(repo)
        git(repo, "add", "-A")
        staged = hook.source_stamp(repo)
        git(repo, "commit", "-q", "-m", "crlf")
        committed = hook.source_stamp(repo)
        self.assertEqual(untracked, staged)
        self.assertEqual(staged, committed)

    def test_no_module_in_settings_falls_back_to_src_folders(self):
        (self.repo / "settings.gradle").write_text("rootProject.name = 'x'\n")
        self.assertIn("common/src/", hook.source_pathspecs(self.repo))
        before = hook.source_stamp(self.repo)
        append(self.repo, "fabric/src/main/java/B.java")
        self.assertNotEqual(hook.source_stamp(self.repo), before)


# ---------------------------------------------------------------- the gate

class GateTest(unittest.TestCase):

    def setUp(self):
        self.temp = Path(tempfile.mkdtemp(prefix="agent-gate-gate-"))
        self.repo = make_repo(self.temp / "repo")
        fake = self.temp / "fake_gradle.py"
        fake.write_text(FAKE_GRADLE, encoding="utf-8")
        self.log = self.temp / "gradle-calls.jsonl"
        self.env = {"AGENT_GATE_GRADLE": json.dumps([sys.executable, str(fake)]),
                    "FAKE_GRADLE_LOG": str(self.log), "FAKE_GRADLE_MODE": "pass",
                    "AGENT_GATE_FALLBACK_DIR": str(self.temp / "fallback")}
        self.state_file = self.repo / "build" / "agent-gate" / "state.json"
        self.passes = self.repo / ".git" / "agent-gate" / "passes.json"

    def tearDown(self):
        shutil.rmtree(self.temp, ignore_errors=True)

    def handback(self, agent_type=BUILDER, agent_id="agent-1", mode="pass", extra_env=None, cwd=None):
        payload = {"session_id": "s", "cwd": str(cwd or self.repo / "common"), "hook_event_name": "PreToolUse",
                   "tool_name": "SubagentHandback", "tool_input": {"message": "report"},
                   "tool_use_id": "toolu_1", "agent_type": agent_type, "agent_id": agent_id}
        env = dict(self.env, FAKE_GRADLE_MODE=mode, **(extra_env or {}))
        code, out, err = run_hook("handback", payload, env=env)
        self.last_err = err
        self.assertEqual(code, 0, err)
        return decision(out)

    def check_command(self, mode="pass", env_changes=None):
        env = dict(os.environ)
        env.update(self.env)
        env["FAKE_GRADLE_MODE"] = mode
        env.pop("AGENT_GATE_TIMEOUT", None)
        env.update(env_changes or {})
        result = subprocess.run([sys.executable, str(HOOK), "check", "--dir", str(self.repo)],
                                capture_output=True, env=env, timeout=180, cwd=tempfile.gettempdir())
        return result.returncode, result.stdout.decode("utf-8") + result.stderr.decode("utf-8")

    def gradle_calls(self):
        if not self.log.exists():
            return []
        return [json.loads(line) for line in self.log.read_text(encoding="utf-8").splitlines()]

    def gate_calls(self):
        return [call for call in self.gradle_calls() if ":common:spotlessCheck" in call]

    def touch(self, path="common/src/main/java/A.java", text="// changed\n"):
        append(self.repo, path, text)

    def test_other_agent_types_skip_the_gate(self):
        self.touch()
        for agent_type in ("Explore", "nublar-reviewer", ""):
            with self.subTest(agent_type=agent_type):
                self.assertIsNone(self.handback(agent_type=agent_type, mode="fail"))
        self.assertEqual(self.gradle_calls(), [])
        self.assertFalse(self.state_file.exists())

    def test_clean_committed_tree_with_no_pass_runs_gradle(self):
        result = self.handback(mode="fail")
        self.assertEqual(result[0], "deny")
        self.assertEqual(len(self.gradle_calls()), 1)

    def test_every_run_is_the_full_gate(self):
        self.state_file.parent.mkdir(parents=True)
        self.state_file.write_text(json.dumps({"last_full_run_seconds": 200}), encoding="utf-8")
        self.assertIsNone(self.handback())
        for task in hook.GATE_TASKS + ("--offline", "--daemon", "-Dorg.gradle.daemon.idletimeout=600000"):
            self.assertIn(task, self.gradle_calls()[0])
        self.assertIn(f"-Dorg.gradle.daemon.registry.base={hook.daemon_registry(self.repo)}", self.gradle_calls()[0])

    def test_each_worktree_has_its_own_daemon_registry(self):
        self.assertNotEqual(hook.daemon_registry(Path("C:/w/one")), hook.daemon_registry(Path("C:/w/two")))
        self.assertEqual(hook.daemon_registry(Path("C:/w/one")), hook.daemon_registry(Path("C:/w/one")))

    def test_gate_checks_format_and_style_of_every_module(self):
        for module in ("common", "nublar-gui", "fabric", "neoforge"):
            for task in ("spotlessCheck", "checkstyleMain", "checkstyleTest"):
                with self.subTest(module=module, task=task):
                    self.assertIn(f":{module}:{task}", hook.GATE_TASKS)
        self.assertIsNone(self.handback())
        for task in (":common:spotlessCheck", ":neoforge:checkstyleMain"):
            self.assertIn(task, self.gradle_calls()[0])

    def test_excerpt_keeps_checkstyle_errors(self):
        output = "\n".join([
            "> Task :common:checkstyleMain FAILED",
            "[ant:checkstyle] [ERROR] C:\\repo\\common\\src\\main\\java\\A.java:3:8: Name 'a_b' must match. [MethodName]",
            "* What went wrong:",
            "Execution failed for task ':common:checkstyleMain'.",
            "* Try:",
        ])
        excerpt = hook.failure_excerpt(output)
        self.assertIn("[MethodName]", excerpt)
        self.assertIn("Execution failed for task ':common:checkstyleMain'.", excerpt)

    def test_common_change_still_compiles_both_loaders(self):
        self.assertIsNone(self.handback())
        self.touch()
        self.assertIsNone(self.handback())
        for task in (":fabric:compileJava", ":neoforge:compileJava", ":common:test"):
            self.assertIn(task, self.gradle_calls()[-1])

    def test_pass_is_stored_and_the_same_sources_skip(self):
        self.touch()
        self.assertIsNone(self.handback())
        stored = json.loads(self.passes.read_text(encoding="utf-8"))["passes"]
        self.assertEqual(stored, [hook.source_stamp(self.repo)])
        self.assertIsNone(self.handback(mode="fail"))
        self.assertEqual(len(self.gradle_calls()), 1)

    def test_resource_and_build_changes_trigger_a_run(self):
        self.assertIsNone(self.handback())
        for path in ("common/src/main/resources/data/x.json", "gradle.properties", "docs/config-reference.md"):
            with self.subTest(path=path):
                calls = len(self.gradle_calls())
                self.touch(path, "\n")
                self.assertIsNotNone(self.handback(mode="fail"))
                self.assertEqual(len(self.gradle_calls()), calls + 1)
                self.assertIsNone(self.handback())

    def test_unrelated_change_does_not_trigger_a_run(self):
        self.assertIsNone(self.handback())
        self.touch("docs/superpowers/notes.md", "more\n")
        (self.repo / "docs" / "superpowers" / "new.md").write_text("new\n")
        self.assertIsNone(self.handback(mode="fail"))
        self.assertEqual(len(self.gradle_calls()), 1)

    def test_corrupt_or_wrong_typed_pass_store_runs_gradle(self):
        self.assertIsNone(self.handback())
        stamp = hook.source_stamp(self.repo)
        for content in ("{not json", json.dumps({"passes": stamp}), json.dumps([stamp]),
                        json.dumps({"passes": [stamp, 7]})):
            with self.subTest(content=content):
                calls = len(self.gradle_calls())
                self.passes.write_text(content, encoding="utf-8")
                self.assertIsNotNone(self.handback(mode="fail", agent_id=content))
                self.assertEqual(len(self.gradle_calls()), calls + 1)

    def test_a_pass_in_one_worktree_skips_in_another_with_the_same_content(self):
        worktree = self.temp / "wt"
        git(self.repo, "worktree", "add", "-q", "--detach", str(worktree))
        self.assertIsNone(self.handback(cwd=self.repo))
        self.assertIsNone(self.handback(mode="fail", cwd=worktree))
        self.assertEqual(len(self.gradle_calls()), 1)
        append(worktree, "common/src/main/java/A.java")
        self.assertIsNotNone(self.handback(mode="fail", cwd=worktree))
        self.assertEqual(len(self.gradle_calls()), 2)

    def test_failure_denies_twice_then_allows(self):
        self.touch()
        for attempt in (1, 2):
            with self.subTest(attempt=attempt):
                result = self.handback(mode="fail")
                self.assertEqual(result[0], "deny")
                self.assertTrue(result[1].startswith("Agent gate failed: fix this before you report."))
                self.assertIn("A.java:3: error: cannot find symbol", result[1])
                self.assertIn("What went wrong", result[1])
        self.assertIsNone(self.handback(mode="fail"))
        failure = self.repo / "build" / "agent-gate" / "last-failure.txt"
        self.assertIn("cannot find symbol", failure.read_text(encoding="utf-8"))
        self.assertEqual(len(self.gradle_calls()), 3)
        self.assertFalse(self.passes.exists())

    def test_failures_count_per_agent(self):
        self.touch()
        self.assertIsNotNone(self.handback(agent_id="a", mode="fail"))
        self.assertIsNotNone(self.handback(agent_id="a", mode="fail"))
        self.assertIsNotNone(self.handback(agent_id="b", mode="fail"))

    def test_strike_count_that_cannot_be_written_anywhere_denies(self):
        self.touch()
        self.state_file.mkdir(parents=True)  # a folder where the state file belongs: unreadable, unwritable
        blocked = self.temp / "not-a-folder"
        blocked.write_text("x")
        for attempt in range(4):
            with self.subTest(attempt=attempt):
                result = self.handback(mode="fail", extra_env={"AGENT_GATE_FALLBACK_DIR": str(blocked)})
                self.assertEqual(result[0], "deny")

    def test_unwritable_build_folder_uses_the_fallback_strike_store(self):
        self.touch()
        (self.repo / "build").mkdir()
        (self.repo / "build" / "agent-gate").write_text("a file where the folder belongs")
        self.assertEqual(self.handback(mode="fail")[0], "deny")
        self.assertEqual(self.handback(mode="fail")[0], "deny")
        self.assertIsNone(self.handback(mode="fail"))
        failure = next((self.temp / "fallback").glob("*.last-failure.txt"))
        self.assertIn("cannot find symbol", failure.read_text(encoding="utf-8"))
        self.assertIn(str(failure), self.last_err)

    def test_wrong_shaped_state_counts_as_empty(self):
        self.touch()
        self.state_file.parent.mkdir(parents=True)
        for content in ('{"failures": {"agent-1": "2"}}', '{"failures": ["agent-1"]}', "[1, 2]", "{bad"):
            with self.subTest(content=content):
                self.state_file.write_text(content, encoding="utf-8")
                self.assertEqual(self.handback(mode="fail")[0], "deny")
                self.state_file.write_text(content, encoding="utf-8")

    def test_unwritable_pass_store_still_allows_a_pass(self):
        self.touch()
        self.passes.mkdir(parents=True)
        self.assertIsNone(self.handback())
        code, out = self.check_command("pass")
        self.assertEqual(code, 0, out)
        self.assertIn("PASS", out)

    def test_sources_edited_during_the_run_store_no_pass(self):
        self.touch()
        self.assertIsNone(self.handback(mode="pass_edit"))
        self.assertFalse(self.passes.exists() and json.loads(self.passes.read_text())["passes"])
        self.assertIsNotNone(self.handback(mode="fail"))
        self.assertEqual(len(self.gradle_calls()), 2)

    def test_timeout_allows_and_stores_no_pass(self):
        self.touch()
        started = time.time()
        self.assertIsNone(self.handback(mode="sleep", extra_env={"AGENT_GATE_TIMEOUT": "2"}))
        self.assertLess(time.time() - started, 40)
        self.assertFalse(self.passes.exists())
        state = json.loads(self.state_file.read_text(encoding="utf-8"))
        self.assertEqual(state["history"][-1]["status"], "timeout")
        self.assertIsNotNone(self.handback(mode="fail"))

    def test_timeout_in_check_exits_1(self):
        self.touch()
        code, out = self.check_command("sleep", {"AGENT_GATE_TIMEOUT": "2"})
        self.assertEqual(code, 1)
        self.assertIn("TIMEOUT", out)

    def test_timeout_kills_the_whole_process_tree(self):
        self.touch()
        pid_file = self.temp / "child.pid"
        self.assertIsNone(self.handback(mode="sleep_child",
                                        extra_env={"AGENT_GATE_TIMEOUT": "4", "FAKE_CHILD_PID": str(pid_file)}))
        pid = int(pid_file.read_text())
        deadline = time.time() + 10
        while process_alive(pid) and time.time() < deadline:
            time.sleep(0.2)
        alive = process_alive(pid)
        if alive:
            subprocess.run(["taskkill", "/F", "/PID", str(pid)], capture_output=True) if WINDOWS else os.kill(pid, 9)
        self.assertFalse(alive, "the fake Gradle's child process outlived the timeout")

    def test_check_command_has_no_strikes(self):
        self.touch()
        for _ in range(3):
            code, out = self.check_command("fail")
            self.assertEqual(code, 1)
            self.assertIn("FAIL", out)
            self.assertIn("cannot find symbol", out)
        code, out = self.check_command("pass")
        self.assertEqual((code, "PASS" in out), (0, True))
        code, out = self.check_command("fail")
        self.assertEqual((code, "SKIP" in out), (0, True))
        self.assertEqual(len(self.gate_calls()), 4)

    def test_check_formats_before_the_gate_and_not_on_a_skip(self):
        self.touch()
        code, out = self.check_command("pass")
        self.assertEqual(code, 0)
        self.assertIn("Formatter applied", out)
        calls = self.gradle_calls()
        self.assertEqual(len(calls), 2)
        for module in ("common", "nublar-gui", "fabric", "neoforge"):
            self.assertIn(f":{module}:spotlessApply", calls[0])
        self.assertNotIn(":common:spotlessCheck", calls[0])
        self.assertIn(":common:spotlessCheck", calls[1])
        code, out = self.check_command("pass")
        self.assertEqual((code, "SKIP" in out, "Formatter" in out), (0, True, False))
        self.assertEqual(len(self.gradle_calls()), 2)

    def test_failed_formatter_still_runs_the_gate(self):
        self.touch()
        code, out = self.check_command("fail")
        self.assertEqual(code, 1)
        self.assertIn("Formatter failed", out)
        self.assertEqual(len(self.gate_calls()), 1)

    def test_handback_does_not_format(self):
        self.touch()
        self.assertIsNone(self.handback())
        self.assertFalse(any(":common:spotlessApply" in call for call in self.gradle_calls()))

    def test_check_prints_any_gradle_text_on_a_narrow_code_page(self):
        self.touch()
        env = dict(os.environ)
        env.update(self.env)
        env.update({"FAKE_GRADLE_MODE": "fail_unicode", "PYTHONIOENCODING": "cp1252"})
        env.pop("PYTHONUTF8", None)
        env.pop("AGENT_GATE_TIMEOUT", None)
        result = subprocess.run([sys.executable, str(HOOK), "check", "--dir", str(self.repo)],
                                capture_output=True, env=env, timeout=180, cwd=tempfile.gettempdir())
        out = result.stdout.decode("utf-8", errors="replace")
        self.assertEqual(result.returncode, 1)
        self.assertIn("agent gate: FAIL:", out)
        self.assertIn("boom → 中", out)
        self.assertNotIn("Traceback", result.stderr.decode("utf-8", errors="replace"))

    def test_check_without_git_says_so(self):
        empty = self.temp / "empty-path"
        empty.mkdir()
        code, out = self.check_command("pass", {"PATH": str(empty)})
        self.assertEqual(code, 1)
        self.assertIn("git was not found", out)
        self.assertNotIn("Traceback", out)


def process_alive(pid):
    if WINDOWS:
        out = subprocess.run(["tasklist", "/FI", f"PID eq {pid}", "/NH"], capture_output=True, text=True).stdout
        return str(pid) in out
    try:
        os.kill(pid, 0)
        return True
    except OSError:
        return False


# ---------------------------------------------------------------- InstructionsLoaded

class LoadedModeTest(unittest.TestCase):

    def setUp(self):
        self.project = Path(tempfile.mkdtemp(prefix="agent-gate-loaded-"))
        self.log = self.project / "build" / "agent-gate" / "instructions-loaded.jsonl"

    def tearDown(self):
        shutil.rmtree(self.project, ignore_errors=True)

    def payload(self, **extra):
        payload = {"session_id": "abc", "cwd": str(self.project), "hook_event_name": "InstructionsLoaded",
                   "transcript_path": "t.jsonl", "file_path": str(self.project / "CLAUDE.md"),
                   "memory_type": "Project", "load_reason": "session_start"}
        payload.update(extra)
        return payload

    def test_appends_one_line_with_the_fields(self):
        env = {"CLAUDE_PROJECT_DIR": str(self.project)}
        run_hook("loaded", self.payload(), env=env)
        code, out, _ = run_hook("loaded", self.payload(agent_type="Explore", agent_id="a1",
                                                       load_reason="path_glob_match", globs=["src/**"],
                                                       trigger_file_path="src/x.java"), env=env)
        self.assertEqual((code, out), (0, ""))
        lines = [json.loads(line) for line in self.log.read_text(encoding="utf-8").splitlines()]
        self.assertEqual(len(lines), 2)
        self.assertEqual(lines[1]["agent_type"], "Explore")
        self.assertEqual(lines[1]["agent_id"], "a1")
        self.assertEqual(lines[1]["globs"], ["src/**"])
        self.assertEqual(lines[1]["trigger_file_path"], "src/x.java")
        for key in ("time", "session_id", "file_path", "load_reason", "memory_type"):
            self.assertIn(key, lines[0])

    def test_log_keeps_the_newest_5000_lines(self):
        self.log.parent.mkdir(parents=True)
        filler = json.dumps({"old": "x" * 80})
        self.log.write_text((filler + "\n") * 5100, encoding="utf-8")
        run_hook("loaded", self.payload(session_id="newest"), env={"CLAUDE_PROJECT_DIR": str(self.project)})
        lines = self.log.read_text(encoding="utf-8").splitlines()
        self.assertEqual(len(lines), 5000)
        self.assertEqual(json.loads(lines[-1])["session_id"], "newest")


if __name__ == "__main__":
    unittest.main()
