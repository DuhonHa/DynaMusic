# Revisión de usabilidad de DynaMusic

Revisión hecha sobre `develop` (2.4.0), las vistas de `src/main/resources/views`, los controladores y las capturas del uso real. El panel de playlists se toma como ya rediseñado: solo se proponen retoques.

## Para qué es el programa

DynaMusic son dos programas en uno, y cada pantalla se juzga contra el que le toca:

- **Listen**: el reproductor de todos los días, con FLAC high-res. Importa la comodidad y la velocidad: encontrar algo rápido, ver qué suena y con qué calidad, y que no estorbe.
- **Session**: música en vivo para rol de mesa. El máster cambia de mood en medio de la partida, bajo presión, mientras los jugadores miran la ventana de ambientación. Importa leer el estado de un vistazo, hacer pocos clics y no equivocarse en escena.

La regla que sale de eso: **en Session, todo lo que se puede tocar en vivo tiene que estar a la vista, con su estado claro, y nada que pueda salir mal tiene que estar cerca de lo que se toca en vivo.**

## Inventario

| Pantalla | Archivos |
|---|---|
| Ventana principal: header, menú, selector Listen/Session | `player_view.fxml`, `menu_bar.fxml`, `mode_switch.fxml`, `PlayerController`, `MainMenuController`, `ModeSwitchController`, `ModeShell` |
| Barra superior: escena, Library, Support, ambientación | `scene_bar.fxml`, `ambiance_toolbar.fxml`, `SceneBarController`, `AmbianceToolbarController` |
| Biblioteca: Folders, Albums, Artists, búsqueda, primera vez | `library_panel.fxml`, `browse_panel.fxml`, `LibraryPanelController`, `BrowsePanelController`, `AlbumGridView`, `ArtistListView` |
| Playlists | `playlist_panel.fxml`, `PlaylistPanelController` |
| Plugins (pestaña y ventana) | `PluginsPanel`, `PluginsWindow` |
| Barra de reproducción, mini player, bandeja | `now_playing_bar.fxml`, `NowPlayingBarController`, `MiniPlayer`, `TrayControls` |
| Moods y aura en vivo | `mood_panel.fxml`, `live_aura.fxml`, `MoodPanelController`, `LiveAuraController`, `MoodBackgroundMenu` |
| Fila de YouTube | `youtube_bar.fxml`, `YouTubeBarController`, `YoutubePicker` |
| Ventana de ambientación | `AmbianceStage`, `AuraRenderer`, `AmbianceCoordinator` |
| Editor de escena y de fondo | `scene_editor.fxml`, `background_editor.fxml`, `SceneEditorController`, `MoodTabContent`, `BackgroundEditorController` |
| Diálogos | `AudioSettingsDialog`, `WhatsNewDialog`, `update_bar.fxml`, `NamePrompt`, `ImportSummary`, `DropChoiceOverlay` |

## Hallazgos por pantalla

Cada hallazgo tiene un código para poder aprobarlo o descartarlo suelto. La prioridad va de **P1** (rompe el uso en vivo o confunde siempre) a **P3** (pulido).

### Ventana principal

**V1. El selector Listen/Session parece un detalle. P2**
- Problema: es la decisión más grande de la app y está chiquito, arriba a la derecha, pegado a minimizar y cerrar.
- Por qué importa: en las dos modalidades es lo que define qué ves. Un cambio por error en vivo saca al máster de sus moods.
- Cambio: llevarlo al centro del header, un poco más grande, con el color de cada modo (violeta para Listen, el color del mood actual para Session). Nombre y menú quedan a la izquierda, botones de ventana a la derecha.

**V2. "Support the project" ocupa lugar de primera fila. P1 en Session, P3 en Listen**
- Problema: el link al café está en la barra de herramientas, en Session justo al lado de "Hide ambiance".
- Por qué importa: un clic errado en vivo abre el navegador encima de todo, delante de los jugadores si la ventana está en la pantalla compartida.
- Cambio: moverlo a un menú nuevo **Help** (Keyboard shortcuts, What's new, Support the project, About). Sacarlo de la barra.

**V3. Falta un menú de ayuda. P2**
- Problema: los atajos (1–4 para moods, etc.) no se ven en ningún lado salvo el número en la tarjeta; What's new solo aparece al actualizar.
- Cambio: menú **Help** con **Keyboard shortcuts** (una hoja simple con todos los atajos de las dos modalidades y de la ventana de ambientación) y **What's new**.

**V4. La barra de actualización empuja el layout. P1 en Session**
- Problema: la barra "Install now / On close / Not now / Skip this version" aparece arriba y baja todo el contenido.
- Por qué importa: si aparece en medio de la partida, las tarjetas de mood se mueven justo cuando el máster va a tocar una. Y "Install now" reinicia la app con la música sonando.
- Cambio: en Session no mostrar la barra; dejar un punto en el menú Help ("Update ready") y mostrarla al volver a Listen o al cerrar. Cuatro botones son muchos: **Install now**, **On close** y un menú "Later ▾" con Not now / Skip this version.

**V5. Una sola barra de reproducción para dos programas. P1**
- Problema: la barra de abajo maneja la fuente que esté activa (playlist, mood, preview o YouTube). En Session muestra la canción de Listen ("Volny · Playlist · 2") y el Play retoma esa playlist.
- Por qué importa: el máster aprieta Play esperando la música de la escena y suena su playlist personal. Shuffle, Previous, Next y Repeat no significan nada para un mood.
- Cambio: en Session la barra muestra **escena · mood** con el color del mood, Play/Pause con fundido, y oculta shuffle, previous, next y repeat. Si lo que suena es una playlist o un link de YouTube, la barra lo dice con una etiqueta clara ("Playlist", "YouTube") para que no se confunda con un mood.

**V6. Líneas técnicas en la barra. P3**
- Problema: "FLAC · 16-bit · 44.1 kHz" y "16/44.1 shared (WASAPI)" se muestran siempre.
- Por qué importa: en Listen es información valiosa (es un reproductor high-res); en Session es ruido.
- Cambio: mantenerlas en Listen, con tooltip que explique "shared" y "exclusive"; ocultarlas en Session.

### Listen: biblioteca

**L1. "Open Folder" ocupa una fila entera para siempre. P2**
- Problema: botón ancho arriba de la biblioteca, para algo que se hace una vez. Ya está en File.
- Cambio: reemplazarlo por un chip con la ruta (`E:\Musica ▾`) al lado de Folders/Albums/Artists; clic para cambiar de carpeta. Se gana una fila de lista.

**L2. Una fila de herramientas solo para "Library". P2**
- Problema: en Listen la barra superior tiene un único botón violeta, "Library", y el link de Support.
- Cambio: sacar esa barra en Listen. Plegar la biblioteca con un botón chico en su propio encabezado o con doble clic en el divisor. En Session el toggle pasa a ese mismo lugar (ver S2).

**L3. La carpeta muestra nombres de archivo crudos. P2**
- Problema: "03_No_Other_Heart.flac", y nombres largos con barra horizontal.
- Por qué importa: en un reproductor diario se lee rápido por título, no por nombre de archivo.
- Cambio: en Folders mostrar número y título de los tags ("3 · No Other Heart") con la duración a la derecha; el nombre del archivo en el tooltip. Cortar con elipsis en vez de barra horizontal.

**L4. Búsqueda. P3**
- Cambio: Ctrl+F lleva el foco a la búsqueda; Esc la limpia. Usar "…" en el texto guía.

**L5. Primera vez sin biblioteca. P2**
- Lo que hay está bien: "Nothing to play yet" con Open folder y "Drop audio files here".
- Problema: "Paste a YouTube link" lleva el foco a la fila de YouTube, que solo existe en Session (`LibraryPanelController.focusYoutubeUrl`). En Listen el botón no hace nada visible. No lo probé en la app; sale de leer el código.
- Cambio: en Listen, que ese botón lea el portapapeles y use el mismo overlay de pegar (S9), o que no aparezca. Además, que el estado vacío diga en una línea qué es cada modo ("Listen: your library. Session: music for your table") con un botón a Session, para que quien llega por el rol no se pierda.

### Listen: playlists (retoques)

**PY1. Delete pegado a Export. P2**
- Problema: Rename, Export y Delete son tres botones iguales en fila.
- Cambio: Delete aparte, en rojo, con confirmación que nombre la playlist y la cantidad de temas.

**PY2. Las filas no muestran duración. P3**
- Cambio: duración a la derecha de cada fila, y el total en el contador ("Track 62 of 187 · 11 h 20 min").

**PY3. "Add selected" depende de una selección en otro panel. P3**
- Problema: no queda claro qué se va a agregar.
- Cambio: que el botón diga qué agrega ("Add 1 folder", "Add 3 tracks") y se deshabilite sin selección. Arrastrar sigue siendo la vía principal.

### Listen: pestaña Plugins

**PG1. Pestaña vacía que ocupa toda la columna. P2**
- Problema: "No plugins installed. Use Plugins > Manage plugins to install one." en una pestaña gigante.
- Cambio: sin plugins, ocultar la pestaña; en su lugar, la ventana de plugins acepta soltar o pegar el `.jar`. Con plugins, mostrar en Listen solo los que tengan algo para Listen (el boss bar es de Session).

### Listen: barra, mini player y bandeja

**N1. Botones sin nombre. P3**
- Problema: el botón del mini player y el volumen no tienen tooltip ni porcentaje.
- Cambio: tooltips ("Mini player", "Volume 72%"); clic en el título lleva a la fila que suena en la playlist o en la biblioteca.

### Session: barra de escena

**S1. "Save as…" repetido y un "+" ambiguo. P1**
- Problema: "Save as..." y el menú "+" con "New scene" y "Save as new scene..." hacen lo mismo dos veces. "Save as" sugiere que hay cambios sin guardar en la escena actual, cuando no es así.
- Cambio: `Scene [Default ▾]  [Edit]  [+ New ▾]`. "New" crea una escena vacía; su menú tiene Duplicate e Import (el Import lo agrega el trabajo de importar/exportar escenas). "Save as" desaparece de la barra; en el editor queda **Duplicate**.

**S2. "Library" parece un botón principal. P2**
- Problema: es un toggle pero es el único botón violeta lleno de la barra, como si fuera la acción principal.
- Cambio: icono de panel en el encabezado de la biblioteca, igual que en Listen (L2). En Session arranca plegada: la biblioteca es para preparar, no para tocar en vivo.

**S3. La ventana de los jugadores no se ve desde la ventana del máster. P1**
- Problema: "Hide ambiance" / "Show ambiance" cambia de verbo según el estado, está en la otra punta de la pantalla y el máster no sabe qué están viendo los jugadores sin mirar la otra pantalla.
- Por qué importa: es lo que ve la mesa. Un fondo equivocado o un aura que quedó en "Fire" se nota.
- Cambio: un bloque de estado fijo arriba de los moods: miniatura en vivo de la ventana de ambientación, nombre de la pantalla donde está y un interruptor **On screen / Hidden** que no cambia de texto. La flechita del split button queda para elegir pantalla y pantalla completa.

### Session: moods

**S4. Las tarjetas no tienen identidad de mood. P1**
- Problema: las cuatro son grises e iguales hasta que una suena; el mood "activo" se marca solo con un borde de 2 px.
- Por qué importa: el máster tiene que encontrar RAGED sin leer. El color es lo más rápido.
- Cambio: cada tarjeta siempre teñida con su color (gris, verde, rojo, azul), suave cuando no suena y lleno cuando suena, con **▶ Playing** y una barra de progreso fina. Miniatura del fondo del mood detrás del texto, oscurecida.

**S5. Clic en el mood activo cuando está en pausa. P3**
- Lo que hay está bien: clic en el mood que suena no hace nada (`PlayerController.switchTrack`), así un doble clic nervioso no corta la música, y al cambiar de mood el tema nuevo sigue en el mismo segundo.
- Problema: si ese mood está en pausa, tocar su tarjeta tampoco lo reanuda; hay que ir al Play de abajo.
- Cambio: clic en la tarjeta del mood activo y pausado lo reanuda con fundido. La tarjeta dice "Paused" cuando corresponde.

**S6. Soltar fondos sobre las tarjetas. P2**
- Hoy se puede soltar un tema sobre una tarjeta (bien), pero el fondo se cambia con menú contextual.
- Cambio: soltar o pegar una imagen o un video sobre la tarjeta pone el fondo del mood. Si se suelta algo que puede ser las dos cosas, el overlay de elección (`DropChoiceOverlay`) pregunta "Track / Background". Se mantiene el menú contextual como respaldo.

**S7. Moods, Playlists y Plugins compiten por la misma pestaña. P1**
- Problema: para usar el boss bar o una playlist hay que salir de la pestaña Moods, y las tarjetas desaparecen.
- Por qué importa: en un combate el máster baja la vida del jefe y tiene que poder pasar a RAGED al toque, sin cambiar de pestaña.
- Cambio: en Session los moods quedan siempre visibles arriba; abajo, un área con pestañas **Aura · Plugins · Playlists** (ver maqueta).

### Session: aura en vivo

**S8. "LIVE AURA · ON DEMAND" no dice qué pisa. P2**
- Problema: cinco presets y dos sliders siempre a la vista; no se sabe si reemplazan el aura del mood, hasta cuándo, ni cómo volver.
- Cambio: llamarlo **Aura** con un estado claro: "Following mood" o "Override: Fire", y un botón **Back to mood**. Los sliders bajo "Customize", plegados.

### Session: YouTube

**S9. Play, Add y Browse no dicen dónde. P2**
- Problema: "Play" ¿reemplaza el mood?; "Add" ¿a qué playlist?
- Cambio: pegar un link en cualquier lugar de la ventana (Ctrl+V) abre el overlay de elección: **Play now**, **Add to playlist…**, **Set as track of [mood]**. La fila queda como un campo con un solo botón **Play** y la lupa para Browse.

### Ventana de ambientación

**A1. Atajos de la ventana de los jugadores. P1**
- Ver K2 en "Atajos": hoy no responde a 1–4 ni a Space.

**A2. Sin confirmación visual para el máster. P1**
- Cubierto por S3: la miniatura en vivo resuelve que el máster no tenga que mirar la otra pantalla. Hoy no hay ninguna vista previa en la ventana principal (la captura de la ventana solo la usan los plugins).

**A3. El puntero queda encima de la escena. P2**
- Problema: la ventana de los jugadores no esconde el cursor. Si el mouse queda ahí, los jugadores ven la flecha sobre el fondo.
- Cambio: esconder el cursor después de 2 segundos quieto sobre esa ventana.

**A4. Con una sola pantalla no hay pantalla completa. P2**
- Problema: en una segunda pantalla la ventana ocupa todo sin bordes (bien). Con una sola pantalla queda como una ventana con bordes al 60%, y no hay pantalla completa ni Esc para salir.
- Por qué importa: quien juega con un solo monitor o un proyector duplicado no puede mostrar la escena limpia.
- Cambio: opción **Fullscreen** en el menú del botón de ambientación, F11 en esa ventana para entrar y salir, y Esc para salir.

### Editor de escena

Lo que hay (captura 8): pestañas Paused / Normal / Raged / Advantage / On demand / Background. Cada pestaña repite Track, Preset, Colors, Layers, Levels y Background con "Choose… / Edit / Remove" y un "Fit" deshabilitado. "Delete scene" está al lado del nombre con el mismo estilo que el resto.

**E1. Las pestañas esconden el resumen. P1**
- Problema: para saber qué tema y qué preset tiene cada mood hay que abrir las seis pestañas.
- Cambio (ya acordado): lista de moods a la izquierda, cada uno con su resumen (preset y tema), y "Scene background" al final; detalle a la derecha.

**E2. Demasiado a la vista. P2**
- Problema: colores, capas y niveles siempre abiertos, cuando casi siempre alcanza con elegir el preset.
- Cambio (ya acordado): detalle en tres partes: **Track** (soltar o pegar, Clear), **Look** (chips de preset; colores, capas y niveles bajo "Customize"), **Background** ("Same as scene" o "Own background").

**E3. Delete al lado del nombre. P1**
- Problema: borrar una escena entera queda a un clic del campo que más se toca.
- Cambio (ya acordado): arriba Duplicate, Export y Delete; Delete en rojo y separado, con confirmación que nombre la escena.
- La confirmación de hoy (`SceneEditorController`, cerca de la línea 195) es un `Alert` común: header blanco, ícono "?" de Windows y botones en español ("Aceptar"). Pasa a `ThemedDialog.ask` con botones en inglés y con verbo ("Delete scene" / "Cancel"). Regla del dueño: ningún `Alert` común, ningún ícono de Windows.

**E4. "Fit" deshabilitado sin explicación. P3**
- Cambio: con "Same as scene" no se muestra; con "Own background" aparece con vista previa.

**E5. "On demand" es una pestaña rara. P3**
- Problema: no se entiende que configura el aura que se pisa en vivo.
- Cambio: si se mantiene, va en la lista como "Live aura defaults", después de los moods.

### Editor de fondo

**B1. Muchas herramientas en una columna. P3**
- Lo que hay sirve para preparar: vista previa, marcar inicio y fin, velocidad, boomerang, Apply/Cancel.
- Cambio: soltar o pegar un archivo en la vista previa para cambiarlo; inicio y fin como marcas arrastrables en la banda; Fit con vista previa en vivo.

### Diálogos

**D1. Settings > Audio. P3**
- Lo que hay: tamaño máximo de caché, uso, "Clear cache" y "Exclusive output (bit-perfect)" con su aclaración. Es corto y claro.
- Cambio: "Clear cache" sin confirmación está bien si se dice cuánto se libera ("Clear cache (2.1 GB)"). Mostrar en la misma ventana el dispositivo de salida actual.

**D4. Acciones sin vuelta atrás. P2**
- Problema: "Clear" del tema de un mood y "Remove" del fondo se aplican al instante, sin confirmación y sin deshacer. El editor guarda cada cambio en el momento, sin decirlo.
- Por qué importa: preparar una escena lleva tiempo y un clic de más se pierde. Además el dueño pidió no guardar escenas en silencio.
- Cambio: un aviso chico al pie del editor después de cada cambio, "Saved · Undo", que deshace el último cambio durante unos segundos. Sin diálogos de confirmación para cosas chicas.

**D2. Ventana de plugins. P3** — soltar o pegar el `.jar` ya es la vía principal; mantener.

**D3. What's new. P3** — accesible desde Help (V3).

## Atajos y arrastrar

### Atajos que hay hoy

| Tecla | Qué hace | Dónde funciona | Se ve en la UI |
|---|---|---|---|
| 1, 2, 3, 4 | Paused, Normal, Raged, Advantage | Ventana principal, solo en Session **y solo con la pestaña Moods abierta** (`MoodShortcuts`) | El número en la tarjeta |
| Space | Play/Pause de lo último que sonó | Ventana principal fuera de campos de texto; mini player | No |
| Enter | Reproducir lo elegido | Biblioteca, álbum, artista, buscador de YouTube | No |
| Delete | Sacar el tema de la playlist | Lista de la playlist | No |
| Ctrl+C | Copiar la playlist para pegarla en una carpeta | Playlists | Tooltip de Export |
| Ctrl+V | Pegar archivos o playlists en la ventana; pegar un `.jar` en Plugins | Ventana principal, ventana de plugins | No |
| F3 | Depuración del aura | Ventana de ambientación, solo en modo debug | No |

**K1. Los atajos de mood se apagan fuera de la pestaña Moods. P1**
- Problema: con la pestaña Plugins abierta (el boss bar) o Playlists, apretar 3 no pasa a Raged.
- Por qué importa: es justo el momento del combate. El atajo falla sin aviso.
- Cambio: 1–4 funcionan siempre en Session, en cualquier pestaña, salvo con el foco en un campo de texto. Lo resuelve también S7.

**K2. La ventana de ambientación no tiene atajos. P1**
- Problema: si el máster hizo clic en la ventana de los jugadores (por ejemplo para moverla), el foco queda ahí y 1–4 y Space dejan de andar hasta que vuelve a la principal.
- Cambio: la ventana de ambientación responde a 1–4 y Space igual que la principal (ver también A4 para pantalla completa).

**K3. Teclado numérico. P3**
- Cambio: aceptar también 1–4 del teclado numérico.

**K4. Nadie sabe que existen. P2**
- Cambio: hoja **Help > Keyboard shortcuts** (V3) y tooltips con el atajo en los botones de reproducción ("Play/Pause · Space").

### Destinos de arrastrar y pegar

| Destino | Qué acepta |
|---|---|
| Ventana principal (Ctrl+V o soltar) | Audio (suena ya), carpetas y playlists `.m3u`/`.m3u8` (con resumen de importación) |
| Lista de la playlist | Archivos y carpetas, con el overlay "Play" (cola temporal) o "Add to …"; las filas se reordenan arrastrando |
| Tarjeta de mood | Un archivo de audio: queda como tema del mood |
| Botón Export | Arrastrar hacia una carpeta guarda el `.m3u8` |
| Ventana de plugins | Soltar o pegar un `.jar` |
| Ventana de ambientación | Soltar una imagen (no video): la pone de fondo |

**K5. Soltar un fondo en la ventana de los jugadores es invisible y arriesgado. P2**
- Problema: no hay indicación de que se puede, y no queda claro si cambia el fondo de la escena o del mood que suena.
- Cambio: llevar ese gesto a las tarjetas de mood y al editor (S6), donde se ve a qué se aplica; en la ventana de los jugadores, si se mantiene, mostrar "Background for RAGED" mientras se arrastra.

## Maquetas

### Session

```
┌──────────────────────────────────────────────────────────────────────────────┐
│ ◉ DynaMusic  File Plugins Settings Help      [ Listen | Session ]    ─  □  ✕ │
├──────────────────────────────────────────────────────────────────────────────┤
│ Scene [ Dragon's lair ▾ ]  [Edit]  [+ New ▾]                                 │
├───────────────┬──────────────────────────────────────────────────────────────┤
│ ◧ Library     │  ┌ Players see ───────────────┐  Screen 2 · fullscreen       │
│ (plegada)     │  │ [miniatura en vivo]        │  (●  On screen )   ▾         │
│               │  └────────────────────────────┘                              │
│               │  ┌──────────────────────┐  ┌──────────────────────┐          │
│               │  │ 1  PAUSED      gris  │  │ 2  NORMAL     verde  │          │
│               │  │ Tavern loop          │  │ Forest walk          │          │
│               │  │ ● Neutral            │  │ ● Holy               │          │
│               │  └──────────────────────┘  └──────────────────────┘          │
│               │  ┏━━━━━━━━━━━━━━━━━━━━━━┓  ┌──────────────────────┐          │
│               │  ┃ 3  RAGED  ▶ Playing  ┃  │ 4  ADVANTAGE   azul  │          │
│               │  ┃ Boss theme           ┃  │ Victory fanfare      │          │
│               │  ┃ ● Fire  ▬▬▬▬▬───     ┃  │ ● Electric           │          │
│               │  ┗━━━━━━━━━━━━━━━━━━━━━━┛  └──────────────────────┘          │
│               │  [ Aura | Plugins | Playlists ]                              │
│               │   Following mood · Fire        [Fire][Shadow][Elec][Holy]    │
│               │                                Customize ▸   Back to mood    │
├───────────────┴──────────────────────────────────────────────────────────────┤
│ ▌Dragon's lair · RAGED   Boss theme       ⏸            1:12 ───●────── 3:40 🔊│
└──────────────────────────────────────────────────────────────────────────────┘
```

### Editor de escena

```
┌ Edit scene ─────────────────────────────────────────────────────────────────┐
│ Name [ Dragon's lair                    ]   [Duplicate] [Export]   [Delete] │
├────────────────────────┬────────────────────────────────────────────────────┤
│ ▌PAUSED                │ TRACK                                              │
│   Neutral · Tavern loop│ ┌────────────────────────────────────────┐         │
│ ▌NORMAL                │ │ Boss theme.flac                        │ [Clear] │
│   Holy · Forest walk   │ │ Drop or paste a file to replace it     │         │
│ ▌RAGED            ◀    │ └────────────────────────────────────────┘         │
│   Fire · Boss theme    │ LOOK                                               │
│ ▌ADVANTAGE             │ (Fire) (Shadow) (Electric) (Holy) (Neutral)        │
│   Electric · Victory   │ Customize ▸   colors, layers, levels               │
│ ────────────────────── │ BACKGROUND                                         │
│   Live aura defaults   │ (•) Same as scene   ( ) Own background             │
│   Scene background     │                                                    │
└────────────────────────┴────────────────────────────────────────────────────┘
```

### Listen

```
┌──────────────────────────────────────────────────────────────────────────────┐
│ ◉ DynaMusic  File Plugins Settings Help      [ Listen | Session ]    ─  □  ✕ │
├───────────────────────────────┬──────────────────────────────────────────────┤
│ ◧ [Folders|Albums|Artists]    │ [ 2 ▾ ]  Track 62 of 187 · 11 h   [+ New]    │
│   E:\Musica ▾                 │          [Import] [Rename] [Export]  [Delete]│
│ [ Search…                  ]  │  Axel F (Instrumental Mix)            3:02   │
│ ▸ Mac DeMarco - Another One   │  ▸ Volny                              4:11   │
│    3 · No Other Heart   4:05  │  Toska                                3:37   │
│    4 · Just To Put Me…  3:21  │                                              │
├───────────────────────────────┴──────────────────────────────────────────────┤
│ [cover] Volny · Molchat doma   ⤨ ⏮ ⏸ ⏭ ↻   0:30 ──●────── 4:11  ▣  🔊 72%   │
│         FLAC · 16-bit · 44.1 kHz · shared (WASAPI)                     v2.4.1│
└──────────────────────────────────────────────────────────────────────────────┘
```

## Prioridades por fase

Cada fase es un PR a `develop`. Las fases 2 y 3 tocan archivos del trabajo de playlists e import/export de escenas, así que conviene que eso esté mergeado antes.

### Fase 1 — Seguro en escena (Session, P1)
- S4 tarjetas con color de mood, estado "Playing" y progreso.
- K1, K2 atajos de mood en cualquier pestaña y en la ventana de los jugadores.
- S5 clic en el mood pausado lo reanuda.
- V5 barra de reproducción propia de Session.
- V2 sacar "Support the project" de la barra (con V3 menú Help).
- V4 sin barra de actualización en Session.
- S3 estado y miniatura de la ventana de ambientación.
- A3 cursor oculto y A4 pantalla completa en la ventana de los jugadores.

### Fase 2 — Editor de escena (acordado)
- E1, E2, E3, E4, E5 y D4 "Saved · Undo".
- S1 barra de escena sin "Save as…" duplicado.
- S6 soltar tema o fondo sobre las tarjetas.

### Fase 3 — Layout de Session
- S7 moods siempre visibles con Aura / Plugins / Playlists abajo.
- S8 aura con estado y "Back to mood".
- S2 biblioteca plegable y plegada en Session.
- S9 pegar links de YouTube con overlay de elección.

### Fase 4 — Comodidad en Listen
- L1, L2 menos filas fijas arriba de la biblioteca.
- L3 títulos de tags y duración en Folders.
- PY1, PY2, PY3 retoques de playlists.
- PG1 pestaña de plugins solo cuando sirve.
- V1, V6, N1, L4, L5.

### Fase 5 — Pulido
- B1 editor de fondo, D1–D3, hoja de atajos completa.

## Fuera de alcance

- `player_view.fxml` tiene comentarios (`T-10`, `T-11`, "Column 1") que van contra la regla de no comentar; se pueden sacar en cualquiera de las fases que toque ese archivo.
