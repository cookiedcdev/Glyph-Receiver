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
portinput = input("Enter port (default: 6006): ").strip()
port = int(portinput) if portinput else 6006

sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
sct = mss.MSS()
monitor = sct.monitors[1]

frametiming = 1 / fps

print(f"Streaming to {ipinput}:{port}")
print("Press 'Q' to exit")

def toGlyphBrightness(img, maxbrightness):
    scaled = (img.astype(np.int32) * maxbrightness // 255).astype(np.int16)
    return scaled

def createArrayString(pixeldata):
    flatdata = pixeldata.flatten()
    return ','.join(map(str, flatdata.tolist()))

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

    gbdata = toGlyphBrightness(resized, 2047)
    astring = createArrayString(gbdata)

    sock.sendto(astring.encode('utf-8'), (ipinput, port))
    
    if keyboard.is_pressed('q'):
        break

    elapsed = time.time() - start
    time.sleep(max(0, frametiming - elapsed))

sock.close()
print("Streaming stopped")