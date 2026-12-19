<p align="center"><img src="docs/logo/logo-256.png" width="128" alt="DynaMusic logo"></p>

# DynaMusic

A music player with two modes. **Listen** is an everyday player built for high-res FLAC. **Session** is for tabletop RPG sessions: each **scene** has four moods (PAUSED, NORMAL, RAGED, ADVANTAGE), each with its own track, an image or video background and a visual **aura** that reacts to the music. During the game you switch moods with the keyboard and everything follows the moment.

Personal, non-commercial project.

![Listen mode: library with tag titles and the folder chip, a playlist with track lengths and total time, and the playback bar showing the file quality](docs/screenshot-listen.png)

![Session mode: scene bar, the Players see block with a live thumbnail, colored mood cards with the one playing filled in, and the Aura tab](docs/screenshot-main.png)

![Scene editor: moods on the left; track, look presets with Customize open, and background on the right](docs/screenshot-scene-editor.png)

![Playlists with the title, artist, album and length of each track, the playing row and the total time](docs/screenshot-playlists.png)

![Ambiance window with the Holy aura over a sample background](docs/screenshot-ambiance.png)

## Features

- **Listen and Session modes**: switch from the center of the header; it takes the color of the mood, and the app remembers the last mode.
- **Library** by folders, albums or artists, with tag titles, accent-insensitive search (**Ctrl+F**) and a fold button.
- **High-res audio**: FLAC and WAV through shared WASAPI, or exclusive for bit-perfect output. Follows changes of the Windows output device.
- **Scenes** with one track per mood, a background (image or video) and an aura per mood.
- **Reactive aura** that follows the kick, the snare and the melody without covering the center of the screen.
- **Ambiance window** to show on another monitor or fullscreen, with a live thumbnail of what the players see.
- **Play now and playlists** to play any track outside the moods, with the length of every track and the total time.
- **Import and export** playlists (`.m3u8`) and scenes (`.dynascene.json`), simple enough to have an AI write scenes for you. See [the guide](docs/import-export.md).
- **YouTube**: paste a link anywhere to play it, add it to a playlist or use it for a mood; search and download audio from the app.
- **Plugins**: install add-ons such as a boss health bar, a phone remote or scene effects, or write your own.

## Install

Download `DynaMusic-Setup-X.Y.Z.exe` from [Releases](https://github.com/DuhonHa/DynaMusic/releases) and run the installer. It bundles everything it needs (Java and ffmpeg), doesn't require admin rights and updates itself: when a new version is out, a notice lets you install it now, on close, later, or skip that version.

Optional: **Node.js** or **Deno** improve YouTube downloads.

## Usage

| Action | How |
|---|---|
| Load music | The folder chip above the library, or **File > Open music folder…** |
| Assign a track to a mood | Drag it onto the card, or right-click → **Assign to** |
| Switch mood | Keys **1 / 2 / 3 / 4** or click the card |
| Listen without assigning | Double-click in the library |
| Play on demand | Right-click → **Play now**, or **Enter** |
| YouTube | Paste a link with **Ctrl+V** and choose **Play now**, **Add to playlist** or **Use for** the active mood; **Enter** in the link field plays it; the search button browses |
| Scenes | **+ New** to create; its arrow has **Duplicate scene** and **Import scenes**. **Edit** opens the scene editor for tracks, looks and backgrounds; every change shows **Saved** with an **Undo** |
| Import and export | Drop `.m3u8` playlists or `.dynascene.json` scenes on the window, or use **Import** and **Export** in the playlists panel, **+ New > Import scenes** and **Export** in the scene editor, and the **File** menu. [Guide](docs/import-export.md) |
| Backgrounds | Drop an image or video on a mood card, or in **Edit** pick **Same as scene** or **Own background**; in the background editor drop or paste a file and drag the start and end marks |
| Tweak the aura live | **Aura** tab: it says if it follows the mood or overrides it; **Back to mood** undoes the override |
| Ambiance window | **Players see** block: **On screen** shows or hides it, the arrow picks the screen and **Fullscreen**. In the window, **F11** toggles fullscreen and **Esc** leaves it |
| Mini player | Button next to the volume. Always on top; drag it by the cover, resize it, or use the arrows to switch between the cover and a compact bar. The corner button goes back to the main window |
| Arrange the window | Drag the header to a screen edge or corner, use **Win + arrows**, or hover the maximize button for Windows snap layouts. On a narrow window the library stacks above the playlists; the arrow in the library header folds it |
| Keep it in the tray | **Settings > Minimize to tray**, then minimize; click the tray icon to come back, right-click it for the controls |

## Plugins

Plugins add features to DynaMusic and are installed separately. Open **Plugins > Manage plugins…** and drop a plugin `.jar` on the window, or copy it and press **Ctrl+V** there. Turn it on with its switch; its controls show in the **Plugins** tab. Uninstall it from the same window.

The plugins made for DynaMusic are in [`plugins/ready-to-install`](plugins/ready-to-install) and attached to each release:

| Plugin | What it does |
|---|---|
| Boss health bar | A boss bar on the scene; the audience sees only the name and the bar, you set the HP backstage. |
| Phone remote | A phone app (DynaMusic Remote): scan the code on screen and control play, pause, skip, volume and moods from the phone on the same Wi-Fi. It can be added to the home screen and reconnects by itself. |
| Beat pulse | Rings on the scene that pulse with the music. |

### Creating a plugin

A plugin is a Java module packaged as a `.jar` with a `dynamusic-plugin.json` manifest. It can draw on the scene or add its own scene layer, react to the music, control playback and volume, change the mood, move the ambiance window to another screen, add menu items and keep its own settings.

```bash
./mvnw install -DskipTests
./mvnw -f plugins/pom.xml package
```

Start by copying one of the projects in [`plugins/`](plugins). The full guide, with the manifest, the API and the build steps, is in [docs/plugins.md](docs/plugins.md).

## Audio formats

**Supported:** MP3, WAV, FLAC, AIFF, M4A, AAC, OGG, Opus, WMA and APE. They show up in the library, can be dragged in, and can be opened with DynaMusic from File Explorer.

**Need ffmpeg:** OGG, Opus, AAC, WMA, APE, M4A with ALAC, and WAV, AIFF or FLAC above 96 kHz (resampled to 96 kHz). The installer includes ffmpeg. Without ffmpeg those files stay in the list, dimmed, and playing them explains why; MP3, WAV, AIFF, M4A (AAC) and FLAC still work.

**Quality:** 24-bit audio is kept, with no dither or truncation to 16 bits. Below the title you can see the format, bit depth, sample rate and bitrate of the original file, highlighted when it is high-res (more than 16 bits or more than 48 kHz).

**Cache:** FLAC files and formats that go through ffmpeg are converted once to WAV in `%APPDATA%\DynaMusic\cache\audio`. The second play is instant and the next track in a playlist is prepared ahead of time. The maximum size ranges from 512 MB to 20 GB (2 GB by default) and is set in **Settings > Audio…**, which also shows the space used and lets you clear the cache. When it fills up, the least recently used files are deleted first.

**Tags:** title, artist, album and embedded cover art are read from FLAC, MP3, OGG, Opus and M4A. YouTube downloads are saved as MP3.

Your scenes and downloads are stored in `%APPDATA%\DynaMusic` and are not deleted when you update or uninstall.

## Run from source

With JDK 25 ([Amazon Corretto](https://aws.amazon.com/corretto/), the one used for releases) and ffmpeg on the PATH:

```bash
./mvnw javafx:run
```

## Project status

The code is going through a gradual refactor, module by module, to improve its structure and readability. The plan and progress are in [#28](https://github.com/DuhonHa/DynaMusic/issues/28).

## YouTube notice

Downloading audio from YouTube is for personal use. Respecting copyright and YouTube's terms of service is the user's responsibility.

## Support the project

DynaMusic is free and open source. If it helps your games, you can buy me a coffee:

[![Buy me a coffee on cafecito.app](https://cdn.cafecito.app/imgs/buttons/button_5.svg)](https://cafecito.app/duhonha)

## License

[Apache 2.0](LICENSE)

The installer bundles an FFmpeg build from [BtbN/FFmpeg-Builds](https://github.com/BtbN/FFmpeg-Builds), licensed under the [GPL](https://www.gnu.org/licenses/gpl-3.0.html). Its license ships next to `ffmpeg.exe`, and the exact build used is the `FFMPEG_URL` in [release.yml](.github/workflows/release.yml). Its file name includes the [FFmpeg](https://github.com/FFmpeg/FFmpeg) source commit (for example, `n8.1.3-9-g29e619e767` is commit `29e619e767`), and the build scripts are in BtbN/FFmpeg-Builds.
