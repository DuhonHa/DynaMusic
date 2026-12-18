# Importing and exporting playlists and scenes

DynaMusic can bring in playlists and Session scenes from files, and save them back out. Use it to move them to another PC, back them up, share them with a friend, or have an AI write them for you.

Nothing is saved silently: every import first shows what it found and what is missing, and only saves when you press **Import**.

## Playlists

Playlists use the standard `.m3u8` format (`.m3u` also works), so they also open in most other players.

### Import

Any of these works:

- Drop one or more `.m3u8` or `.m3u` files on the DynaMusic window.
- **Import** in the playlists panel, next to **+ New**.
- **File > Import playlists…**

The dialog lists each playlist with how many songs were found. If a playlist with the same name exists, the new one gets a free name like `Road trip (2)`.

### Export

- **Export** in the playlists panel saves the open playlist. A save dialog opens with the playlist name filled in, in the last folder you used.
- **File > Export playlist…** does the same.
- You can also drag the **Export** button to a folder in File Explorer.

### Songs that moved

A playlist stores where each song was. If a song is not there anymore (another PC, another drive, a renamed folder), DynaMusic looks for a file with the same name in your music library and next to the playlist file. When there are several, it picks the one whose folders match best. Songs it can't find are listed in the dialog and kept in the playlist, so they play again once the file is back.

### Writing one by hand

One song per line, with an optional title line before it:

```text
#EXTM3U
#EXTINF:-1,Overworld Day
E:\Musica\Terraria\01. Overworld Day.flac
#EXTINF:-1,Boss 1
Terraria\06. Boss 1.flac
```

Paths can be absolute, relative to the playlist file, or just the file name.

## Scenes

Scenes use a small JSON format, `.dynascene.json`. One file can hold one scene or many.

### Import

- Drop the file on the DynaMusic window.
- **Import** in the scene bar, next to the scene list (Session mode).
- **File > Import scenes…**

The dialog lists each scene with the tracks and backgrounds it found, what is missing, and notes about anything it ignored, such as a mood name it doesn't know. When you import, the first scene becomes the active one.

### Export

**File > Export scene…** saves the active scene, with its tracks, backgrounds and auras.

### The format and asking an AI

The full format, with an example and a prompt ready to paste into an AI, is in [scene-format.md](scene-format.md). The short version:

```json
{
  "format": "dynamusic-scene",
  "version": 1,
  "scenes": [
    {
      "name": "Terraria night",
      "moods": {
        "paused":    { "track": "04. Title Screen.flac", "preset": "shadow" },
        "normal":    { "track": "03. Overworld Night.flac", "preset": "holy" },
        "raged":     { "track": "06. Boss 1.flac", "preset": "fire", "intensity": 0.9 },
        "advantage": { "track": "01. Overworld Day.flac", "preset": "electric" },
        "onDemand":  { "preset": "neutral" }
      }
    }
  ]
}
```

Tips for good results with an AI:

1. Give it the list of your songs, so it uses file names that exist. In File Explorer, select the files in your music folder, hold **Shift**, right-click and choose **Copy as path**, then paste the list into the chat.
2. Describe each scene: where it happens, how calm or tense each mood should feel.
3. Ask for JSON only, save the answer as `something.dynascene.json` and drop it on DynaMusic.

File names alone are enough: DynaMusic finds the songs and backgrounds in your library the same way it does for playlists.
