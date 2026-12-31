# Xpider Metal Trve Hero: plan de trabajo

Juego de ritmo para Android, al estilo de Guitar Hero y Rock Band, que se toca con las canciones del propio teléfono.
Parte de *Metal Hero*, el juego incluido en XpiderMetal.

## Lo decidido en la entrevista

| Tema | Decisión |
| --- | --- |
| Canciones y notas | Automáticas a partir del audio, con un editor para corregirlas a mano |
| Modos | Guitarra, batería y carrera |
| Orientación | Vertical y horizontal |
| Tecnología | Kotlin y Jetpack Compose, como Metal Hero. Sin motor de juegos |
| Escenario | 2.5D: capas planas con profundidad, sin modelos 3D |
| Estilo | Neón huichol: cuentas de vidrio sobre obsidiana, dibujadas por código (fase 11). Al principio fue abstracto, en negro, blanco y rojo |
| Carrera | Banda propia: nombre, logo, fans, dinero, instrumentos y escenarios |
| Distribución | App independiente, por releases de GitHub para Obtainium |
| Relación con XpiderMetal | El botón «Jugar en Metal Hero» del reproductor abre la canción en este juego |
| Diseño UI/UX | Skill `/huichol-design` desde la fase 11. Antes, `/nothing-design` |

Fuera de la primera versión: multijugador, importar canciones de Clone Hero, guitarras USB o Bluetooth, Google Play y el
Puzle de portadas.

## Qué se trae de Metal Hero

La base se copia del commit `0107a4f` de XpiderMetal (1.0.118) y se separa del reproductor.

| Pieza | Qué hace | Cambio |
| --- | --- | --- |
| `HitFinder`, `BeatTracker`, `SpectrumAnalyzer` | Encuentra golpes, pulso y tono | Ninguno |
| `NoteChart`, `GameSession`, `GameClock` | Notas de cada nivel, reglas y tiempo suave | Ninguno; la batería añade su reparto |
| `TapCalibration`, `ClickPlayer`, `GameSounds` | Retraso del sonido y sonidos hechos por código | Ninguno |
| `PcmDecoder`, `SongHitsRepository` | Decodifica la canción y guarda sus golpes | Se quita lo que solo usaba el reproductor |
| `GamePlayer` (ExoPlayer) | Reproduce la canción y baja el volumen al fallar | Ya no depende del reproductor principal |
| `Fretboard`, `GameEffects`, `GameScreen` | Mástil, efectos y menús | Se traen tal cual; se rediseñan en la fase 7 |
| Biblioteca, ajustes y récords | Canciones, preferencias y puntuaciones | Versiones nuevas y pequeñas, solo para el juego |
| Detección de batería (versión 1.0.67, `a5e3975`) | Separa la batería por deducción | Se recupera del historial en la fase 3 y se evalúa |

XpiderMetal quitó después la elección de instrumento, y su propio código llamaba «una suposición» a esa separación. La
batería es, por eso, la parte más incierta del plan.

No se traen las canciones de Jellyfin, la playlist del juego, el Puzle de portadas, youtubedl-android ni el SDK de Glyph
Matrix. Este repo es GPL-3.0.

## Arquitectura

```
app/src/main/java/com/jehutyx/apps/trvehero/
  core/     Reglas, notas, análisis y reloj. Kotlin puro, con tests
  data/     Biblioteca (MediaStore), golpes de cada canción, récords (Room) y ajustes (DataStore)
  player/   ExoPlayer y sonidos del juego
  ui/       Compose: mástil, escenario, menús y tema
docs/       Plan, decisiones y capturas
```

- **Biblioteca:** MediaStore con el permiso de audio, desde Android 10 (API 29).
- **Tiempo:** manda la posición de ExoPlayer, que `GameClock` suaviza en cada fotograma. Cada toque usa la hora exacta que
  da Android, y no la del fotograma.
- **Dibujo:** mástil y escenario en `Canvas`, leyendo el tiempo solo al dibujar para no recomponer en cada fotograma.
- **Privacidad:** las canciones y los resultados no salen del teléfono. Internet, desde la fase 12, solo para buscar la imagen de la banda.

## Fases

Cada fase termina en algo que se puede instalar y comprobar.

### 1. Traer la base (hecha)

- Proyecto Android propio, con la lógica, el audio, las pantallas y los tests de Metal Hero.
- **Lista cuando:** pasan los tests y se puede jugar una canción completa sin XpiderMetal.

### 2. Guitarra en las dos orientaciones (hecha; falta medir en el teléfono)

- En horizontal, mástil en el centro y botones a los lados para los pulgares; el carril central tiene botón en ambos.
- La orientación es automática o fija. No gira a mitad de canción: se pausa, se gira y se continúa.
- Menús adaptados a horizontal.
- Medir en el teléfono los fotogramas y el retraso de los toques, como referencia para las fases siguientes.
- **Lista cuando:** se juega igual de bien en las dos orientaciones.

### 3. Batería (hecha; falta que la pruebes con tu música)

- Tres piezas: caja, platos y bombo. El bombo cruza el mástil y tiene botón propio; en horizontal, uno bajo cada pulgar. Como máximo hay dos golpes a la vez.
- La detección se midió con 10 canciones de MDB Drums (rock, punk, grunge, speed metal), con los golpes anotados por personas. Aciertos (F1, margen de 50 ms): bombo 0,92, caja 0,67, platos 0,75. En speed metal, 0,95, 0,90 y 0,96.
- Los ajustes se eligieron con esas mismas canciones: con otras puede acertar algo menos.
- Los toms no se distinguen de guitarras y bajos (menos de 0,1), así que no tienen carril. Separar pistas con un modelo lo resolvería, pero hay que estudiarlo.
- Blast beats, revisados con Immortal (*Pure Holocaust*, unos 6 bombos y 6 cajas por segundo). Donde el audio tiene un pulso
  rápido y constante se recuperan también los golpes flojos que caen en él: bombo de 0,72 a 0,95 de los golpes del pulso, y caja
  de 0,26 a 0,58. En los pasajes rápidos de los otros discos, bombo de 0,66 a 0,94. No hay una partitura con la que comparar: se
  compara con el pulso medido en el audio, así que indica cuántos golpes hay, no si cada uno es correcto.
- El doble bombo deja un eco débil en la caja: solo se recuperan cajas si las del tramo son bastante fuertes (`Blast.least`).
- Una ráfaga de 4 cajas o más, a menos de 240 ms, se reparte entre los dos pulgares: caja y bombo por turnos, o caja y platos si
  no suena el bombo. Los demás golpes de la ráfaga se quitan. Vale para las notas automáticas, no para las editadas a mano.
- En MDB Drums los resultados no cambian.
- Con muchas notas seguidas los destellos se atenúan, para no tapar las que llegan.
- Para repetir la medición: `DRUM_SONGS=<carpeta> ./gradlew :app:testDebugUnitTest` (ver `DrumEvaluationTest`). Las canciones no van en el repo.
- **Lista cuando:** te convence al tocarla. Si no, sale como «experimental» o se estudia separar pistas con un modelo.

### Ritmos guardados y respaldo (hecho)

- Cada canción se analiza cuando se elige para jugar (o si la carrera la mide para un concierto) y queda en `files/rhythms`, sin límite de canciones. Después se abre sin
  analizarla, aunque se esté midiendo otra.
- Una canción se reconoce por su tamaño y un trozo del centro de su archivo, no por el número que le da Android ni por el título.
  Así vale en otro teléfono con el mismo archivo. Otra copia con otra calidad se analiza de nuevo.
- «Respaldo y restauración», en Opciones, guarda un `.zip` con los ritmos y las notas editadas a mano. No lleva música, récords ni la banda.
- Al restaurar, un nivel que ya está editado en el teléfono no se cambia.
- Si mejora la detección (`SongHits.VERSION`), los ritmos anteriores se analizan de nuevo; las notas editadas se conservan.

### 4. Escenario 2.5D (hecha; falta medir en el teléfono)

- Capas dibujadas por código, cada una a su profundidad: muro de puntos, luces, banda de cuatro y público. El mástil y los
  botones van delante y nunca se mueven, para no perder precisión en los toques.
- El movimiento sigue el pulso de la canción (`StageShow`); el público salta y levanta los brazos con el combo; la Furia lo
  tiñe todo de rojo.
- Composición propia para vertical y para horizontal.
- Calidad Sencilla, Media o Completa, y un interruptor que quita balanceo, zoom, sacudidas y destellos. Las luces nunca
  laten más de tres veces por segundo.
- Medido en el emulador, en vertical, con una partida que se toca sola: 60 fps en Media, igual que sin escenario; en
  Completa, entre 0,2 % y 2,3 % de fotogramas tardíos.
- **Lista cuando:** mantiene 60 fps en calidad media sin empeorar la precisión de los toques, también en el teléfono.

### 5. Carrera con banda propia (hecha; falta que la pruebes jugando y medir en el teléfono)

- Banda: nombre, logo de puntos que se dibuja tocando y cinco colores. Sale al escenario también al tocar una canción suelta.
- Seis lugares (Garaje, Bar, Club, Teatro, Estadio, Festival) con tres conciertos cada uno, que se abren con 0, 5, 13, 22, 32
  y 43 estrellas de las 90 posibles.
- La dificultad se mide escuchando las canciones, solo con la pantalla de carrera abierta. Bastan seis para empezar. Los
  conciertos van de las más fáciles a las más difíciles, y evitan repetir si no obliga a cambiar mucho la dificultad.
- Las canciones de cada concierto quedan guardadas. Si una ya no está en el teléfono, otra ocupa su lugar; si falta a mitad
  del concierto, se salta.
- El público empieza a medias y cada lugar exige más. Si te echan, repites la canción, pero el concierto paga menos.
- Tienda con once artículos (guitarras, baterías y fondos). Cambian el escenario y atraen más fans, no dan puntos. Sin pagos
  reales.
- La base de datos pasa a la versión 2 sin perder los récords.
- **Lista cuando:** se puede avanzar del garaje al festival, y quitar una canción del teléfono no rompe la carrera.

### 6. Editor de notas (hecha; falta probar el gesto de dos dedos en el teléfono)

- Se abre desde la canción, con «Editar las notas», para cada instrumento y nivel. En vertical el tiempo sube, como en el
  mástil; en horizontal va hacia la derecha.
- Línea de tiempo con la onda, los pulsos y los segundos. Tocar un carril pone una nota y tocar una nota la elige; la elegida
  se arrastra, se alarga por su tirador (solo guitarra), se mueve paso a paso con botones o se borra.
- Ajuste libre, al pulso, a medios, a tercios o a cuartos. Deshacer y rehacer mientras el editor está abierto.
- Escuchar la canción con un tic en cada nota, y «Jugar desde aquí» para probarla en el escenario sin guardar puntuación.
- Dos notas del mismo carril nunca quedan a menos de 100 ms, y las largas dejan sitio a la siguiente.
- Cada cambio se guarda al momento en su propia tabla (base de datos versión 3). La automática no se toca y se puede volver a
  ella. Si Android cambia el número de la canción, se reconoce por título, artista y duración.
- Las notas cambiadas se usan también en la carrera. Sus récords van aparte, con la marca «editada».
- La onda obliga a escuchar otra vez, una sola, las canciones ya analizadas.
- **Lista cuando:** se corrige una canción y se juega con esos cambios después de cerrar la app.

### 7. Diseño UI/UX con `/nothing-design` (hecha; falta que apruebes las pantallas)

Sustituida por la fase 11: ni este estilo ni sus fuentes están ya en la app.

- Solo modo oscuro: negro con datos en blanco. El rojo se guarda para la furia, los récords nuevos y los avisos.
- Fuentes incluidas en la app: Doto (el dato principal de cada pantalla), Space Grotesk (textos) y Space Mono (etiquetas y cifras).
- Componentes comunes en `ui/components/Parts.kt`; todas las pantallas usan los mismos.
- Cada carril tiene su marca en la nota y en el botón (punto, raya, triángulo, dos barras, cruz), además del color. El bombo no
  la necesita: es la única nota que cruza el mástil.
- Partida: furia en bloques, combo de puntos sobre un fuego de puntos, confeti en grises y rojo.
- Texto grande hasta el doble en los menús. En la partida crece hasta un 15 % y en los controles del editor hasta un 30 %,
  porque sus sitios tienen un tamaño fijo.
- **Lista cuando:** apruebas las pantallas clave y todas usan el mismo tema.

### 8. Conexión y publicación

- **Conexión (hecha, en XpiderMetal 1.0.127).** «Jugar en Metal Hero», en el menú del reproductor, abre la canción en este
  juego, en la elección de nivel. «Atrás» vuelve al reproductor.
  - Acción `com.jehutyx.apps.trvehero.action.PLAY_SONG`, con la dirección de la canción en MediaStore (`SongRequests`). No puede
    cambiar: XpiderMetal la conoce.
  - Si el juego no está instalado, o la canción solo está en el servidor de Jellyfin, se abre el Metal Hero de siempre.
  - XpiderMetal pausa la música antes, o su ventana flotante taparía los botones.
  - En XpiderMetal está en la rama `trve_hero`, desde la 1.0.123. Solo cambia ese botón: el menú lateral, Ajustes y los accesos
    directos siguen abriendo Metal Hero. Lo que se toca aquí no entra en su playlist *Xpider Metal Hero*.
- **Publicación.** GitHub Actions pasa los tests y compila; la firma se hace en el Mac, con una clave propia que no se sube. Los pasos
  están en [PUBLICAR.md](PUBLICAR.md).
- **Lista cuando:** se instala desde Obtainium y el botón del reproductor abre la canción correcta.

### 9. Personajes y efectos (hecha; falta probarla en el teléfono)

- Salen de la hoja de modelo del héroe, recortada en piezas (`drawable-nodpi`) que el código mueve. Van a todo color, aunque el resto
  siga en negro, blanco y rojo. El ajolote es también el icono de la app.
- **Furia automática:** opción en «Opciones», apagada al principio. Con ella, la Furia empieza en cuanto está lista.
- **Inicio de la Furia:** con la barra al 100 % o al 50 %, a elegir en «Opciones»; al principio, al 100 %. El gallo se puede quitar ahí también.
- **Furia:** las cuerdas sueltan chispas, y el gallo sale unos dos segundos detrás del mástil con un canto corto hecho por código.
- **Nota mantenida:** su barra brilla, la cuerda vibra y la energía baja hasta el dedo.
- **Final:** con 70 % de precisión o más el héroe toca la escoba como guitarra; con menos, la levanta; si el público echa a la
  banda, la tira. El ajolote celebra bajo el confeti en lugar de la bandera de cuadros.
- **Banda:** cuatro variaciones del héroe (pelo, capa y accesorios). Los instrumentos de la tienda y el color de la banda se siguen viendo.
- Sin «Escenario con movimiento» no hay chispas, y el gallo, el héroe y el ajolote se quedan quietos.
- **Lista cuando:** mantiene los 60 fps en el teléfono y te convencen los personajes al jugar.

### 10. Estética huichol (en curso)

El estambre y «Nothing» se quitaron en la fase 11; se conservan las figuras, los estilos de nota y los escenarios.

Inspirada en los cuadros de estambre del pueblo wixárika. Los dibujos son propios, hechos por código.

- **Estilo:** «Huichol», el inicial, o «Nothing», en «Botones y efectos». Las herramientas comunes están en `ui/theme/Yarn.kt`.
- **Partida (hecha; falta que apruebes las capturas y probarla en el teléfono):**
  - Cada carril tiene su figura: flor, serpiente, flecha, maíz y estrella. Las notas son su forma con la figura dentro, o la figura
    entera, a elección. Las largas son serpientes.
  - Mástil con bordes de cordón, furia en triángulos, combo sobre llamas, pétalos al acertar, sol detrás del gallo y marco de cordón
    en la pausa y el final (`YarnNeck.kt` y `GameEffects.kt`).
  - Lo que se toca no cambia de sitio. El estambre se dibuja una vez, y luego solo se mueve.
  - Medido en el emulador, en vertical y calidad Media, unos 12 segundos en Difícil: 0,27 % de fotogramas tardíos (2 de 742).
    Con «Nothing», ninguno de 739.
- **Menús (hechos; falta que apruebes las capturas):** portada, canciones, carrera, tienda, récords, respaldo, editor y ajustes. Colores en
  `HuicholScheme`, y botones, cordones, triángulos y medallones en `ui/components/YarnParts.kt`. Los textos van sobre fondo liso.
  Con «Nothing» quedan como estaban.
- **Fuente de los títulos (pendiente):** sigue la de puntos hasta que elijas otra.
- **Escenario (hechos todos menos Bar, que espera su imagen):** detrás de la banda va la imagen de cada lugar
  (`drawable-nodpi/stage_*.webp`), oscurecida para que se lean las notas. Se aclara con la música y se tiñe con la furia. Las medidas
  de cada una están en `Backdrop.kt`; para añadir otra basta la imagen y una línea ahí. En el bar y fuera de la
  carrera sigue el muro de puntos.
  - Medido en el emulador, en Arena, en vertical, unos 13 segundos: 0,51 % de fotogramas tardíos (4 de 780).
- **Lista cuando:** apruebas las pantallas y mantiene los 60 fps en el teléfono.

### 11. Diseño neón huichol (hecha; falta que apruebes las capturas)

Sustituye al estambre de la fase 10 y a «Nothing». Sigue la skill `.claude/skills/huichol-design`.

1. **Base (hecha; falta que apruebes las capturas):** colores en `ui/theme/Neon.kt`, Metal Mania y Rajdhani en `Type.kt`, y la araña de
   `imgs/logo.svg` como icono y al abrir la app. El logo completo es `drawable-nodpi/logo.webp`.
2. **Componentes y portada (hechos; falta que apruebes las capturas):** en `ui/components/NeonParts.kt`: botones con gema, marco y
   filas de cuentas, interruptor, deslizador, medallones, ventanas y fondo de telaraña. El fondo se queda quieto sin «Escenario con
   movimiento» o con una ventana encima. Lo que hay tras una ventana se desenfoca desde Android 12; antes solo se oscurece.
   Con la skill ampliada: casillas, botones de opción, campo de texto, selectores en dorado y ventanas con título y botón de cerrar.
   Dos colores tienen más luz que en la skill, para que se lean: el borde de lo apagado y el texto de ayuda de los campos.
   La portada tiene Carrera, Elegir una canción, Récords y Opciones. En Opciones (`OptionsScreen.kt`): Botones y efectos, Furia
   automática, Desintegrar las notas, Escenario con movimiento, retraso del sonido, calibrar y respaldo; las jugadas hace poco están al principio de la pantalla de elegir.
   La pantalla de la canción tiene la portada grande y los niveles en tres fichas con llamas (`LevelTiles.kt`).
   Medido en el emulador, 8 segundos en la portada: ningún fotograma tardío de 483.
3. **Resto de los menús (hechos; falta que apruebes las capturas):** carrera, tienda, banda, concierto, récords, respaldo, elección de
   nivel, calibrador y editor. Fondo de telaraña más tenue donde hay texto; quieto, sin fondo, en el calibrador y el editor. Los colores
   de los carriles están en `NeonLanes` (`Neon.kt`): los usan el editor y la partida.
4. **Partida en chaquira neón (hecha; falta que apruebes las capturas):** mástil, notas, botones, furia, combo, golpes, gallo, pausa y
   final. Se conservan las cinco figuras, los dos estilos de nota y el sitio de cada control. Está en `ui/game/NeonNeck.kt`, que
   sustituye a `YarnNeck.kt`: las cuentas se dibujan una vez y luego solo se mueven.
   Medido en el emulador con un jugador automático: ningún fotograma tardío de 1.893 con golpes y furia, de 1.058 con notas largas, ni
   de 474 tumbado. Sin tocar nada tarda lo mismo que con el estambre. Falta un teléfono real.
5. **Limpieza (hecha):** fuera «Nothing» con su opción, el estambre, las fuentes Doto, Space Grotesk y Space Mono, y los textos sin
   uso. Quien tuviera elegido «Nothing» pasa al neón. Comprobado con capturas de antes y después de 14 pantallas: solo cambia
   «Botones y efectos», que ya no tiene la fila «Estilo». En la partida, ningún fotograma tardío de 627.

### 12. Experto, conciertos a tu gusto e imagen de la banda (hecha; falta que la pruebes jugando)

- **Experto:** todos los golpes que se encuentran, sin filtrar por fuerza ni por velocidad. En batería cada golpe va en su tambor, sin
  repartir los blast beats, y puede haber tres a la vez. Se paga 2,5 veces lo de Fácil. Los niveles van en cuatro fichas, de dos en dos.
- **Conciertos:** tres canciones en todos los lugares. Al azar, del mismo género si hay suficientes y con la dificultad del lugar; el
  Festival, solo black metal, death metal y derivados (`Genres.kt`). Si faltan, completa con otras de metal y luego con cualquiera.
- **A tu gusto:** al crear la banda se decide quién elige las canciones. Si es el jugador, antes de comenzar ve los 18 conciertos y
  elige en cada uno las que quiera; los que no toque quedan al azar. Una vez que comienza la carrera ya no se pueden cambiar: solo se
  sustituyen las que falten en el teléfono. Los conciertos más largos pagan más dinero en proporción.
- **Varias carreras (`CareersScreen.kt`):** cada una con su banda, de nombre distinto, y sus estrellas, dinero, equipo y canciones. Se
  juega la última que se abrió, que es también la del escenario al tocar una canción suelta. Se pueden borrar, con aviso.
- **Imagen de la banda:** del teléfono, con el selector de Android y sin permisos nuevos, o de Openverse, elegido por el usuario
  (`BandImages.kt`). Se guarda una copia cuadrada en la app, con el crédito del autor, y sale en la carrera y en el escenario.
  Openverse permite 10 búsquedas al día por conexión sin cuenta.
- La base de datos pasa a la versión 5 sin perder nada; la carrera que hubiera cuenta como empezada.
- Medido en el emulador, en Experto y sin tocar notas: 0 fotogramas tardíos de 503, y 2 de 379 en un concierto.
- **Lista cuando:** Experto se deja jugar en el teléfono y los conciertos salen variados.

### 13. Preparación en segundo plano y ajustes de la partida (hecha; falta probarla en el teléfono)

- **Canciones de los conciertos (`SongPreparer.kt`):** desde que se crea la banda se escuchan en cualquier pantalla del juego, no solo
  en Carrera. Una barra abajo dice cuántas van, y luego que ya se puede tocar. Se detiene mientras se toca una canción, se abre el
  editor o se calibra. Sin permisos nuevos: con el juego cerrado o en pausa por Android no avanza, y sigue al volver.
- Un concierto con canciones elegidas se puede tocar sin esperar a las demás.
- **Inicio de la canción:** dos segundos entre el último número y la canción. Al continuar tras una pausa, no.
- **«Salir»** de una canción vuelve a sus niveles en lugar de cerrar el juego.
- **Lista cuando:** la preparación no se nota en los menús del teléfono y el aviso llega.

## Riesgos

| Riesgo | Cómo se controla |
| --- | --- |
| La batería deducida de una mezcla densa falla | Fase propia, evaluación con canciones reales y editor para corregir |
| Las capas y los efectos bajan los fotogramas y empeoran el ritmo | Calidades gráficas y medición en cada fase |
| El audio Bluetooth llega tarde | Calibración separada para Bluetooth, como en la base |

## Decisiones tomadas por defecto

Se pueden cambiar:

- Nombre visible «Xpider Metal Trve Hero» y paquete `com.jehutyx.apps.trvehero`.
- Metal Hero sigue dentro de XpiderMetal, y sus récords no se importan.
- Sin compras, anuncios ni cuentas. Internet solo para buscar la imagen de la banda.
