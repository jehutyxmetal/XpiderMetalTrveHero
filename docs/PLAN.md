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
- «Respaldo y restauración», en Opciones, guarda un `.zip` con los ritmos, las notas editadas a mano, las bandas con su carrera, historia e imagen, los récords,
  los jefes vencidos, la configuración y el idioma (`core/game/SavedGame.kt`). No lleva la música.
- Las tablas se guardan con los nombres de sus columnas: una versión posterior puede leer los respaldos de antes, y las anteriores se saltan lo que no conocen.
- Al restaurar, las carreras se agregan a las del teléfono, sin repetir las que están igual. De los récords queda el mejor, y la configuración se cambia.
- Android da otros números a las canciones en otro teléfono: se buscan por título, duración y artista.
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
- **Escenario (hechos todos):** detrás de la banda va la imagen de cada lugar
  (`drawable-nodpi/stage_*.webp`), oscurecida para que se lean las notas. Se aclara con la música y se tiñe con la furia. Las medidas
  de cada una están en `Backdrop.kt`; para añadir otra basta la imagen y una línea ahí. Fuera de la
  carrera sigue el muro de puntos.
  - Medido en el emulador, en Arena, en vertical, unos 13 segundos: 0,51 % de fotogramas tardíos (4 de 780).
- **Lista cuando:** apruebas las pantallas y mantiene los 60 fps en el teléfono.

### 11. Diseño neón huichol (hecha; falta que apruebes las capturas)

Sustituye al estambre de la fase 10 y a «Nothing». Sigue la skill `.claude/skills/huichol-design`.

1. **Base (hecha; falta que apruebes las capturas):** colores en `ui/theme/Neon.kt`, Metal Mania y Rajdhani en `Type.kt`, y la araña de
   `imgs/logo.svg` como icono y al abrir la app, hasta que en la fase 15 los cambió el gallo en 8 bits. El logo completo es `drawable-nodpi/logo.webp`.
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
- **Inicio de la canción:** esperaba dos segundos tras el último número; se quitó en la fase 14.
- **«Salir»** de una canción vuelve a sus niveles en lugar de cerrar el juego.
- **Lista cuando:** la preparación no se nota en los menús del teléfono y el aviso llega.

### Fases 14 a 19: lo decidido el 31 de diciembre de 2026

Rama `slider_setlists_y_dificultad`, desde la 0.3.0. Van en este orden, una por una, con capturas al final de cada una.

| Tema | Decisión |
| --- | --- |
| Slider | Tres modos a elegir: camino continuo, tramos con descansos, y taps y sliders mezclados |
| «Salir» en una canción abierta desde otra app | Cierra el juego y vuelve a esa app |
| Fallar mucho | Dos opciones: una para la canción suelta y otra para la carrera |
| Trastes | De 3 a 5 en cualquier dificultad, solo en guitarra |
| Mover el dedo en una nota larga | La cinta ondula, da puntos y furia, y la canción vibra |
| Setlists | Más largos según el lugar, con nombre y género, sin repetir, y a la vista como cartel |
| Paisajes | Más visibles, con más vida, grandes en los menús y distintos en cada concierto |
| Personajes en 8 bits | En el menú principal, y como público en los conciertos |

### 14. Ajustes de la partida y pantallas (hecha; falta que apruebes las capturas y probarla en el teléfono)

- **Efectos de sonido:** en «Opciones», un interruptor general y uno por grupo: cuenta atrás, público (abucheo y ovación), gallo, y
  bajar la música al fallar. El calibrador suena siempre, porque sin sus clics no sirve.
- **«Salir»:** si la canción vino de otra app, cierra el juego desde la pausa, desde el final y desde la X de los niveles. Si se
  eligió dentro del juego, sigue volviendo a los niveles. «Otra canción» se queda en el juego.
- **Terminar al fallar:** la canción suelta usa el mismo medidor de público que la carrera (`GameSession.demand`), y se ve en pantalla.
  - Canción suelta: apagada al principio, como hasta ahora. Al fallar, la canción termina con su resultado y sin récord.
  - Carrera: encendida al principio, como hasta ahora. Apagada, se sigue hasta el final, y cada canción en la que el público se
    hartó baja la paga igual que un «te echaron».
  - En las pruebas del editor no se aplica.
- **Pantallas:** el botón principal queda fijo abajo, siempre a la vista, y lo demás se desplaza encima. Empieza por el final de una
  canción, el final de un concierto, el concierto, los niveles, la pausa y «Te echaron»; luego carrera, tienda y banda. En vertical y tumbado.
  - En los niveles, tocar uno lo elige y «Jugar» empieza. Antes empezaba al tocar el nivel.
  - En Carrera, el botón fijo lleva al primer concierto sin terminar.
- **Inicio de la canción:** entra justo al acabar la cuenta «3, 2, 1», sin espera. Las notas ya bajan durante la cuenta.
- **Imagen del Bar:** añadida en `Backdrop.kt`, así que ya todos los lugares tienen la suya.
- **Iconos:** los botones llevan icono con texto. Los secundarios van en una fila de iconos con su nombre debajo, para que se
  entiendan y los lea el lector de pantalla.
- **Lista cuando:** en un teléfono pequeño y con letra grande se continúa un concierto sin desplazar la pantalla.

### 15. Dificultad por género y setlists (hecha; falta que apruebes las capturas y probarla en el teléfono)

- **Dificultad (`Difficulty.kt`):** de 0 a 1. Golpes por segundo 45 %, bombo y caja muy seguidos 35 %, velocidad del pulso 10 % y
  cambios de altura 10 %. Ajustada con 24 canciones de Helloween, Iotunn, In One Place e Immortal.
  - Manda lo que se oye; el género corrige una cuarta parte, con la tabla de `Genres.kt`, de balada y doom a grindcore y technical
    death. Una canción sin género usa solo lo medido.
  - De 1 a 5 en escala fija, en vez de comparada con las demás del teléfono. Se ve en las listas de canciones si ya se midió.
  - Las canciones ya preparadas se recalculan con sus golpes guardados, sin escucharlas otra vez. Mientras tanto se pueden tocar
    los conciertos que ya tienen canciones; los demás esperan, para no elegir entre pocas.
- **Al azar en la carrera:** cada concierto busca una dificultad, de 0,25 en el primero a 0,85 en el último, y elige entre las más
  cercanas de su género.
- **Largo:** Garaje y Bar 3, Club y Teatro 4, Arena 5, Festival 6. Son 75 canciones por carrera. Se preparan hasta 90, o las que
  hagan falta para los géneros de los conciertos, empezando por los primeros. La paga sube con el número de canciones.
- **Identidad:** cada concierto recibe un género de los que hay en el teléfono y un nombre según él, como «Noche de power metal».
  Sin géneros escritos en las canciones, el concierto se llama por su lugar y su número.
- **Sin repetir:** ninguna canción sale en dos conciertos mientras haya otras. Con pocas se repiten, y las recién tocadas van al final.
- **Cartel (`Poster.kt`):** el setlist se ve antes de tocar, entre canciones y al final, con las tocadas, sus estrellas y la que sigue.
- **Icono de la app:** el gallo en 8 bits, en `drawable/ic_launcher_foreground.xml`, también al abrir el juego. Sirve de modelo para la fase 18.
- Las carreras ya empezadas conservan sus canciones y su largo. La base de datos pasa a la versión 6 sin perder nada.
- **Lista cuando:** con tu música, la dificultad de unas 20 canciones conocidas te parece bien, y una carrera nueva no repite.

### 16. Trastes y notas largas (hecha; falta que apruebes las capturas y probarla en el teléfono)

- **Trastes:** «Auto» (3, 4 y 5, como hasta ahora), 3, 4 o 5, junto al nivel, en canción suelta y en carrera. La batería usa
  siempre sus tambores. Cambia dónde caen las notas, no cuántas hay.
  - Con otro número de trastes, el récord es aparte. Los récords de ahora cuentan como «Auto». Elegir el número que el nivel ya trae
    es lo mismo que «Auto».
  - Las notas editadas a mano valen para el número de trastes con el que se hicieron.
- **Mover el dedo en una nota larga:** la cinta ondula con la velocidad del dedo y da puntos extra y algo de furia, con un tope para
  que no convenga más que acertar. Salirse del traste no suelta la nota: solo levantar el dedo.
- **Vibrato:** sobre toda la mezcla, con un procesador de audio propio en `GamePlayer`. No cambia la duración, así que las notas no
  se desfasan. Se puede apagar con los demás efectos de sonido. Por Bluetooth se oirá un poco tarde.
- **Lista cuando:** las notas siguen a tiempo tras una canción entera con vibrato, y la carga del teléfono no sube.
- **Cómo quedó:** el dedo cuenta en cualquier dirección. El extra llega como mucho a la mitad de lo que da sostener la nota, y la furia
  sube como con una nota más por cada 0,6 s de dedo rápido. Con el vibrato encendido, la canción espera solo 120 ms en el búfer, para
  que se oiga casi con el dedo; un test comprueba que al parar la canción sigue en su sitio exacto. En el emulador, el hilo de
  sonido usó 4,2 % de un núcleo con el dedo quieto y 3,1 % con vibrato. Falta oírlo y medirlo en un teléfono.

### 17. Modo Slider (hecha; falta que apruebes las capturas y probarla en el teléfono)

- **Estilo de juego:** Taps (el de siempre), Camino continuo, Tramos con descansos, o Mezclado. Se elige antes de tocar, en canción
  suelta y en carrera. Solo en guitarra: el bombo de la batería cruza todo el mástil.
  - **Camino continuo:** una cinta une todas las notas. Cada una cuenta si el dedo está en su traste cuando llega; cuanto más
    centrado, mejor. Levantar el dedo no termina nada, solo se pierden las notas que pasen.
  - **Tramos con descansos:** se unen las notas a menos de unos 600 ms. Se baja el dedo al empezar, a tiempo, y se levanta al acabar.
  - **Mezclado:** las notas sueltas son taps y los pasajes rápidos se arrastran.
- Un camino es de un solo dedo: en los tramos de slider no hay acordes. Los saltos entre notas muy seguidas se acortan, para que el dedo llegue.
- Las reglas van en `core/game`, con sus tests. Récords aparte para cada estilo. El editor sigue con taps.
- Primero se hace Camino continuo para que lo pruebes, y con lo que digas, los otros dos.
- **Cómo quedó Camino continuo:** se elige en «Estilo de juego», bajo los trastes. Una nota cuenta si el dedo pasa por su traste hasta
  60 ms antes o después; cerca del centro es perfecta. De un traste al siguiente hay al menos 100 ms. El dedo puede estar puesto
  desde la cuenta atrás. En una nota larga se puede salir y volver: solo se pierden los puntos de ese rato. Acostado, cada lado
  tiene todos los trastes, para el pulgar que prefieras. Probar las notas desde el editor siempre es con taps.
- **Cómo quedaron los otros dos:** la primera nota de cada cinta se toca a tiempo y las demás se siguen; un aro blanco dice dónde
  levantar el dedo. No levantarlo solo cuesta la primera nota de la cinta siguiente, y se puede retomar una cinta ya empezada sin que cuente como error.
  - **Tramos:** una cinta de más de 6 s se corta donde haya más hueco, para que siempre haya descansos. Con 25 canciones reales duran unos
    3 s, con medio segundo de descanso o más (en Fácil, 1 s cada cinta y otro de descanso).
  - **Mezclado:** es cinta lo que tenga 4 notas rápidas seguidas o más, y «rápido» depende del nivel. En esas canciones es entre un
    cuarto y un tercio de las notas. Lo demás son taps, con sus acordes y notas largas.
- **Por decidir cuando lo pruebes:** si 60 ms, el ancho del centro y los 100 ms por traste se sienten bien en un teléfono.
- **Lista cuando:** los tres se juegan bien en Normal y Difícil en el teléfono, en vertical y tumbado.

### 18. Personajes en 8 bits (hecha; falta que apruebes las capturas y probarla en el teléfono)

- **Quiénes:** el héroe, el gallo, el ajolote y los cuatro de la banda son dibujos propios (`pixel_heroes.png`). El público y los que
  pasan salen de la plantilla del autor del juego: 30 personas con cinco poses (`pixel_people.png`), 5 perros, 10 gatos y una tortuga
  (`pixel_animals.png`). Los personajes a todo color siguen en el escenario y en los finales.
- **La plantilla:** venía con el fondo azul y borrosa. Cada figura se redujo a sus píxeles de verdad, con pocos colores y contorno.
  En la fila «Gato Carey» tres de las cinco poses son tortugas: el gato usa las dos suyas, y la tortuga pasa por su cuenta.
- **Menú principal:** los siete en dos filas, respirando. Al tocar uno, salta y toca o canta. Entre las dos filas pasan personas y animales.
- **Público:** en los conciertos y en la canción suelta. Bailan con el pulso, levantan los brazos según el ánimo, y con la furia se
  empujan. Cuando están por echar a la banda sacan los palos. Hay de una a tres filas, según el lugar y la calidad gráfica.
- **Medido en el emulador:** 60 fps con tres filas y furia (0,2 % de cuadros lentos).

### Banda a tu gusto (hecha; falta que la pruebes en el teléfono)

- **Quiénes:** en «Editar la banda» se elige entre 8 bits y Clásica (la de todo color, con las guitarras y baterías de la tienda).
  Las carreras que ya existían siguen en Clásica; las nuevas empiezan en 8 bits. Hay 53 personajes para los cinco puestos, y nadie se repite.
- **Cinco puestos:** cuatro que tocan y el vocalista, que solo canta. Guitarrista: guitarra, violín y arpa. Bajista: bajo, acordeón y
  órgano. Baterista: batería, tambores y xilófono. Vientos: flauta y trompeta. Los instrumentos salen de la plantilla del autor
  (`pixel_instruments.png`); el micrófono no venía y es un dibujo propio.
- **Líder:** lo elige el jugador. Lleva corona y su instrumento atrae el doble de fans. Al principio es el vocalista.
- **Desbloqueables:** los demás instrumentos de cada puesto se abren con las estrellas de la carrera. Cada uno evoluciona con las
  estrellas ganadas mientras se lleva puesto: Común, Huichol (6), Nórdica (16), De huesos (30) y Celestial (50). Cada evolución da
  3, 6, 10 y 15 % más de fans. Al terminar un concierto se dice qué evolucionó y qué se abrió.
- **Tocando:** se ven tocar en el escenario, la carrera, la pantalla del concierto y el editor. Las manos, las baquetas y el arco van
  con el pulso. El tamaño de cada instrumento sale de medir el cuerpo: 36 de ancho y 44 de alto, en medios puntos.

- **En la furia:** mientras dura (12 s), todos tocan la versión Celestial de su instrumento, aunque no la tengan, y a cada uno lo rodea
  su elemento: fuego el guitarrista, agua el bajista, tierra el baterista, aire los vientos y sagrado el vocalista (`Auras.kt`).
  El vocalista se transforma en guerrero azteca (`pixel_warrior.png`, dibujo propio). La banda Clásica solo tiene los elementos.

### 19. Paisajes de la carrera (hecha; falta que apruebes las capturas y probarla en el teléfono)

- **Más visibles:** la imagen se oscurece entre la mitad y un tercio de lo que antes. El mástil empieza más abajo y es translúcido a lo lejos.
  Una prueba exige que el borde claro de cada nota tenga 3 a 1 de contraste en los 18 conciertos, aun sobre blanco puro.
- **Con más vida:** el suelo se mueve más que los edificios. Las ventanas, los faroles y la luna laten con la música, y cada concierto
  tiene su clima: luciérnagas, lluvia, tormenta, niebla, chispas, confeti, hojas, nieve o fuegos artificiales.
- **Distintos:** los tres conciertos de un lugar cambian de luz y de clima sobre la misma imagen (`Atmosphere.kt`).
- **En los menús:** la carrera es un mapa de gira con cada lugar en grande, en gris si aún no se abre. El concierto abre con su paisaje y la
  banda tocando sobre el cartel.
- Con «Escenario con movimiento» apagado todo se queda quieto, también la banda. El relámpago es suave y uno cada seis segundos.
- **Corregido de paso:** al entrar a un concierto con «Horizontal» elegido, la pantalla se bloqueaba antes de girar.
- **Medido en el emulador:** 60 fps en calidad Media, con 0,2 a 0,3 % de cuadros lentos.
- **Lista cuando:** el lugar se reconoce mientras tocas, las notas se leen y mantiene los 60 fps en el teléfono.

### 20. Carpetas, duración, nombres e iconos (hecha; falta que la pruebes en el teléfono)

- **Carpetas de música:** en Opciones > Carpetas se marca de cuáles salen las canciones, también por subcarpeta. Las nuevas se agregan solas.
  Una canción de una carpeta quitada conserva su récord, y se abre si la pide XpiderMetal. En los conciertos al azar otra toma su lugar;
  las que eligió el jugador se quedan.
- **Duración máxima:** al crear una carrera hay que elegir 3, 4, 5 o 7 minutos, o sin límite. Nada viene marcado. Se dice cuántas canciones
  caben, y si se repetirán. Como el resto de las canciones, no se cambia después; las carreras que ya existían siguen sin límite.
- **Nombres:** cada integrante tiene el suyo, al azar hasta que el jugador lo cambia. También en la banda Clásica. Si dos cambian de
  lugar, el nombre va con el personaje.
- **Iconos:** lo principal de cada pantalla sigue siendo un botón con texto, y también lo que no se puede deshacer. Lo demás son iconos, con su
  nombre debajo o al dejar el dedo encima.

### 21. Figuras nítidas y peleas en el Garaje (hecha; falta que la pruebes en el teléfono)

- **Nitidez:** la gente y los animales se volvieron a sacar de las plantillas del autor con todos sus puntos: el doble que antes, en el mismo
  tamaño. Los personajes dibujados a mano tienen también el doble, sin escalones, y los instrumentos un contorno completo y menos colores.
- **Puntos iguales:** lo que es de 8 bits se mueve por píxeles enteros y ya no se acerca con el ritmo, porque eso deformaba sus puntos.
- **Peleas:** en los conciertos del Garaje suben dos personas a pelear a un lado del mástil, o cuatro, a los dos lados. Quiénes, cuándo y quién
  gana es al azar. Se detienen con la pausa y no salen si el escenario no se mueve.

## Modo historia (fases 22 a 26)

La historia acompaña el avance de la banda en la carrera, con diálogos y peleas por turnos. Lo primero es una prueba completa entre
crear la banda y el primer concierto del Garaje, con texto y figuras provisionales.

### Lo que elegiste

| Tema | Decisión |
| --- | --- |
| Entrada | Al crear la banda: «Con historia» o «Solo conciertos». Las carreras que ya existen siguen sin historia |
| Equipo | Los cinco integrantes, cada uno con su vida, su turno y la magia de su elemento |
| Turnos | El juego espera tu comando. Atacar al ritmo da más daño, y al recibir un ataque se puede hacer parry, que contraataca |
| Ofrecer regalo | Los tres efectos: ganar al enemigo como amigo, calmarlo y pedir ayuda a los espíritus. Depende del regalo |
| Música | Un tema de 8 bits hecho por el juego |
| Derrota | La historia sigue por otro camino |
| Avance | Lo ganado en los conciertos y, además, experiencia de las peleas |
| Regalos | Se compran en la tienda y se ganan. Se gastan al usarlos |

### La prueba: «El vecino»

1. Se crea la banda con historia. Si el jugador elige las canciones, eso va antes.
2. Diálogo: la banda ensaya en el garaje y un vecino llega a quejarse del ruido. Las canciones se preparan mientras tanto.
3. Pelea contra el vecino, con los tres comandos y unos regalos ya dados.
4. Un diálogo distinto para cada final: ganar, hacerse amigos o perder.
5. Se abre la carrera, con el primer concierto del Garaje listo.

### 22. Guion y diálogos (hecha; falta que la apruebes y probarla en el teléfono)

- **Guion en texto:** un archivo por idioma en `assets/story/`, que puedes escribir sin tocar código. Un test avisa de la línea que esté mal,
  de los caminos que no llegan a ningún lado y de lo que falte en un idioma.

  ```
  capitulo: GARAGE-0 | empieza: ensayo
  personaje: vecino | nombre: El vecino | figura: 19

  # ensayo
  fondo: GARAGE-0
  LIDER: ¡Otra vez desde el principio!
  vecino: ¿Saben qué hora es?
  BATERISTA: Hora de {banda}.
  pelea: vecino | gana: silencio | amigo: invitado | pierde: desvelo
  ```

- **Quién habla:** por su puesto, para que salga el personaje y el nombre que eligió el jugador.
- **Pantalla:** el paisaje del lugar, las figuras y un cuadro de texto. Un toque completa el texto y otro avanza. Se lee con TalkBack y cabe
  con letra grande, en vertical y tumbado.
- **Saltar:** siempre se puede, con confirmación. El diálogo se salta hasta la siguiente pelea o hasta los conciertos. Una pelea saltada sigue
  por el camino de ganar, y se guarda como saltada para no dar recompensa.
- **Guardado:** por banda, en la versión 9 de la base de datos (tabla `stories`): línea, capítulos terminados y final de cada pelea. Si se
  cierra la app, se retoma en la misma línea. La experiencia y los regalos se agregan en la fase 25.
- **Antes de los conciertos:** mientras falte un capítulo, el botón fijo de Carrera lo abre, y también tocar los conciertos que van después.
- **Pelea simulada:** muestra a la banda y al vecino, y tres botones para elegir el final. La fase 23 la reemplaza.
- **Piezas:** `core/story/` (`Script.kt`, `ScriptReader.kt`, `StoryProgress.kt`), `data/story/StoryRepository.kt`, `ui/story/` y los guiones
  `assets/story/es.txt` y `en.txt`. Cómo se escriben está explicado al principio de `es.txt`.
- **Lista cuando:** la prueba se recorre de principio a fin con una pelea simulada, y una carrera sin historia queda igual que hoy.

### 23. Pelea por turnos (hecha; falta que la pruebes en el teléfono)

- **De lado a lado:** la banda a la izquierda y los rivales a la derecha. En horizontal, dos adelante (guitarrista y baterista) y tres atrás. En
  vertical, los cinco en una sola fila. Quien ataca corre hasta su objetivo y vuelve.
- **Poses de las plantillas del autor:** esperar (respiran, cada quien a su ritmo), cansado con poca vida, correr, golpear, rezar para la magia,
  daño, caído y celebrar. Los cuatro músicos del juego no vienen en ninguna plantilla de pelea: tocan, alzan los brazos y caen por código.
- **Veinte personajes nuevos** (figuras 54 a 73), con trece estados cada uno. También se pueden elegir para la banda.
- **Catorce jefes** (figuras 74 a 87), solo para la historia, con los nombres de los archivos de su autor. Reemplazan a los quince de antes.
  - 14 estados y **4 ataques finales** de cuatro tiempos. Los usa por turnos: se prepara, y en el siguiente lo lanza contra toda la banda. Protegerse
    o darle café lo vuelve la mitad de fuerte.
  - **Efectos especiales:** once tipos (`Blasts.kt`): carga alrededor del jefe, chorro hacia la banda y estallido, con temblor. Con las animaciones apagadas
    no salen.
  - **Ficha técnica:** se abre antes de cada pelea con un jefe (`BossCard.kt`), con sus estados y ataques en movimiento.
  - Los dibujos se recortan con `docs/sprites/jefes.py`. Miran a la izquierda, con sus textos al derecho.
- **El rival** se define en el guion, con la línea `rival:`. Caben hasta tres.
- **Regalos de prueba:** se dan en cada pelea y no se guardan. El inventario llega en la fase 25.
- **Los estados** (dormido, borracho, confuso, miedo…) todavía son solo dibujos: falta decidir qué hace cada uno.
- **Dónde se escribe la historia:** `docs/historia/`, un archivo por lugar. **Cómo se recortaron las plantillas:** `docs/sprites/`.

- **Reglas (`core/battle/`):** Kotlin puro con tests, y azar con semilla. El orden de cada ronda sale de la velocidad.
- **Pelear:** daño según el ataque, sin costo. Se elige a quién si hay varios enemigos.
- **Magia:** gasta energía, que se recupera un poco cada turno.

  | Integrante | Elemento | Magia |
  | --- | --- | --- |
  | Guitarrista | Fuego | Daño fuerte a uno |
  | Bajista | Agua | Cura a uno |
  | Baterista | Tierra | Protege a todos dos rondas |
  | Vientos | Aire | Daño a todos y los retrasa |
  | Vocalista | Sagrado | Levanta a un caído o cura a todos |

- **Ofrecer regalo:** cada enemigo prefiere unos regalos, y los diálogos dan la pista.

  | Tipo | Ejemplo provisional | Efecto |
  | --- | --- | --- |
  | Para el enemigo | Pan dulce, demo en casete | Llena su simpatía. Completa, deja de pelear y se vuelve fan |
  | Para calmarlo | Café de olla | Baja su ataque dos rondas |
  | Ofrenda | Vela, maíz | Un espíritu cura, protege o ataca |

- **Pantalla:** enemigos arriba y banda abajo en vertical; enfrentados en horizontal. Siempre a la vista: vida, energía y de quién es el turno.
- **Figuras provisionales:** el vecino sale de `pixel_people.png`, que ya tiene golpe, herido y caído. La banda solo tiene dibujos tocando:
  hasta tener los suyos, avanza, destella y se inclina por código. Las magias usan los elementos de `Auras.kt`.
- **Lista cuando:** se puede ganar, hacerse amigo y perder contra el vecino, y cada final lleva a su diálogo.

### 24. Ritmo y parry (hecha; falta sentirla en un teléfono real)

- **Tema de 8 bits:** hecho por código a 120 pulsos por minuto, en bucle de 16 segundos, con el reproductor y la calibración de las canciones.
  Los golpes caen en su pulso. Si la música no suena, el pulso sigue solo.
- **Ataque:** tras elegir «Pelear», un anillo se cierra sobre el objetivo. Tocar en el pulso da 50 % más de daño; cerca, 20 %; fuera, el normal.
- **Parry:** el anillo se cierra sobre quien va a recibir el golpe. Justo a tiempo no hay daño y el integrante contraataca (80 % de su ataque);
  cerca, la mitad; fuera, completo. Si el golpe es para todos, un solo toque los cubre y contesta el que tiene más ataque.
  - **Amagos (20 %):** el anillo se esfuma 300 ms antes de cerrarse y vuelve a empezar; el golpe llega dos pulsos después.
  - **Combos (25 %):** dos o tres golpes seguidos que juntos valen uno. Solo hay contraataque si todos se paran.
  - **Ataque final:** también se puede parar.
- **Márgenes:** 50 ms justo y 120 ms cerca. Solo cuenta el primer toque de cada golpe. Están en `core/battle/Rhythm.kt`.
- **Sin ritmo:** «Golpear al ritmo», en Opciones. Apagado, o con TalkBack, no hay toques y la banda detiene 25 % de cada golpe.
- **El vecino** pasó de 19 a 24 de ataque. En 2000 peleas, solo pegando: 27 % de victorias fallando todos los toques, 99 % aprendiendo y 85 % sin ritmo.
- **Lista cuando:** el parry se siente justo en un teléfono real, con altavoz y con Bluetooth calibrado.

### 25. Avance de la banda (hecha; falta jugarla en un teléfono real)

- **Estrellas:** cada una da 1 % más de vida a todos. **Instrumento:** el que lleva cada quien suma 8, 16, 25 o 35 % de ataque y magia según su
  evolución.
- **Experiencia:** cada puesto sube del nivel 1 al 20; cada nivel da 2 % de vida y 3 % de ataque y magia. Es del puesto y no del personaje. Ganar
  y hacerse amigos dan lo mismo; quien cayó aprende la mitad, y al perder todos aprenden 30 %. Saltar la pelea no da nada.
- **Fans:** «Público», una vez por pelea y desde 10 fans, gasta el turno y cura a los que siguen en pie: 10 % con 10 fans, 30 % con 1000 y 50 % como máximo.
- **Regalos:** se venden en la tienda, de 30 a 80 $, y caben 9 de cada uno. Cada pelea ganada deja uno; un concierto que mejora su marca deja uno
  con 3 estrellas y dos con 5. Lo gastado se guarda al terminar la pelea: salir a la mitad la empieza de nuevo con todo.
- **Fuerza:** un botón en la carrera muestra nivel, vida, ataque y magia de cada quien. Solo lo ven las carreras con historia, como los regalos.
- **Datos:** la base pasa a la versión 10. Las bandas que ya existían reciben los regalos del principio.
- **Equilibrio:** `GrowthTest` juega 21 000 peleas con bandas de los seis lugares. Los números sugeridos para cada lugar están en `docs/historia/LEEME.md`.
- **Lista cuando:** la misma pelea se nota más fácil tras ganar estrellas, y los récords de canciones no cambian.

### 26. La historia completa (hecha; falta que la pruebes en el teléfono)

- **19 capítulos:** uno antes de cada concierto, y el final después del último. 83 escenas y 16 peleas: los catorce jefes, El vecino y El inspector.
  El borrador es de Claude, aprobado por el autor el 1 de enero de 2027, y está en `docs/historia/`.
- **Orden:** un capítulo espera a que se toque el concierto anterior. Antes bastaba con que se abriera el lugar, y habrían salido tres seguidos. Quien se
  adelanta a un concierto ve primero lo que le falta (`StoryProgress.due` y `before`).
- **Después de un concierto:** `cuando: despues` en la línea del capítulo.
- **Caminos:** cada pelea tiene tres finales, que se juntan antes del concierto. Los finales de antes todavía no cambian los diálogos de después.
- **Dificultad:** un test simula las 16 peleas con la fuerza que la banda tendría al llegar. Con magia y ritmo se ganan nueve de cada diez o más, aunque se
  hayan perdido todas las anteriores. Sin magia ni ritmo no se gana a un jefe.
- **Falta, si lo quieres:** figuras de magia para cada elemento, debilidades, fases del jefe final y que la historia recuerde los finales anteriores.

### 27. Elementos, quintos, invocaciones y caguamas (hecha; falta jugarla en un teléfono real)

Donde las fases anteriores dicen otra cosa, vale esta.

- **Elementos:** se asignan al crear o editar la banda. Cada uno tiene tres Vibes (así se llama ahora la magia, y lo que gastan) y un quinto.
- **El quinto:** se llena con el daño recibido. Lleno, el personaje está en estado «Furia», rodeado de su elemento, hasta que lo usa.
- **Jefes:** cada uno tiene una debilidad y su propio quinto: sus cuatro ataques seguidos, que se pueden parar. Se llena al perder la mitad de la vida.
- **Invocar:** solo el Sagrado, una vez por pelea. El jefe vencido baja del cielo con aureola y hace uno de sus cuatro ataques.
- **Huesero:** solo la Tierra, una vez por pelea. Cura 30 % de la vida a los que siguen en pie mientras acomoda un hueso a quien está peor.
- **«Levántate pa'rriba»:** solo el Fuego, en Furia y si alguien cayó, en lugar de usar el quinto. Llega la señora del tarot con sus cartas en una ruleta y el jugador la detiene con un tap. La carta dice con cuánta vida se levantan todos los caídos: La Luna 20 %, La Rueda 50 %, La Estrella 80 %, El Sol 100 %. Cada carta está dos veces en la ruleta y pasa en 65 ms, para que apuntarle al Sol tenga su riesgo. Con el lector de pantalla se detiene sola.
- **El metiche:** en Garaje, Bar y Club, cuando un jefe tiene 30 % de vida o menos y ya actuó 6 veces, llega al azar un pandillero, una señora metiche o un policía curioso («Un metiche está observando la batalla»). En cada turno, el jefe puede pegarle (la mitad de las veces): pierde 35 % de su vida, se llena de furia (pega más fuerte tres rondas) y pelea contra la banda. Si la banda le pega antes, se asusta y se va, y eso gasta el turno. Son fuertes para que convenga correrlos: el pandillero tiene 24 % de la vida del jefe y 80 % de su ataque; la señora, 18 % y 56 %; el policía, 30 % y 64 %. Las magias no lo tocan mientras observa. Solo llega uno por pelea, y para ganar hay que vencerlo también.
- **Golpes:** cada quien pega con su instrumento: los de cuerda como hacha, los pesados desde arriba y el micrófono como látigo (`PixelPlayers.drawBlow`).
- **Caguamas:** quien cae en una pelea falta al concierto, y su instrumento no atrae fans, hasta que le den una. Cuestan 60 $, caben 9 y cada pelea deja dos
  al ganar y una al perder. Si caen los cinco, el líder se levanta solo.
- **Se quitaron** los regalos y hacerse amigos. Las carreras que ya existían cambian sus regalos por dos caguamas (base de datos 11).
- **Pantalla:** porcentajes en lugar de barras, la Furia debajo de las Vibes, y acostado los comandos abajo y los personajes arriba.
- **Efectos:** impactos, uno por elemento, espejo y acercamiento en el parry, y sonidos hechos por código (`core/game/BattleSounds.kt`).
- **Idioma:** se elige en Opciones.
- **Dificultad:** pegar sin ritmo ni Vibes no le gana a un jefe; usando bien los comandos se gana casi siempre. El huesero ayuda a quien no lleva el ritmo: de
  ganar 6 o 7 de cada 10 pasa a cerca de 9. El Moreno bajó de 980 a 900 de vida.
- **Lista cuando:** se oye y se siente bien en un teléfono real.

### 28. El mapa, la calle y los niveles (hecha; falta jugarla en un teléfono real)

- **El mapa es el centro de la carrera.** Al entrar a Carrera se abre el pueblo. Desde sus botones se llega a los conciertos, la tienda, la fuerza de la
  banda, su edición y las demás carreras.
- **Conciertos en el mapa.** Cada concierto tiene su escenario en el barrio de su lugar. Al terminarlo se va a otro punto. La flecha dice dónde sigue la
  gira. Los barrios se abren con estrellas, como antes. Después de cada concierto la banda recupera toda su vida y sus Vibes.
- **NPC.** Los de ! rojo buscan pelea, de 1 a 4 a la vez, y dan experiencia, dinero y a veces un objeto. Son suaves, para subir de nivel. Nadie pelea frente
  a una puerta, un puesto o un escenario. Las carreras sin historia no los tienen.
- **Quesadillas.** Un puesto por barrio devuelve la vida y las Vibes. En la calle lo que se pierde se conserva entre peleas; contra los jefes se empieza al 100 %.
- **Niveles estilo RPG.** Hasta el 20. Cada uno da vida (3.5 %), ataque y poder (3 %) y una Vibe más, y deja como nuevo a quien sube. Una canción completa con
  70 % de aciertos o más también enseña: 20, 30, 40 o 50 según la dificultad, en un concierto o suelta.
- **Peleas.** Entrada animada, pose y tonada de victoria, y regreso al mapa. Cada elemento puede imbuir su arma. Los NPC miden lo mismo que la banda y solo los
  jefes son más grandes. Los datos de la banda están en el panel de acciones.
- **Jefes y tienda.** Los jefes dan dinero y un objeto especial al azar. La tienda es más barata.
- **Bajo.** Es otro instrumento. Por eso todas las canciones se analizan de nuevo una vez.

### 29 a 33. Aprendizaje, habilidades y fans (hechas; falta jugarlas en un teléfono real)

Lo que elegiste:

- Las Vibes las aprende toda la banda a la vez, y el quinto al vencer a Don Iker, al final del Garaje.
- Solo se aprende si se gana. Las carreras empezadas conservan lo que les toca por los jefes que ya vencieron.
- Cada fan ayuda una vez, y se renuevan después de cada concierto. Hay una ayuda nueva por lugar.
- Contra los enemigos del mapa: distraen, pegan primero, entran a la pelea y ahuyentan.
- Los fans se distinguen por la playera de la banda.
- Comando «Habilidades»: tres por instrumento, y cada escenario enseña nuevas.

#### 29. Aprender las Vibes y el quinto

| Al vencer a | Lugar | Cada quien aprende |
| --- | --- | --- |
| (desde el inicio) | | Su primera Vibe |
| El chilaquil | Garaje, concierto 2 | La segunda |
| Don Iker | Garaje, concierto 3 | El quinto |
| El Bryan | Bar, concierto 3 | La tercera |
| El motosimio | Club, concierto 3 | Imbuir su arma |

- Primeras Vibes: Llamarada, Manantial, Muralla, Navajas de aire y Rayo de luz. Así la banda empieza con daño, cura y defensa.
- Cada jefe enseña lo suyo. Perder con uno no impide aprender de los siguientes. Saltarse la pelea tampoco enseña.
- Se aprende por elemento: si cambias el de alguien, sabe lo equivalente del nuevo.
- Antes de aprender el quinto, la furia no se junta ni se muestra. El tarot también espera, porque gasta el quinto. El huesero y las invocaciones siguen igual.
- Al aprender hay un momento propio, con el nombre y lo que hace cada Vibe. En Fuerza se ve lo aprendido y qué jefe enseña lo que falta.
- No se guarda nada nuevo: sale de los jefes vencidos en esa carrera.

#### 30. Revancha

- Un jefe que ganó o que se saltó se queda en el mapa, en el barrio de su lugar, a tamaño de jefe y sin perseguir a nadie. Te acercas y eliges pelear.
- La historia y los conciertos siguen mientras tanto. Ganar da lo que enseña, su premio y su biografía, pero no cambia lo que ya se contó.
- Se puede repetir hasta ganar, empieza al 100 %, y no deja a nadie fuera del concierto. Por eso tampoco da caguamas.

#### 31. Habilidades del instrumento

- «Habilidades» es un comando más de la pelea: Pelear, Habilidades, Vibes y Objetos. Cada instrumento tiene tres, y cambian si cambias de instrumento.
- No gastan Vibes: cada una descansa unas rondas después de usarse. Usan el ataque, no el poder, y van al ritmo como los demás golpes.
- No tienen elemento, salvo con el arma imbuida: entonces también encuentran la debilidad.
- Se aprenden al tocar los tres conciertos de un lugar, aunque se haya perdido contra sus jefes:

| Lugar | Aprenden |
| --- | --- |
| Garaje | Cuerdas, percusión y voz, la 1.ª |
| Bar | Bajos y vientos, la 1.ª; cuerdas, la 2.ª |
| Club | Percusión, voz y bajos, la 2.ª |
| Teatro | Vientos, la 2.ª; cuerdas y percusión, la 3.ª |
| Arena | Voz, bajos y vientos, la 3.ª |
| Festival | Toda la banda las domina: descansan una ronda menos |

| Instrumento | 1.ª (descansa 2 rondas) | 2.ª (3 rondas) | 3.ª (4 rondas) |
| --- | --- | --- | --- |
| Guitarra | Riff demoledor: golpe fuerte a un rival | Palm mute: un rival pega menos | Solo endemoniado: cinco golpes seguidos a un rival |
| Violín | Arco afilado: corte con más críticos | Trémolo: manda a un rival al final de la ronda | Danza macabra: golpea a todos y cura a quien toca |
| Arpa | Lluvia de cuerdas: golpes ligeros a todos | Arrullo: duerme a un rival por un turno | Arpegio celestial: cura a toda la banda |
| Bajo | Slap: golpe que baja la defensa de un rival | Línea firme: la banda recibe menos daño | Frecuencia infernal: golpea a todos y les baja la defensa |
| Acordeón | Fuellazo: golpe que retrasa a un rival | Redova: la banda actúa primero en la ronda siguiente | Zapateado: dos golpes a todos |
| Órgano | Acorde fúnebre: golpe fuerte que baja el ataque | Coral: cura poco a poco a la banda | Tocata infernal: el golpe más fuerte a todos |
| Flauta | Soplo cortante: dos golpes rápidos a un rival | Hipnosis: un rival golpea a otro; si está solo, pierde fuerza | Canto del viento: cura y da Vibes a la banda |
| Trompeta | Trompetazo: golpe que puede aturdir | Toque de ataque: la banda pega más fuerte | Fanfarria: golpea a todos y sube los críticos de la banda |
| Batería | Doble bombo: tres golpes a un rival | Redoble: el siguiente golpe de cada quien es crítico | Blast beat: muchos golpes repartidos entre todos |
| Botes de pintura | Botazo: golpe a un rival y rebote a otro | Escándalo: los rivales atacan a quien toca, que recibe menos daño | Cascarazo: golpea a todos y los aturde un poco |
| Xilófono | Baquetazo: golpe que pega más si el rival ya está debilitado | Campanitas: las habilidades de los demás dejan de descansar | Danza de huesos: seis golpes al azar |
| Micrófono | Grito gutural: golpea a todos y baja su ataque | Coro del público: la banda recupera vida y Vibes | Muro de la muerte: toda la banda golpea junta |

- La 1.ª ataca, la 2.ª apoya o estorba, y la 3.ª es la más fuerte. Así ningún instrumento sale sobrando.
- Los jefes no se duermen, no se aturden ni se confunden: en ellos eso solo baja su ataque un turno.
- Campanitas iba a quitar los males, pero a la banda casi no le caen: por eso ahora deja listas las habilidades de los demás.
- Cada una lleva su efecto y su sonido, con el golpe que ya tiene su instrumento. La evolución del instrumento las hace más fuertes, igual que su ataque.

#### 32. Fans en el mapa

| Ayuda | Desde | Llega más o menos en |
| --- | --- | --- |
| Te reconocen: saludan con el nombre de la banda | 1 fan | Garaje |
| Regalan un objeto | 25 fans | Bar |
| Dan experiencia a toda la banda | 150 fans | Club |
| Distraen a quien te persigue | 150 fans | Club |
| Pegan primero: los rivales empiezan con menos vida | 600 fans | Teatro |
| Entran a la pelea | 2 500 fans | Arena |
| Ahuyentan a enemigos que andan solos | 6 000 fans | Arena y Festival |

- Parte de la gente tranquila del mapa pasa a ser fan: de 1 por barrio al principio a 4 con miles de fans. Los animales no.
- Llevan la playera con el color de la banda y una marca pequeña al pecho. El logo completo no se distingue a ese tamaño. Quien trae ayuda brilla, y deja de brillar al darla.
- Cada fan trae una sola ayuda. Las usadas se guardan, para que salir del mapa no las renueve, y vuelven al terminar un concierto.
- Los regalos son objetos comunes, y rara vez uno especial. La experiencia es menor que la de una pelea en la calle.
- Distraer y ahuyentar no dan experiencia ni dinero.
- Las carreras sin historia solo tienen el saludo: sin peleas, lo demás no sirve.

#### 33. Fans en la pelea, y equilibrio

- El fan que entra mide lo mismo que la banda, se para junto a ella y golpea solo a un rival al azar, desde la primera ronda y una vez en cada una. El juego avisa «¡Un fan ataca por su cuenta!». No se le dan órdenes, no recibe golpes y no quita lugar en el panel.
- Solo en la calle, nunca contra jefes. Ahí ya ayudan con sus gritos, como hoy.
- Los jefes del Garaje y del Bar se ajustan a una banda con menos Vibes, y los tests repiten la historia ganando, y también perdiendo cada pelea que enseña.
- Español e inglés, de pie y en horizontal, y respaldo de lo nuevo.

Orden: 29 y 30 van juntas, porque sin revancha quien pierde se queda sin aprender. Luego 31, que es independiente de los fans, y al final 32 y 33.

### 34 a 36. Conciertos por el pueblo, tienditas y fondos distintos (hechas; falta jugarlas en un teléfono real)

#### 34. Conciertos por todo el lugar

- **Principales, con diamante.** Los tres de cada lugar quedan repartidos por todo su barrio, lejos uno de otro, también cuando se mudan.
- En el modo historia, terminar los tres abre el siguiente lugar, con las estrellas que sean. Sin historia se siguen abriendo con estrellas.
- **Tocadas, con estrella.** Dos por barrio, de una sola canción al azar. Dan experiencia y un objeto según cómo se toque. No dan dinero ni fans, no cuentan
  para avanzar, y al terminar aparece otra en otro lado. Solo en el modo historia.

#### 35. Tienditas y tratos

- Hay una tiendita por barrio. Vende cigarros (3 $), cervezas (8 $) y croquetas (6 $), hasta 9 de cada uno. Nadie pelea frente a ella.
- Si quien te alcanza acepta algo que tienes, eliges entre dárselo o pelear. Si no, la pelea empieza sola, como antes:

| Quién | Qué acepta |
| --- | --- |
| Pandillero y Malandro del barrio | 5 $ o un cigarro |
| Borracho | Una cerveza |
| Mariachi y Reguetonero | 1 $ |
| Perro bravo y Gato arisco | Croquetas |
| Carnicero | Que lo recomiendes a un fan. No cuesta nada, pero hay que tener al menos uno |
| Los demás | Nada: siempre pelean |

- Lo que se da se descuenta. Quien acepta se va un rato, sin dar experiencia ni dinero.
- Pandillero, Borracho, Carnicero, Perro bravo y Gato arisco son nuevos.

#### 36. Fondos que cambian

- Cada lugar conserva su imagen y se ve distinto cada vez: nueve combinaciones de luz y clima en lugar de tres, otro encuadre, y a veces papel picado, focos,
  banderines, faroles o reflectores.
- El Garaje, el Club y el Estadio también salen vistos del otro lado. El Bar, el Teatro y el Festival no, porque tienen letreros que se leerían al revés.
- Un concierto cambia de aspecto después de tocarlo. Las peleas de la calle cambian cada vez, y cada escena de la historia tiene el suyo.

#### El inicio de la historia

- Antes del primer ensayo se cuenta cómo se reunió la banda: cuatro escenas, en el bar, la plaza, el centro y el terreno. Es un borrador para que lo
  reescribas en [historia/1-garaje.md](historia/1-garaje.md#el-inicio-cómo-se-reunió-la-banda). Las carreras que ya empezaron no lo vuelven a ver.

#### Errores corregidos de paso

- Después de cargar los sonidos de las peleas, una canción podía no sonar y decir que no tenía notas: había demasiadas salidas de audio abiertas.
- Con todos los lugares abiertos, el mapa se cerraba al usar TalkBack.
- Si la historia cambiaba de lugar, el fondo se quedaba en el anterior.

### Biografías de los jefes (hecho)

- «Jefes», en el inicio, muestra los catorce en el orden de la historia. Solo se abren los que ya se vencieron alguna vez, con cualquier banda; saltarse la pelea no cuenta.
- Se recuerdan aunque se borre la carrera, y van en el respaldo.

### Por defecto, sin que lo hayas elegido

- Perder no permite repetir la pelea, porque cambia la historia. Nunca cierra los conciertos. La fase 30 agrega la revancha desde el mapa.
- En las peleas la banda siempre se ve en 8 bits, aunque sea la Clásica.
- Los números, los nombres de las Vibes y de los quintos, y el papel de cada una son provisionales.
- Quien cayó puede volver a pelear sin caguama: solo se pierde los conciertos.
- El huesero no levanta a los caídos.

## Riesgos

| Riesgo | Cómo se controla |
| --- | --- |
| La batería deducida de una mezcla densa falla | Fase propia, evaluación con canciones reales y editor para corregir |
| Las capas y los efectos bajan los fotogramas y empeoran el ritmo | Calidades gráficas y medición en cada fase |
| El audio Bluetooth llega tarde | Calibración separada para Bluetooth, como en la base |
| El slider no se siente bien al tacto | Camino continuo primero, probado en el teléfono antes de los otros dos |
| El género falta o está mal escrito en los archivos | Manda lo medido, y el género solo corrige |
| Un mástil translúcido hace ilegibles las notas | Contraste medido en cada lugar, y es la última fase |
| El parry se siente injusto por el retraso del sonido | Usa la calibración, los márgenes se prueban en el teléfono y se puede quitar el ritmo |
| El bucle del tema descuadra el pulso | El reloj cuenta las vueltas, con un test del cambio de una a otra |
| Los caminos de la historia se multiplican | Se juntan antes de cada concierto, y un test revisa el guion |

## Decisiones tomadas por defecto

Se pueden cambiar:

- Nombre visible «Xpider Metal Trve Hero» y paquete `com.jehutyx.apps.trvehero`.
- Metal Hero sigue dentro de XpiderMetal, y sus récords no se importan.
- Sin compras, anuncios ni cuentas. Internet solo para buscar la imagen de la banda.
