"""Run one Codex turn with audio files attached, through `codex app-server`.

codex_launch.py starts this script when it gets --audio; do not start it by hand.
`codex exec` attaches images only (-i), but the app-server takes audio input items,
and gpt-6.3-astra lists audio among its input modalities (other Codex models do not).

It prints the same header lines that `codex exec` prints, so codex_launch.py checks
the model, the effort and the prompt the same way:

    model: <model the server started>
    reasoning effort: <effort the server started>
    session id: <thread id; give it to --resume>

Then it echoes the prompt, logs each item of the turn, writes the final agent message
to the --last file and exits 0 when the turn completes (1 when it fails).
"""
import argparse, json, os, pathlib, queue, shutil, subprocess, sys, threading

def say(*parts):
    print(*parts, flush=True)

class Server:
    """JSON-RPC over the stdio of `codex app-server`, one JSON message per line."""

    def __init__(self, overrides):
        exe = shutil.which("codex.cmd") or shutil.which("codex")
        cmd = [exe, "app-server"]
        for o in overrides:
            cmd += ["-c", o]
        self.proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                     stderr=subprocess.DEVNULL, text=True, encoding="utf-8")
        self.inbox, self.next_id = queue.Queue(), 0
        threading.Thread(target=self._read, daemon=True).start()

    def _read(self):
        for line in self.proc.stdout:
            if line.strip():
                self.inbox.put(json.loads(line))
        self.inbox.put(None)                       # the server exited

    def send(self, msg):
        self.proc.stdin.write(json.dumps(msg) + "\n")
        self.proc.stdin.flush()

    def request(self, method, params, on_event):
        self.next_id += 1
        rid = self.next_id
        self.send({"id": rid, "method": method, "params": params})
        while True:
            msg = self.next(on_event)
            if msg.get("id") == rid and "method" not in msg:
                if "error" in msg:
                    raise RuntimeError(f"{method}: {json.dumps(msg['error'])}")
                return msg["result"]

    def next(self, on_event, timeout=3600):
        msg = self.inbox.get(timeout=timeout)
        if msg is None:
            raise RuntimeError("codex app-server exited")
        if "method" in msg and "id" in msg:        # a request from the server: no one is here to answer
            self.send({"id": msg["id"], "error": {"code": -32601, "message": "no client to answer"}})
            say(f"[server request refused: {msg['method']}]")
        elif "method" in msg:
            on_event(msg)
        return msg

class Turn:
    def __init__(self):
        self.messages, self.status, self.error = [], None, None

    def on_event(self, msg):
        method, params = msg["method"], msg.get("params", {})
        if method == "item/completed":
            item = params.get("item", {})
            kind = item.get("type")
            if kind == "agentMessage":
                self.messages.append(item.get("text", ""))
                say("codex\n" + item.get("text", ""))
            elif kind == "commandExecution":
                say(f"exec {item.get('command')} (exit {item.get('exitCode')})")
            elif kind not in ("userMessage", "reasoning"):
                say(f"[{kind}]")
        elif method == "turn/completed":
            turn = params.get("turn", {})
            self.status, self.error = turn.get("status"), turn.get("error")
        elif method == "error":
            say("error " + json.dumps(params)[:500])

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--model", required=True); ap.add_argument("--effort", required=True)
    ap.add_argument("--prompt-file", required=True); ap.add_argument("--last", required=True)
    ap.add_argument("--audio", action="append", required=True); ap.add_argument("--resume")
    ap.add_argument("--network", action="store_true")
    a = ap.parse_args()
    sys.stdout.reconfigure(encoding="utf-8")       # the log is read as UTF-8; Windows would write cp1252
    prompt = pathlib.Path(a.prompt_file).read_text(encoding="utf-8")
    files = [pathlib.Path(f).resolve() for f in a.audio]
    for f in files:
        if not f.is_file():
            say(f"error: no audio file {f}")
            return 1
    overrides = ['approval_policy="never"']
    if a.network:
        overrides.append("sandbox_workspace_write.network_access=true")
    server, turn = Server(overrides), Turn()
    try:
        server.request("initialize", {"clientInfo": {"name": "codex_launch", "version": "1"}}, turn.on_event)
        server.send({"method": "initialized"})
        models = server.request("model/list", {}, turn.on_event).get("data", [])
        listed = next((m for m in models if m.get("id") == a.model), None)
        if listed is None or "audio" not in (listed.get("inputModalities") or []):
            say(f"error: {a.model} does not take audio input; use gpt-6.3-astra")   # else the file is dropped silently
            return 1
        thread_params = {"model": a.model, "approvalPolicy": "never", "cwd": os.getcwd(),
                         "config": {"model_reasoning_effort": a.effort}}
        if a.resume:
            started = server.request("thread/resume", {"threadId": a.resume, **thread_params}, turn.on_event)
        else:
            started = server.request("thread/start", thread_params, turn.on_event)
        thread_id = started["thread"]["id"]
        say(f"model: {started.get('model')}")
        say(f"reasoning effort: {started.get('reasoningEffort')}")
        say(f"session id: {thread_id}")
        say("user\n" + prompt)
        items = [{"type": "text", "text": prompt}]
        for f in files:                            # label each file so the answer can name it
            items += [{"type": "text", "text": f"Audio file: {f.name}"}, {"type": "localAudio", "path": str(f)}]
        say("audio: " + ", ".join(f.name for f in files))
        server.request("turn/start", {"threadId": thread_id, "effort": a.effort, "input": items}, turn.on_event)
        while turn.status is None:
            server.next(turn.on_event)
    except Exception as e:                          # noqa: BLE001 - log any failure, then exit 1
        say(f"error: {e}")
        return 1
    finally:
        server.proc.kill()
    pathlib.Path(a.last).write_text(turn.messages[-1] if turn.messages else "", encoding="utf-8")
    say(f"turn {turn.status}" + (f": {json.dumps(turn.error)}" if turn.error else ""))
    return 0 if turn.status == "completed" else 1

if __name__ == "__main__":
    sys.exit(main())
