# Getting started

FujiNet Go Channel F is a Fairchild Channel F with a FujiNet cartridge in its slot. The FujiNet runs inside the app, so CONFIG comes up at once and can boot programs from the network.

1. **Pick a program in CONFIG.** Choose a host (the SD folder or a server on the network) and a program on it: tilt the stick up and down, and **PUSH** opens. FujiNet sends it to the cartridge and it starts. See [FujiNet](#fujinet).
2. **Or open a cartridge of your own.** **Cartridges** in the menu takes a `.bin` or `.chf` image, or a `.zip` of one. A Videocart also needs the console's BIOS, which you import once. See [The BIOS](#the-bios).
3. **Play.** Use the controllers on the screen, a gamepad or a keyboard. See [Controllers and keys](#controllers-and-keys).

## This Help

The box at the top finds every section that has all the words you type. The **?** on a page opens the topic for that page.

# The screen

The picture is at the top with a controller under it. Hold the device sideways and the controls move to both sides of the picture. The menu is the button with three lines; on a TV, or with a gamepad, press **Back**.

The bar over the picture has the status, and buttons for the on-screen controls, cartridges, FujiNet's configuration page and Reset to CONFIG. The dot is lit while the cartridge is connected to FujiNet, and the text names the cartridge or FujiNet's state.

Messages (a cartridge opened, a gamepad connected) show for a few seconds over the picture.

## Reset

- **Reset to CONFIG** turns the console off and on: it ejects the cartridge and boots CONFIG. It is the way out of a game.
- **RESET** is the console's own button: it starts the cartridge over.

## Behind other apps

The console and FujiNet keep running while you use another app, so a network game stays connected. A notification shows they are running. They are silent there unless **Sound behind other apps** is on in [Settings](#settings). **Shut down**, in the menu and in the notification, stops everything.

## On a TV

Many TVs have no file picker. There are two other ways to bring in a cartridge or the BIOS:

- **From a file manager app**: choose the file and open it with, or share it to, FujiNet Go Channel F.
- **From a computer**: copy the files to the TV's folder `Android/data/online.fujinet.go.channelf/files`, for example with `adb push`. Then choose **Open a file…** in the app, **Import…** on the BIOS page, or **Import cartridge to SD** for CONFIG to boot them. The app takes them in and empties the folder. A single cartridge starts at once; more go under **Opened before**.

CONFIG boots programs from the network without any of this.

# Controllers and keys

Each of the Channel F's two hand controllers is one knob that moves four ways, all of them at once if you like:

- **Tilt** it any of eight ways, as a stick.
- **Twist** it left (counter-clockwise) or right (clockwise).
- **Pull** it up.
- **Push** it down. This is fire in most games.

The **right controller is player 1** and the **left controller is player 2**. The console has four numbered buttons, **1 TIME**, **2 MODE**, **3 HOLD** and **4 START**, and **RESET**.

What is held lights up, whoever holds it, so the screen also shows what a gamepad or a keyboard does.

## The controllers on the screen

- **The stick** goes eight ways. Slide round it without lifting; the middle lets go.
- **PUSH** is the large key for the other thumb, with **PULL** above it and a twist on each side. A thumb can slide from one to the next, and any of them can be held while the stick is tilted.
- **TWIST** changes the two twist keys for a strip: put a thumb on it and slide sideways, and the knob twists that way for as long as the thumb moves. It suits games that steer a bat with the twist.
- **HAND** chooses the controller: right, left or, on a tablet, both.
- **1 to 4** and **RESET** are the console's.

**The stick is under**, in the menu, swaps the two thumbs. The app keeps what you choose for each cartridge. **Touch controls** in the menu hides everything but the picture.

## Gamepads

USB and Bluetooth gamepads are picked up as they are connected. The first is player 1 and the next player 2; or choose a player for each in **Controllers and keys**, which is remembered.

| Gamepad | Does |
|---|---|
| D-pad, left stick | tilt |
| L and R | twist left, twist right |
| A | push |
| B | pull |
| X | 1 TIME |
| Select | 2 MODE |
| Y | 3 HOLD |
| Start | 4 START |
| Right stick | sideways twists, up pulls, down pushes |
| Guide | the menu |

**Right stick works the knob** can be switched off. **Back**, on the device, opens the menu.

## TV remote

The arrows tilt player 1's stick and **OK** pushes. **Rewind** and **Fast forward** twist left and right, and the **red**, **green**, **yellow** and **blue** keys are the buttons 1 to 4, if the remote has them.

For the rest, press **Play/Pause**, or choose **Controls** in the menu: the buttons and the knob come up beside the picture, the arrows go from one to the next and **OK** presses it. **Back** puts them away.

## Keyboard

Keys go by where they are on a US keyboard.

| Does | Player 1 | Player 2 |
|---|---|---|
| Tilt | the arrow keys | number pad <kbd>8</kbd> <kbd>2</kbd> <kbd>4</kbd> <kbd>6</kbd> |
| Twist left | <kbd>Z</kbd> | number pad <kbd>7</kbd> |
| Twist right | <kbd>X</kbd> | number pad <kbd>9</kbd> |
| Pull | <kbd>C</kbd> | number pad <kbd>.</kbd> |
| Push | <kbd>Space</kbd> | number pad <kbd>0</kbd> |

<kbd>1</kbd> to <kbd>4</kbd> are the console's buttons, <kbd>F1</kbd> is RESET and <kbd>Escape</kbd> is Reset to CONFIG.

The app keeps <kbd>F9</kbd> (touch controls), <kbd>F11</kbd> (full screen), <kbd>Ctrl+O</kbd> (open a file), <kbd>Ctrl+R</kbd> (Reset to CONFIG), <kbd>Ctrl+,</kbd> (Settings) and <kbd>Ctrl+Shift+H</kbd> (Help).

## Map

Under **Map**, pick a control and press the key or the gamepad button it should have. A key or a button does one thing: giving it a new job takes it from the old one. The bin takes both off a control, and **Defaults** puts everything back. **Show bindings on the controls** writes them on the screen's controls.

# Cartridges

A cartridge is a `.bin` or `.chf` file, or a `.zip` of one. The app tells the two kinds apart by what is in them:

- **FujiNet programs** run in the FujiNet cartridge, can use the network, and need no BIOS.
- **Videocarts**, the console's own games, run as they are and need the console's [BIOS](#the-bios). Maze, Hangman, Chess and the multi-game cartridges have extra hardware, which the app has too.

## Open a cartridge

**Cartridges** in the menu, then **Open a file…**, runs the file. The app keeps a copy, listed under **Opened before**; the bin removes it. The cartridge starts again next time; **Eject cartridge** or **Reset to CONFIG** forgets it. What the console cannot run is refused with the reason.

## Import a cartridge to SD

**Import cartridge to SD** copies a cartridge into FujiNet's SD folder, so CONFIG can list it and boot it. The FujiNet cartridge holds FujiNet programs, and plain Videocarts of up to 16K; Maze, Hangman, Chess and the multi-game cartridges have to be opened instead.

# FujiNet

The FujiNet is FujiNet's own firmware, running inside the app, and the cartridge in the slot is its connection to the console.

## CONFIG

CONFIG is FujiNet's program for choosing what to run. The stick goes up and down the list and **PUSH** opens a host or a folder, or starts a program. The bottom line has what else a screen uses.

| Button | In CONFIG |
|---|---|
| 1 TIME | the page before |
| 2 MODE | up a folder, back, cancel, name, delete |
| 3 HOLD | the next page |
| 4 START | the same as **PUSH** |

**Reset to CONFIG** brings CONFIG back from a game.

## Configuration

**Configuration** opens FujiNet's own settings page: hosts, files and the rest. Only this device can reach it. **Restart FujiNet** starts FujiNet again under a running console.

## The console log

**Console log** shows what FujiNet prints, following the end while you are at the bottom. **Copy** puts it on the clipboard.

## An external FujiNet

**External FujiNet** in Settings skips the built-in one and connects to another FujiNet at the address you give, for example `192.168.1.20:11526`. Leave it empty for `127.0.0.1:11526`. That FujiNet must be listening there (its `[BOIP]` port). Use its own page and log.

# Settings

## Model

- **Channel F**: the console of 1976.
- **System II**: the revision of 1978.
- **Videoplay** and **Videoplay 2**: the same two as Saba sold them in Germany, for PAL televisions. They run at 50 frames a second instead of 60, with other colours and a slightly faster processor.

## The BIOS

The console's BIOS is Fairchild's own copyrighted program, so it does not come with this app. CONFIG and FujiNet programs do not need it: a small stand-in of the app's own runs them. Videocarts do.

**BIOS files** in Settings imports it. The page also opens by itself when a Videocart needs the BIOS, and the game starts when it is in. It is two files of 1K:

| File | Is |
|---|---|
| `sl31253` | the first half, from the Channel F |
| `sl90025` | the first half, from the System II |
| `sl31254` | the second half, the same in both |

You need the second half and either first half. The app knows them by what is in them, whatever they are called, and takes a `.zip` that holds them, such as MAME's `channelf.zip`. **BIOS** chooses which first half runs; **Automatic** is the model's own. **None** always runs the stand-in.

## Picture

- **TV aspect**: 4:3, as a television showed it, or square pixels.
- **Smooth scaling** blends the pixels when the picture is stretched; off leaves them sharp.
- **Full screen** hides the system's bars.

## Sound

- **Volume** is the console's own, under the device's.
- **Sound behind other apps** keeps it audible while you use something else.

# Troubleshooting

- **FujiNet is not connected**: it is still starting, it is off in Settings, or the external address is wrong. The cartridge tries again by itself.
- **MODE or HOLD does the wrong thing in a FujiNet game**: some games have the two names the other way round. Where one says MODE, press **3 HOLD**, and where it says HOLD, press **2 MODE**.
- **A Videocart shows a menu letter or a number and waits**: choose with the numbered buttons, and **4 START** starts. A few games, such as Alien Invasion, look at the buttons only now and then: hold one for a second.
- **A Videocart asks for the BIOS**: import it. See [The BIOS](#the-bios).
- **It steers by itself**: a gamepad's stick drifts. Put the pad on another player, or switch **Use gamepads** off, in [Controllers and keys](#controllers-and-keys).
- **A gamepad does nothing**: it may be the other player, or its buttons may be given other jobs. See [Gamepads](#gamepads).
- **No sound**: check both volumes. The console only beeps. Another app may have the sound: leave this one and come back.
- **It stops in the background**: some devices stop apps to save power. Allow this one to run in the background in the device's battery settings.

# About and licences

FujiNet Go Channel F is free software under the GNU General Public License, version 3 or later. Copyright © 2026 Thomas Cherryhomes.

- **The console** comes from MAME: the Channel F by Juergen Buchmueller, Frank Palazzolo and Sean Riddle (GPL-2.0-or-later), its F8 processor by Juergen Buchmueller and its cartridges by Fabio Priuli (BSD-3-Clause).
- **The FujiNet firmware** (GPL-3.0-or-later) runs inside the app, and the cartridge's own sources are the firmware's.
- **Oboe** (Apache-2.0) plays the sound. **Mbed TLS** (Apache-2.0 or GPL-2.0-or-later) secures FujiNet's connections.
- **The stand-in BIOS** was written for FujiNet Go. No part of the console's BIOS and no Videocart is in the app.

FujiNet Go Channel F is not made or endorsed by the owners of the names Fairchild, Channel F, Videocart, Saba or Videoplay.

[fujinet.online](https://fujinet.online/) · [Report an issue](https://github.com/FujiNetWIFI/fujinet-go-channelf/issues)
