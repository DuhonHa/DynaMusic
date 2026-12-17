# Writing a DynaMusic plugin

A plugin is a `.jar` file that people install from **Plugins > Manage plugins…**, by dropping the file on the
window or by copying it and pressing Ctrl+V. DynaMusic ships with no plugins installed. The plugins made in
this repository are in [`plugins/ready-to-install`](../plugins/ready-to-install).

A plugin can draw on the scene the audience sees, add its own layer behind the scene, react to the music,
control playback and the volume, change the Session mood, add items to the Plugins menu, open its own windows,
and keep settings between sessions. The examples in `plugins/` cover the main cases:

| Project | Shows how to |
|---|---|
| `plugins/boss-health-bar` | Draw over the scene, put backstage controls in the Plugins tab, save settings, change the mood. |
| `plugins/phone-remote` | Serve a phone web app (PWA) with a QR code to connect, control playback, volume and moods from another device, add menu items. |
| `plugins/beat-pulse` | Add a scene layer that reacts to the music in every frame. |

## Quick start

1. Copy `plugins/beat-pulse` to a new folder, for example `plugins/dice-roller`.
2. In its `pom.xml`, change `artifactId` and `name`.
3. Rename the Java package and the module, and edit `dynamusic-plugin.json` (see below).
4. Build it (see [Building](#building)) and install the jar from `target/` in DynaMusic.

## What a plugin must contain

1. **A manifest** named `dynamusic-plugin.json` at the root of the jar (in Maven, `src/main/resources`):

   ```json
   {
     "id": "dice-roller",
     "name": "Dice roller",
     "version": "1.0.0",
     "author": "Your name",
     "api": 2,
     "description": "What the plugin does, in one or two sentences."
   }
   ```

   - `id`: lowercase letters, digits and dashes, 2 to 41 characters. It must match `DynaPlugin.id()`.
   - `name` and `api` are required. `api` is the plugin API version the plugin was written for. DynaMusic
     refuses plugins that need a newer API than it has (`PluginApi.VERSION`), and keeps loading plugins written
     for an older one.
   - `version`, `author` and `description` are shown before installing and in the plugins list.

2. **A Java module** with a `module-info.java` that requires DynaMusic and provides a `DynaPlugin`:

   ```java
   module com.example.diceroller {
       requires com.duhonha.dynamusic;

       provides com.duhonha.dynamusic.plugin.api.DynaPlugin with com.example.diceroller.DiceRollerPlugin;
   }
   ```

   Use your own package names; they can't be the same as DynaMusic's packages. Requiring DynaMusic also gives
   you JavaFX controls and Gson.

## Lifecycle

`DynaPlugin` has `id()`, `name()`, `description()`, `start(PluginContext)` and `stop()`, and needs a public
no-argument constructor.

- `start` runs when the user turns the plugin on, and when DynaMusic starts with the plugin already on.
- `stop` runs when the user turns it off, uninstalls it or closes DynaMusic. Stop threads, servers and timers
  you started. DynaMusic removes your listeners, menu items and panes for you.
- Everything DynaMusic calls runs on the JavaFX thread. From your own threads, use `Platform.runLater` before
  touching the API or JavaFX nodes.
- A plugin that throws from `start`, a listener or a menu item is turned off; DynaMusic keeps running.

## The API

Everything a plugin may use lives in `com.duhonha.dynamusic.plugin.api`. `PluginContext` is the entry point.

### Scene and controls

| Method | What it gives you |
|---|---|
| `overlay()` | A pane over the scene in the ambiance window, the one the audience sees. It doesn't block clicks. |
| `ambiance().background()` | A pane behind the aura and over the background image or video: your own scene layer. |
| `controls()` | A pane in the Plugins tab of the main window, for controls only the user sees. |
| `addMenuItem(label, action)` | An item in the Plugins menu, removed when the plugin stops. |
| `mainWindow()` | The main window, to use as the owner of your own dialogs or windows. |

### Ambiance window

| Method | What it does |
|---|---|
| `ambiance().isVisible()`, `show()`, `hide()` | Read and change whether the ambiance window is shown. |
| `ambiance().screenCount()`, `moveToScreen(index)` | Move the ambiance window to another monitor or projector. |
| `ambiance().snapshot()` | An image of the scene as it is now, for example to send it to another device. |

### Music

| Method | What it does |
|---|---|
| `ambiance().audioLevels()` | The current `AudioLevels`: `bass`, `mid`, `high` and `energy` from 0 to 1, `beatCount`, `beatStrength`. |
| `ambiance().onAudioFrame(listener)` | Calls you once per frame with the levels, for animations that follow the music. |
| `playback().nowPlaying()` | A `NowPlayingInfo`: `title`, `detail`, `source` and `playing`. |
| `playback().onNowPlayingChanged(listener)` | Calls you when the track or its play state changes. |
| `playback().togglePlay()`, `next()`, `previous()` | The same as the buttons of the now playing bar. |
| `playback().seek(fraction)` | Jump to a point of the current track, from 0 to 1. |
| `playback().volume()`, `setVolume(level)` | Master volume from 0 to 1. Changes are saved like the volume slider. |

### Moods and settings

| Method | What it does |
|---|---|
| `currentMood()`, `onMoodChanged(listener)` | The Session mood: `PAUSED`, `NORMAL`, `RAGED` or `ADVANTAGE`. |
| `requestMood(mood)`, `requestMood(mood, startPlaying)` | Ask for a mood change. Returns `false` when it isn't possible, for example outside Session. |
| `settings()`, `saveSettings()` | A JSON object kept between sessions. Change it, then call `saveSettings()`. |

### Java modules a plugin can use

Besides DynaMusic, JavaFX and Gson, the installed DynaMusic includes these JDK modules, so a plugin may
`requires` them: `java.net.http` (HTTP client), `jdk.httpserver` (small web server), `java.desktop`. A plugin
can't bring its own libraries yet: everything has to be inside the plugin's own jar and module.

## API versions

| `api` | Added |
|---|---|
| 1 | `overlay`, `controls`, moods, settings. |
| 2 | `playback()`, `ambiance()` (scene layer, window, monitors, snapshot, audio levels), `addMenuItem`, `mainWindow`. |

## Building

A plugin compiles against the DynaMusic jar. From the repository root:

```
./mvnw install -DskipTests
./mvnw -f plugins/pom.xml package
```

The second command builds every plugin in `plugins/`; each jar is written to that plugin's `target/` folder.
To build a single one, use its own pom, for example `./mvnw -f plugins/phone-remote/pom.xml package`. To refresh
the ready-to-install folder, copy the new jars into `plugins/ready-to-install`.

Each release also attaches the plugins built from this repository, with a `.sha256` file for each one.

## Trust

A plugin runs with the same access to the computer as DynaMusic. Before installing, DynaMusic shows the name,
version and author from the manifest and asks the user to confirm. Install plugins only from people you trust.
