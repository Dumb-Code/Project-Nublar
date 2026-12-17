"""Run a command in its own, never-shown Windows window station, so it cannot touch the user's
screen, focus, mouse cursor or clipboard.

Usage: python run_on_hidden_desktop.py <working-dir> <log-file> <command line...>
The command runs through cmd.exe; stdout and stderr go to the log file. Exit code = the command's.
Child processes inherit the station, so use `gradlew --no-daemon` (a running Gradle daemon
lives on the user's desktop and would open the game window there).

A hidden desktop in the user's own station (WinSta0) is not enough: all desktops of a station share
one cursor limit, so a game that grabs the mouse there locks the user's real cursor. In a station of
its own, Windows refuses the grab. Tests: python -m unittest in this folder.
"""
import ctypes
import os
import sys
from ctypes import wintypes

user32 = ctypes.WinDLL("user32", use_last_error=True)
kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)

GENERIC_ALL = 0x10000000
CREATE_NEW_CONSOLE = 0x00000010
CREATE_UNICODE_ENVIRONMENT = 0x00000400
STARTF_USESHOWWINDOW = 0x00000001
SW_HIDE = 0
INFINITE = 0xFFFFFFFF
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


def main():
    workdir, log_file = sys.argv[1], sys.argv[2]
    # Quote the program, so a path with spaces works; /s makes cmd strip only the outer quotes.
    command = " ".join([f'"{sys.argv[3]}"'] + sys.argv[4:])
    station, desktop, desktop_path = create_desktop()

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
    kernel32.WaitForSingleObject(info.hProcess, INFINITE)
    code = wintypes.DWORD()
    kernel32.GetExitCodeProcess(info.hProcess, ctypes.byref(code))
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
