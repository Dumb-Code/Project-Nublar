"""Run a command in its own, never-shown Windows window station, so it cannot touch the user's
screen, focus, mouse cursor or clipboard.

Usage: python run_on_hidden_desktop.py <working-dir> <log-file> <command line...>
The command runs through cmd.exe; stdout and stderr go to the log file. Exit code = the command's.
Child processes inherit the station, so use `gradlew --no-daemon` (a running Gradle daemon
lives on the user's desktop and would open the game window there).

A hidden desktop in the user's own station (WinSta0) is not enough: all desktops of a station share
one cursor limit, so a game that grabs the mouse there locks the user's real cursor. In a station of
its own, Windows refuses the grab.
As a second guard the launcher watches the user's real cursor limit. When it gets smaller during the
run, the launcher stops the run, frees the cursor and exits with 92. It cannot tell who set the limit,
so a game that the user plays at the same time also stops the run. A run over MAX_SECONDS is stopped
too (exit 93). Tests: python -m unittest in this folder.
"""
import ctypes
import os
import subprocess
import sys
import time
from ctypes import wintypes

user32 = ctypes.WinDLL("user32", use_last_error=True)
kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)

GENERIC_ALL = 0x10000000
CREATE_NEW_CONSOLE = 0x00000010
CREATE_UNICODE_ENVIRONMENT = 0x00000400
STARTF_USESHOWWINDOW = 0x00000001
SW_HIDE = 0
WAIT_OBJECT_0 = 0
POLL_MS = 50
MAX_SECONDS = 90 * 60
EXIT_CURSOR_LIMITED = 92
EXIT_TOO_LONG = 93
DESKTOP_NAME = "NublarClientGameTest"
UOI_NAME = 2


class STARTUPINFOW(ctypes.Structure):
    _fields_ = [
        ("cb", wintypes.DWORD), ("lpReserved", wintypes.LPWSTR), ("lpDesktop", wintypes.LPWSTR),
        ("lpTitle", wintypes.LPWSTR), ("dwX", wintypes.DWORD), ("dwY", wintypes.DWORD),
        ("dwXSize", wintypes.DWORD), ("dwYSize", wintypes.DWORD),
        ("dwXCountChars", wintypes.DWORD), ("dwYCountChars", wintypes.DWORD),
        ("dwFillAttribute", wintypes.DWORD), ("dwFlags", wintypes.DWORD),
        ("wShowWindow", wintypes.WORD), ("cbReserved2", wintypes.WORD),
        ("lpReserved2", ctypes.POINTER(ctypes.c_byte)), ("hStdInput", wintypes.HANDLE),
        ("hStdOutput", wintypes.HANDLE), ("hStdError", wintypes.HANDLE),
    ]


class PROCESS_INFORMATION(ctypes.Structure):
    _fields_ = [("hProcess", wintypes.HANDLE), ("hThread", wintypes.HANDLE),
                ("dwProcessId", wintypes.DWORD), ("dwThreadId", wintypes.DWORD)]


def create_desktop():
    """Make a window station with one desktop. Return both handles and the path "station\\desktop"."""
    user32.CreateWindowStationW.restype = wintypes.HANDLE
    user32.CreateWindowStationW.argtypes = [wintypes.LPCWSTR, wintypes.DWORD, wintypes.DWORD,
                                            ctypes.c_void_p]
    user32.GetProcessWindowStation.restype = wintypes.HANDLE
    user32.SetProcessWindowStation.argtypes = [wintypes.HANDLE]
    user32.GetUserObjectInformationW.argtypes = [wintypes.HANDLE, ctypes.c_int, ctypes.c_void_p,
                                                 wintypes.DWORD, ctypes.c_void_p]
    user32.CreateDesktopW.restype = wintypes.HANDLE
    user32.CreateDesktopW.argtypes = [wintypes.LPCWSTR, wintypes.LPCWSTR, ctypes.c_void_p,
                                      wintypes.DWORD, wintypes.DWORD, ctypes.c_void_p]
    # Windows picks the name: only an administrator may choose one.
    station = user32.CreateWindowStationW(None, 0, GENERIC_ALL, None)
    if not station:
        raise ctypes.WinError(ctypes.get_last_error())
    name = ctypes.create_unicode_buffer(256)
    if not user32.GetUserObjectInformationW(station, UOI_NAME, name, ctypes.sizeof(name), None):
        raise ctypes.WinError(ctypes.get_last_error())
    if name.value.lower() == "winsta0":
        raise RuntimeError("Windows gave the user's own window station: nothing was started")
    # A desktop is made in the station of the calling process, so switch there and back.
    own = user32.GetProcessWindowStation()
    if not user32.SetProcessWindowStation(station):
        raise ctypes.WinError(ctypes.get_last_error())
    desktop = user32.CreateDesktopW(DESKTOP_NAME, None, None, 0, GENERIC_ALL, None)
    error = ctypes.get_last_error()
    user32.SetProcessWindowStation(own)
    if not desktop:
        raise ctypes.WinError(error)
    return station, desktop, name.value + "\\" + DESKTOP_NAME


def cursor_limit():
    """The area that the user's real cursor can move in: left, top, right, bottom."""
    rect = wintypes.RECT()
    if not user32.GetClipCursor(ctypes.byref(rect)):
        return None  # for example while the PC is locked
    return rect.left, rect.top, rect.right, rect.bottom


def is_smaller(limit, before):
    return (limit is not None and before is not None
            and (limit[2] - limit[0] < before[2] - before[0]
                 or limit[3] - limit[1] < before[3] - before[1]))


def wait_and_guard(process, pid, before):
    """Wait for the run. Return None when it ended by itself, else the exit code of the guard."""
    end = time.monotonic() + MAX_SECONDS
    while kernel32.WaitForSingleObject(process, POLL_MS) != WAIT_OBJECT_0:
        limited = is_smaller(cursor_limit(), before)
        if limited or time.monotonic() > end:
            # /T also ends the game, which is a grandchild of this process.
            subprocess.run(["taskkill", "/PID", str(pid), "/T", "/F"], capture_output=True)
            if limited:
                user32.ClipCursor(None)
                print("STOPPED: the user's mouse cursor was limited during the run")
                return EXIT_CURSOR_LIMITED
            print(f"STOPPED: the run took more than {MAX_SECONDS // 60} minutes")
            return EXIT_TOO_LONG
    return None


def main():
    workdir, log_file = sys.argv[1], sys.argv[2]
    # Quote the program, so a path with spaces works; /s makes cmd strip only the outer quotes.
    command = " ".join([f'"{sys.argv[3]}"'] + sys.argv[4:])
    station, desktop, desktop_path = create_desktop()

    before = cursor_limit()
    startup = STARTUPINFOW()
    startup.cb = ctypes.sizeof(startup)
    startup.lpDesktop = desktop_path
    startup.dwFlags = STARTF_USESHOWWINDOW
    startup.wShowWindow = SW_HIDE
    info = PROCESS_INFORMATION()
    cmdline = ctypes.create_unicode_buffer(f'cmd.exe /d /s /c "{command} > "{log_file}" 2>&1"')
    kernel32.CreateProcessW.argtypes = [
        wintypes.LPCWSTR, wintypes.LPWSTR, ctypes.c_void_p, ctypes.c_void_p, wintypes.BOOL,
        wintypes.DWORD, ctypes.c_void_p, wintypes.LPCWSTR, ctypes.POINTER(STARTUPINFOW),
        ctypes.POINTER(PROCESS_INFORMATION)]
    ok = kernel32.CreateProcessW(None, cmdline, None, None, False, CREATE_NEW_CONSOLE,
                                 None, workdir, ctypes.byref(startup), ctypes.byref(info))
    if not ok:
        raise ctypes.WinError(ctypes.get_last_error())
    kernel32.WaitForSingleObject.argtypes = [wintypes.HANDLE, wintypes.DWORD]
    stopped = wait_and_guard(info.hProcess, info.dwProcessId, before)
    code = wintypes.DWORD()
    kernel32.GetExitCodeProcess(info.hProcess, ctypes.byref(code))
    if stopped is not None:
        code.value = stopped
    kernel32.CloseHandle(info.hThread)
    kernel32.CloseHandle(info.hProcess)
    user32.CloseDesktop.argtypes = [wintypes.HANDLE]
    user32.CloseDesktop(desktop)
    user32.CloseWindowStation.argtypes = [wintypes.HANDLE]
    user32.CloseWindowStation(station)
    print("exit", code.value)
    sys.exit(code.value)


if __name__ == "__main__":
    main()
