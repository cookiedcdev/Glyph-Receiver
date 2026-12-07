import socket
import numpy as np
import cv2
import mss
import time
import keyboard

# SETTINGS
matrixsize = 25
fps = 12
ipinput = input("Enter phone IP address (default: 127.0.0.1): ").strip() or "127.0.0.1"
portinput = input("Enter port (default: 54231): ").strip()
port = int(portinput) if portinput else 54231  # matches the app's default

sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
sock.setblocking(False)  # so checking for phone messages never stalls the stream
sct = mss.MSS()
monitor = sct.monitors[1]

frametiming = 1 / fps

print(f"Streaming to {ipinput}:{port}")
print("Press 'Q' to exit")
print("Long-press the Glyph Button on the phone to play/pause media")

def onLongPress():
    keyboard.send("play/pause media")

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