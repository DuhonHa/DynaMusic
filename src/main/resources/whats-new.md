## 3.0.2
- The main window can be dragged by its header again.
- In Session a ready update shows as a dot on the Help menu; pick it there to see the update bar without leaving the session.

## 3.0.1
- Searching the library and dragging songs onto the mood cards no longer freezes the app on big libraries: titles load only for the folders you open.
- Imported scenes and playlists find their songs by title too: the track number, the extension and small differences in the name no longer leave a song out, and playlists also try the title saved next to each track.

## 3.0.0
- Session mood cards always show their color, say Playing or Paused, and show how far the track has gone.
- Keys 1 to 4 switch mood from any tab in Session, also from the number pad, and never while you type in a field. Clicking the active mood while it is paused resumes it.
- New Players see block above the moods: a live thumbnail of the ambiance window, the screen it is on, an On screen switch and a menu for the screen and fullscreen.
- The ambiance window goes fullscreen with F11 and leaves it with Esc, hides the pointer when the mouse stops over it, and answers to 1 to 4 and Space.
- In Session the now playing bar shows the scene and the mood with its color, and Play resumes the mood instead of a paused playlist.
- New Help menu with Keyboard shortcuts, What's new and Support the project, which left the toolbar.
- The update bar waits until you are back in Listen, so it never moves the layout during a game.
- New scene editor in one window: the moods on the left with their look and track, and Track, Look and Background on the right. Drop or paste a track, pick a preset, fold colors and levels under Customize, and choose Same as scene or Own background. Every change shows Saved with an Undo. Duplicate, Export and a red Delete sit at the top.
- The scene bar is simpler: Edit and + New, with Duplicate scene and Import scenes in the New menu.
- Drop an image or a video on a mood card to make it that mood's background.
- In Session the moods stay on screen while you use Aura, Plugins or Playlists in the tabs below. The aura says if it follows the mood or overrides it, with Back to mood.
- The library folds from its own header and starts folded in Session. A chip shows the music folder; click it to change it.
- The folder tree shows track numbers and titles from the tags. Ctrl+F jumps to the search and Esc clears it.
- Paste a YouTube link anywhere to play it now, add it to a playlist or use it for the active mood. Enter in the link field plays it.
- Playlists show each track's length and the total, for every audio format, Delete asks first, and Add selected says what it adds.
- The now playing bar has tooltips, the volume shows its percentage, and clicking the title jumps to the playing track.
- Drop a plugin .jar on the Plugins tab to install it.
- The Listen and Session switch sits in the middle of the header and takes the color of the mood.
- Background editor: drop or paste a file, and drag the start and end marks. Clear cache shows how much it frees. The ambiance window shows which mood gets the background while you drag an image over it.

## 2.4.1
- Scenes can be imported and exported as .dynascene.json files: drop them on the window, or use Import in the scene bar or the File menu. The format is simple enough to ask an AI to write scenes for you, with your own songs. The guide is in docs/import-export.md.
- Playlists: Export now opens the usual Save dialog with the playlist name filled in, and the new Import button opens the files to bring in. Both are also in the File menu and remember the last folder. Dropping a playlist on the window or dragging Export to a folder still work.
- The playlist bar is tidier: create and import sit together, rename, export and delete sit together and turn off when no saved playlist is open, and the track counter moved under the list. Deleting a playlist and importing now use the app's dark dialogs.
- Scroll bars across the app follow the dark style, and the Plugins tab scrolls when it has more plugins than fit. Dialogs follow the dark style too, with buttons that say what they do.

## 2.4.0
- Drop .m3u or .m3u8 playlists on the window to import them. DynaMusic finds the songs even if they were moved to another folder or another PC, and shows how many it found before saving.
- The new Export button in the playlists panel saves a playlist as .m3u8: drag it to a folder, or click it and paste.
- Plugins: install them from the new Plugins menu by dropping or pasting a plugin .jar, and uninstall them from the same window. Their controls show in the new Plugins tab, in Listen and Session. The boss health bar is the first plugin: the audience sees only the name and a bar that drains with an animation, while you set damage and HP from the tab. At 30% it can switch to Raged, with or without starting the music.
- Two more plugins, ready to install from the release: Phone remote (a phone app: scan the code on screen to control play, pause, skip, volume and moods from the phone, and add it to the home screen) and Beat pulse (rings on the scene that pulse with the music).
- Plugin API 2: plugins can control playback and volume, react to the music, add their own layer to the scene, move the ambiance window to another screen and add items to the Plugins menu. The guide is in docs/plugins.md.
- New menu bar at the top: File, Plugins and Settings. Audio settings moved from the gear button to Settings > Audio.
- The window now behaves like any Windows app: drag it to the sides or corners to snap it, use Win + arrows, hover the maximize button for snap layouts, double-click the header to maximize, and resize it from any border.
- The window fits on half a screen: panels get narrower, and on small screens the library sits above the playlists in one column and the now playing bar gets compact.
- New mini player: the button next to the volume opens a small window that stays on top, with the cover, title, controls, progress and volume. Resize it from a big cover down to a compact bar, and go back to the main window with its corner button.
- Settings > Minimize to tray: when it is on, minimizing hides DynaMusic next to the clock and the music keeps playing. Click the icon to bring the window back as it was, or right-click it for play, pause, previous, next and exit.
- Changing songs no longer flashes the placeholder image before the new cover shows.

## 2.3.1
- After reopening the app, play starts the last song you listened to, inside its playlist if it came from one.
- Albums without cover art show the DynaMusic image instead of an empty box.
- The resize arrow no longer gets stuck over the library, and clicking an album no longer resizes the window.

## 2.3.0
- The app version now shows in the corner of the now playing bar.
- The installer has a new dark violet look that matches the app.

## 2.2.3
- yt-dlp updates are checked against yt-dlp's own signature before they are installed.
- Audio files can no longer make ffmpeg connect to the internet.

## 2.2.2
- Automatic updates work again. Older versions stopped finding new releases after the project moved to a new GitHub address.

## 2.2.1
- Fixed a click when skipping, pausing or moving to the next track.
- Pausing now stops the music right away, without the loud pop at the end.
- M4A songs that showed "No audio output can play" play again.

## 2.2.0
- Drop or paste a folder to play it as a queue without saving a playlist. Use "Save as playlist" if you want to keep it.
- Queues made of several folders show each album's name above its first track.
- Dropping files on the playlist list offers two choices: play them now, or add them to a playlist.
- Ctrl+V pastes copied files and folders into the player.
- Double-clicking a song whose name has Chinese, Japanese or other non-Latin characters now opens and plays it.
- New audio engine for every song: the old one and the "Streaming engine" option are gone.
- Exclusive output (bit-perfect) is still available in Audio settings.
