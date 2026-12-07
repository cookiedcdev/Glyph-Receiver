# <img src="https://raw.githubusercontent.com/Tarikul-Islam-Anik/Animated-Fluent-Emojis/master/Emojis/Travel%20and%20places/Fire.png" alt="Fire" width="35" height="35" />Glyph Receiver

<img 
  src="https://img.shields.io/github/downloads/cookiedcdev/Glyph-Receiver/total?style=for-the-badge&logo=github&label=Total%20app%20downloads%20from%20github:&color=ff0000&labelColor=000000"
  style="height:40px; border-radius:12px;">

Mirror your PC screen on the Nothing Phone (3) Glyph Matrix, and use the Glyph Button as a remote for your PC.

---

## How to use the app?

1. **Download everything**
   - Download the latest **APK** from the Releases section
   - Download this repository (the PC script is in the `sender` folder)

2. **Set up the script**
   - Install dependencies:
     ```bash
     cd sender
     pip install -r requirements.txt
     ```

3. **Set up your phone**
   - Install the APK
   - Short-press the Glyph Button until **Glyph Receiver** is showing on the Glyph Matrix
   - Open the app and press **Start**

4. **Start using**
   - Run the script on your computer:
     ```bash
     python glyphreceiver.py
     ```
   - Choose **1** to mirror your screen or **2** for remote only
   - The script finds your phone automatically (both need to be on the same Wi-Fi)

---

## Glyph Remote

Long-press the Glyph Button, then let go. The Glyph Matrix shows what will happen:

| Long-press | Action |
|---|---|
| Once | Play / pause |
| Twice | Next track |
| Three times | Mute mic |

### Change the actions

Edit `sender/remote_config.json`:

```json
{
  "press_once": "playpause",
  "press_twice": "next",
  "press_three_times": "mute",
  "mute_hotkey": "ctrl+shift+m"
}
```

Available actions: `playpause`, `next`, `prev`, `volup`, `voldown`, `mute`, `lock`, `screenshot`,
`hotkey:ctrl+alt+r` (any key combo), `run:notepad` (any program).

`mute` presses `mute_hotkey`. Set the same shortcut as your mute key in Discord or Teams.

---

## Tips

- Adjust **brightness** and **gamma** on the Mirror tab if the image looks washed out
- If the script can't find your phone, make sure Glyph Receiver is showing on the matrix and you pressed **Start**
- After updating the app, select Glyph Receiver on the matrix again

---

## Building the app yourself

Open the project in Android Studio and press Run. Needs a Nothing Phone (3).
