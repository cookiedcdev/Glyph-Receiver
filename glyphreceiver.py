import ctypes
import json
import os
import socket
import subprocess
import time

import cv2
import keyboard
import mss
import numpy as np

PORT = 54231
MATRIX_SIZE = 25
FPS = 12

SETTINGS_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "remote_config.json")
DEFAULT_SETTINGS = {
    "press_once": "playpause",
    "press_twice": "next",
    "press_three_times": "mute",
    "mute_hotkey": "ctrl+shift+m",
}
GESTURES = {"HOLD_1": "press_once", "HOLD_2": "press_twice", "HOLD_3": "press_three_times"}

ACTION_NAMES = {
    "playpause": "Play / pause",
    "next": "Next track",
    "prev": "Previous track",
    "volup": "Volume up",
    "voldown": "Volume down",
    "mute": "Mute mic",
    "lock": "Lock PC",
    "screenshot": "Screenshot",
}
MEDIA_KEYS = {"playpause": 0xB3, "next": 0xB0, "prev": 0xB1, "volup": 0xAF, "voldown": 0xAE}

sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
phone_ip = None
muted = False


def load_settings():
    if not os.path.exists(SETTINGS_FILE):
        with open(SETTINGS_FILE, "w") as f:
            json.dump(DEFAULT_SETTINGS, f, indent=2)
    with open(SETTINGS_FILE) as f:
        return {**DEFAULT_SETTINGS, **json.load(f)}


def action_name(action):
    if action.startswith("hotkey:"):
        return f"Press {action[7:]}"
    if action.startswith("run:"):
        return f"Run {action[4:]}"
    return ACTION_NAMES.get(action, action)


def find_phone():
    # Ask every network adapter, so VPN adapters don't hide the phone
    addresses = {info[4][0] for info in socket.getaddrinfo(socket.gethostname(), None, socket.AF_INET)}
    searchers = []
    for address in addresses:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
        s.bind((address, 0))
        s.setblocking(False)
        searchers.append(s)
    try:
        for _ in range(5):
            for s in searchers:
                try:
                    s.sendto(b"GLYPH_DISCOVER", ("255.255.255.255", PORT))
                except OSError:
                    pass
            deadline = time.time() + 1
            while time.time() < deadline:
                for s in searchers:
                    try:
                        data, (ip, _) = s.recvfrom(64)
                    except (BlockingIOError, ConnectionResetError):
                        continue
                    if data == b"GLYPH_HERE":
                        return ip
                time.sleep(0.02)
        return None
    finally:
        for s in searchers:
            s.close()


def connect():
    print("Looking for your phone...")
    while True:
        ip = find_phone()
        if ip:
            print(f"Connected to {ip}\n")
            return ip
        print("\nCouldn't find your phone. Check that:")
        print("  - Glyph Receiver is showing on the Glyph Matrix")
        print("  - you pressed Start in the app")
        print("  - your phone and PC are on the same Wi-Fi")
        typed = input("\nPress Enter to try again, or type your phone's IP address: ").strip()
        if typed:
            return typed


def send_to_phone(message):
    try:
        sock.sendto(message.encode(), (phone_ip, PORT))
    except OSError:
        pass


def press_media_key(key):
    ctypes.windll.user32.keybd_event(key, 0, 0, 0)
    ctypes.windll.user32.keybd_event(key, 0, 2, 0)


def run_action(action):
    global muted
    if action in MEDIA_KEYS:
        press_media_key(MEDIA_KEYS[action])
    elif action == "mute":
        keyboard.send(settings["mute_hotkey"])
        muted = not muted
        send_to_phone(f"GLYPH_MUTE {int(muted)}")
    elif action == "lock":
        ctypes.windll.user32.LockWorkStation()
    elif action == "screenshot":
        keyboard.send("windows+shift+s")
    elif action.startswith("hotkey:"):
        keyboard.send(action[7:])
    elif action.startswith("run:"):
        subprocess.Popen(action[4:], shell=True)


def handle_button_presses():
    while True:
        try:
            data, _ = sock.recvfrom(64)
        except (BlockingIOError, ConnectionResetError):
            return
        setting = GESTURES.get(data.decode(errors="ignore"))
        if setting:
            action = settings[setting]
            if action == "mute":
                print(f"  {'Mic live' if muted else 'Mic muted'}")
            else:
                print(f"  {action_name(action)}")
            run_action(action)


def run_remote():
    print("Remote is on. Press Q to quit.\n")
    while not keyboard.is_pressed("q"):
        send_to_phone("GLYPH_HELLO")
        for _ in range(20):
            handle_button_presses()
            time.sleep(0.05)


def run_mirror():
    print("Mirroring your screen. Press Q to quit.\n")
    screen = mss.MSS()
    monitor = screen.monitors[1]
    while not keyboard.is_pressed("q"):
        started = time.time()

        gray = cv2.cvtColor(np.array(screen.grab(monitor)), cv2.COLOR_BGRA2GRAY)
        height, width = gray.shape
        size = min(width, height)
        top, left = (height - size) // 2, (width - size) // 2
        square = gray[top:top + size, left:left + size]
        frame = cv2.equalizeHist(cv2.resize(square, (MATRIX_SIZE, MATRIX_SIZE), interpolation=cv2.INTER_AREA))
        sock.sendto(frame.astype(np.uint8).tobytes(), (phone_ip, PORT))

        handle_button_presses()
        time.sleep(max(0, 1 / FPS - (time.time() - started)))


settings = load_settings()

print("=" * 40)
print("  GLYPH RECEIVER")
print("=" * 40)
print("  1  Mirror my screen")
print("  2  Remote only")
mode = input("\nChoose 1 or 2 (Enter = 1): ").strip()
print()

phone_ip = connect()
sock.setblocking(False)
send_to_phone("GLYPH_MUTE 0")

print("Long-press the Glyph Button:")
print(f"  once         {action_name(settings['press_once'])}")
print(f"  twice        {action_name(settings['press_twice'])}")
print(f"  three times  {action_name(settings['press_three_times'])}\n")

try:
    if mode == "2":
        run_remote()
    else:
        run_mirror()
except KeyboardInterrupt:
    pass

sock.close()
print("\nStopped. See you next time!")
