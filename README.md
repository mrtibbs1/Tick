# Tick

A quick-entry checklist app (shopping, packing, errands) with the same frosted-glass look as Push 50.

## Adding items
- **Type:** enter an item and press **Next** on the keyboard. It's added and the box stays ready
  for the next one. Typing `milk, eggs, bread` adds three at once.
- **Say:** tap the mic and speak: *"milk next eggs next bread"*. Each phrase is added as you go and
  the mic keeps listening. Say **"done"** (or tap the mic again) to stop.
- **Suggestions:** things you've added before show up as chips above the box. Tap one to add it again.
- Adding something that's already ticked moves it back onto the list.

## Using a list
- Tap an item to tick it. It slides down into **Ticked**. Tap again to untick.
- Long-press an item to edit it. Swipe it either way to delete it (with Undo).
- **Text size:** Small, Medium or Large, set at the bottom of the home screen (or from the
  **•••** menu inside a list, which steps through the three). It scales all text in the app and
  works on top of the phone's own font size setting.
- **•••** menu: untick all (reuse the list next week), clear ticked, rename, delete list.

## Build
**GitHub Actions:** push this folder to a repo. The workflow builds `Tick.apk` and publishes it
as a GitHub Release. Open the release on your phone and tap **Tick.apk** to install.

**Android Studio:** File → Open → this folder → Run ▶.

Data is stored privately on the phone (`tick.json` in app storage). Voice uses the phone's own
speech recogniser (Google), so it needs the microphone permission.

## iPhone (web app)
The `docs/` folder is the iPhone version: the same app as a web app that installs to the Home Screen
and works offline. It's served by GitHub Pages at **https://mrtibbs1.github.io/Tick/**.
On the iPhone, open that address in Safari → Share → **Add to Home Screen**.

## Sharing a list by text (Android ↔ iPhone)
••• → **Share by text** sends a link that carries the whole list. No accounts or servers.
- **iPhone:** tap the link → the list opens → **Add to my lists**. If you use Tick from the Home
  Screen, tap **Copy for Tick app**, open Tick and tap **Paste a shared list**.
- **Android:** tap the link → **Open in Tick app** → **Add to my lists** (or merge into a list with
  the same name).
It's a copy: changes on one phone don't sync back. Share again to send an updated list.
