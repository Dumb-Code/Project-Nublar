"""A program started by run_on_hidden_desktop.py must not be able to touch the user's real cursor.

Run: python -m unittest (in this folder). It opens nothing and takes a few seconds.
"""
import ctypes
import json
import subprocess
import sys
import tempfile
import time
import unittest
from ctypes import wintypes
from pathlib import Path

LAUNCHER = Path(__file__).with_name("run_on_hidden_desktop.py")

# If the launcher ever fails to isolate it, the grab is one pixel smaller than the limit in use
# and is released at once, so the user does not notice the test.
GRAB = '''
import ctypes, json, sys
from ctypes import wintypes
user32 = ctypes.WinDLL("user32", use_last_error=True)
left, top, right, bottom = map(int, sys.argv[2:6])
limit = wintypes.RECT(left, top, right - 1, bottom)
grabbed = bool(user32.ClipCursor(ctypes.byref(limit)))
error = ctypes.get_last_error()
if grabbed:
    user32.ClipCursor(None)
moved = bool(user32.SetCursorPos(*map(int, sys.argv[6:8])))
open(sys.argv[1], "w").write(json.dumps({"grabbed": grabbed, "error": error, "moved": moved}))
sys.exit(7)
'''


@unittest.skipUnless(sys.platform == "win32", "Windows only")
class HiddenRunTest(unittest.TestCase):
    def test_the_real_cursor_cannot_be_grabbed_or_moved(self):
        user32 = ctypes.WinDLL("user32")
        limit, place = wintypes.RECT(), wintypes.POINT()
        user32.GetClipCursor(ctypes.byref(limit))
        user32.GetCursorPos(ctypes.byref(place))
        with tempfile.TemporaryDirectory() as folder:
            script, result = Path(folder, "grab.py"), Path(folder, "result.json")
            script.write_text(GRAB, encoding="utf-8")
            numbers = [limit.left, limit.top, limit.right, limit.bottom, place.x, place.y]
            run = subprocess.run([sys.executable, str(LAUNCHER), folder, str(Path(folder, "log.txt")),
                                  sys.executable, str(script), str(result), *map(str, numbers)],
                                 timeout=60, capture_output=True, text=True)
            self.assertEqual(7, run.returncode, run.stdout + run.stderr)  # the command's own code
            seen = json.loads(result.read_text())
        self.assertEqual({"grabbed": False, "error": 5, "moved": False}, seen)  # 5: access denied


    def test_a_limited_cursor_stops_the_run_and_its_children(self):
        user32 = ctypes.WinDLL("user32")
        before = wintypes.RECT()
        user32.GetClipCursor(ctypes.byref(before))
        # One pixel smaller, so the user does not notice it.
        smaller = wintypes.RECT(before.left, before.top, before.right - 1, before.bottom)
        with tempfile.TemporaryDirectory() as folder:
            script, ticks = Path(folder, "run.py"), Path(folder, "ticks.txt")
            script.write_text("import sys, time\n"
                              "for i in range(600):\n"
                              "    open(sys.argv[1], 'w').write(str(i))\n"
                              "    time.sleep(0.05)\n", encoding="utf-8")
            run = subprocess.Popen([sys.executable, str(LAUNCHER), folder, str(Path(folder, "log.txt")),
                                    sys.executable, str(script), str(ticks)],
                                   stdout=subprocess.PIPE, text=True)
            try:
                self.wait_until(lambda: ticks.exists() or run.poll() is not None)
                self.assertIsNone(run.poll(), "the run ended before the cursor was limited")
                end = time.monotonic() + 10
                while run.poll() is None and time.monotonic() < end:
                    user32.ClipCursor(ctypes.byref(smaller))
                    time.sleep(0.02)
            finally:
                user32.ClipCursor(None)
                if run.poll() is None:
                    run.kill()
            out = run.communicate(timeout=10)[0]
            self.assertEqual(92, run.returncode, out)
            last = ticks.read_text()
            time.sleep(0.3)
            self.assertEqual(last, ticks.read_text(), "the child of the run still works")

    def wait_until(self, condition, seconds=15):
        end = time.monotonic() + seconds
        while not condition():
            self.assertLess(time.monotonic(), end, "nothing happened in time")
            time.sleep(0.02)


if __name__ == "__main__":
    unittest.main()
