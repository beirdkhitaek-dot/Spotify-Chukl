# 67 Phone v3 (sandbox)

A phone-in-phone with the 67UI look: its own home screen, pages, dock, app library, wallpapers and themes.
No root or unlocked bootloader needed.

Build: open in Android Studio, sync, Run on the phone. Open "67 Phone" like any app.
- Tap the top text on the home screen to choose which apps live in 67 Phone.
- Swipe up: library. Swipe down: search. Long-press an icon: App info / Remove.
- Long-press the clock: themes, accent, wallpaper, grid, icon shape.

## Engine (not included)
Engine.kt holds the slot. Right now StubEngine opens apps normally, so they are NOT isolated yet.
To make it a real sandbox, add a maintained VirtualApp-family library (it must support Android 13),
implement SandboxEngine.launch() with it (install a copy into the sandbox, start it there),
then set Engines.current in MainActivity.onCreate.
