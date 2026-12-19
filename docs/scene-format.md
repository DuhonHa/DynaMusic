# Scene file format

DynaMusic can import and export Session scenes as `.dynascene.json` files. The format is plain JSON and small on purpose, so you can write it by hand or ask an AI to write it for you.

- Import: drop the file on the DynaMusic window, use File > Import scenes…, or the Import button next to the scene list. DynaMusic shows what it found and what is missing before it saves anything.
- Export: File > Export scene… saves the active scene.

## Example

```json
{
  "format": "dynamusic-scene",
  "version": 1,
  "scenes": [
    {
      "name": "Boss fight",
      "background": { "file": "backgrounds/castle.mp4", "fit": "fill" },
      "moods": {
        "paused":    { "track": "Bully/01 Calm.flac", "preset": "shadow" },
        "normal":    { "track": "Ignition.flac", "preset": "holy" },
        "raged":     {
          "track": "Boss.flac",
          "preset": "fire",
          "intensity": 0.8,
          "colors": { "primary": "#ff4a1c", "secondary": "#2a0800" }
        },
        "advantage": {
          "track": "Victory.flac",
          "preset": "electric",
          "background": { "file": "sky.jpg", "fit": "fit" }
        },
        "onDemand":  { "preset": "neutral" }
      }
    }
  ]
}
```

## Reference

Only `name` is needed. Everything else is optional: what you leave out takes the default of the mood's preset.

### File

| Key | Type | Notes |
|---|---|---|
| `format` | `"dynamusic-scene"` | Recommended. A different value is rejected. |
| `version` | `1` | Recommended. Newer versions are rejected by older apps. |
| `scenes` | array of scenes | One file can hold many scenes. |

A file that is a single scene object, or a bare array of scenes, is also accepted.

### Scene

| Key | Type | Notes |
|---|---|---|
| `name` | text | If a scene with that name exists, the import gets a free name like `Boss fight (2)`. |
| `background` | background | Used by every mood that has no background of its own. |
| `moods` | object | Keys: `paused`, `normal`, `raged`, `advantage`, `onDemand`. Any you leave out keep their defaults. |

### Mood

| Key | Type | Notes |
|---|---|---|
| `track` | path | The song for this mood. Ignored on `onDemand`, which is an aura only. |
| `preset` | `fire`, `shadow`, `electric`, `holy`, `neutral` | The look of the aura. Defaults: paused `shadow`, normal `holy`, raged `fire`, advantage `electric`, onDemand `neutral`. |
| `colors` | `{ "primary": "#RRGGBB", "secondary": "#RRGGBB" }` | Overrides the preset colors. Invalid colors are ignored. |
| `intensity` | number from 0 to 1 | How strong the aura is. |
| `reactivity` | number from 0 to 1 | How much the aura follows the music. |
| `layers` | `{ "vignette", "edgeGlow", "embers", "backgroundPulse": true or false }` | Turns aura layers on or off. |
| `background` | background | Replaces the scene background for this mood. |

### Background

| Key | Type | Notes |
|---|---|---|
| `file` | path | An image or a video. |
| `fit` | `fill`, `fit`, `stretch`, `center` | Default `fill`. |
| `startMs`, `endMs` | whole milliseconds | Plays only that part of a video. |
| `speed` | number | Video speed, 1 is normal. |
| `boomerang` | true or false | Plays the video forward and backward. |

### Paths

A path can be absolute (`E:\Musica\Boss.flac`), relative to the scene file (`backgrounds/castle.mp4`), or just a file name (`Boss.flac`). If the file is not where the path says, DynaMusic looks for a file with the same name in your music library and next to the scene file, so names alone usually work. The name can even be just the song title: the track number, the extension and bracketed parts like `(Platinum Mix)` are optional, and `Artist - Title` also works. If several songs fit equally well none is picked and the import lists the file as missing.

## Asking an AI to write scenes

Paste this prompt and fill in the parts in brackets. Give it the list of songs you have (for example, the output of `dir /s /b *.flac` in your music folder) so it uses real file names.

```text
Write a DynaMusic scene file in JSON. Use exactly this shape:
{"format":"dynamusic-scene","version":1,"scenes":[{"name":"...","background":{"file":"...","fit":"fill"},"moods":{"paused":{...},"normal":{...},"raged":{...},"advantage":{...},"onDemand":{...}}}]}
Each mood may have: "track" (a file name from my list), "preset" (fire, shadow, electric, holy or neutral), "colors" {"primary":"#RRGGBB","secondary":"#RRGGBB"}, "intensity" and "reactivity" (0 to 1), "layers" {"vignette","edgeGlow","embers","backgroundPulse": true/false}, and "background" {"file":"...","fit":"fill|fit|stretch|center"}.
Moods: paused is calm or between scenes, normal is the default play music, raged is combat or tension, advantage is when the players are winning, onDemand is an aura with no song.
Only use file names from my list. Answer with the JSON only.

Scenes I want: [describe each scene]
My songs: [paste the list]
```

Save the answer as `something.dynascene.json` and drop it on DynaMusic.
