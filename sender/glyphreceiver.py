import ctypes
import socket
import numpy as np
import cv2
import mss
import time
import keyboard

# SETTINGS
matrixsize = 25
fps = 12
portinput = input("Enter port (default: 54231): ").strip()
port = int(portinput) if portinput else 54231  # matches the app's default
ipinput = input("Enter phone IP address (blank = find it automatically): ").strip()

sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)

def findPhone(tries=5):
    """Broadcast on every network adapter; the phone answers with GLYPH_HERE
    if the Glyph Receiver toy is active and started."""
    # One socket per adapter: a plain broadcast can leave through a VPN adapter (e.g. Radmin) and never reach Wi-Fi
    ips = {info[4][0] for info in socket.getaddrinfo(socket.gethostname(), None, socket.AF_INET)}
    socks = []
    for ip in ips:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
        s.bind((ip, 0))
        s.setblocking(False)
        socks.append(s)
    try:
        for attempt in range(tries):
            print(f"Looking for phone on port {port}... ({attempt + 1}/{tries})")
            for s in socks:
                try:
                    s.sendto(b"GLYPH_DISCOVER", ("255.255.255.255", port))
                except OSError:
                    pass  # adapter can't broadcast; skip it
            deadline = time.time() + 1.0
            while time.time() < deadline:
                for s in socks:
                    try:
                        data, addr = s.recvfrom(64)
                    except (BlockingIOError, ConnectionResetError):
                        continue
                    if data == b"GLYPH_HERE":
                        return addr[0]
                time.sleep(0.02)
        return None
    finally:
        for s in socks:
            s.close()

if not ipinput:
    ipinput = findPhone()
    if not ipinput:
        print("Phone not found. Make sure the Glyph Receiver toy is showing on the matrix,")
        print("you pressed Start in the app, and both devices are on the same Wi-Fi. Or enter the IP manually.")
        raise SystemExit(1)
    print(f"Found phone at {ipinput}")

sock.setblocking(False)  # so checking for phone messages never stalls the stream
sct = mss.MSS()
monitor = sct.monitors[1]

frametiming = 1 / fps

print(f"Streaming to {ipinput}:{port}")
print("Press 'Q' to exit")
print("Long-press the Glyph Button on the phone to play/pause media")

def onLongPress():
    # keyboard.send("play/pause media") sends a scan code many players ignore; the virtual key works everywhere
    VK_MEDIA_PLAY_PAUSE = 0xB3
    ctypes.windll.user32.keybd_event(VK_MEDIA_PLAY_PAUSE, 0, 0, 0)
    ctypes.windll.user32.keybd_event(VK_MEDIA_PLAY_PAUSE, 0, 2, 0)  # 2 = key up

def checkPhoneMessages():
    while True:
        try:
            data, _ = sock.recvfrom(64)
        except (BlockingIOError, ConnectionResetError):
            return  # nothing waiting (Windows reports an unreachable phone as a reset)
        if data == b"LONGPRESS":
            print("Long-press from phone")
            onLongPress()

while True:
    start = time.time()

    # SCREEN CAPTURE 
    img = np.array(sct.grab(monitor))
    gray = cv2.cvtColor(img, cv2.COLOR_BGRA2GRAY)

    height, width = gray.shape

    # CROP TO SQUARE
    size = min(width, height)
    x0 = (width - size) // 2
    y0 = (height - size) // 2
    square = gray[y0:y0+size, x0:x0+size]

    resized = cv2.resize(square, (matrixsize, matrixsize), interpolation=cv2.INTER_AREA)
    resized = cv2.equalizeHist(resized)

    # 625 raw bytes (0-255); the app scales them to the matrix's 0-2047
    sock.sendto(resized.astype(np.uint8).tobytes(), (ipinput, port))
    
    checkPhoneMessages()

    if keyboard.is_pressed('q'):
        break

    elapsed = time.time() - start
    time.sleep(max(0, frametiming - elapsed))

sock.close()
print("Streaming stopped")