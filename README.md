# Xpider Metal Trve Hero

Juego de ritmo para **Android**, al estilo de Guitar Hero y Rock Band, que se toca con **las canciones de tu propio teléfono**. El
juego escucha cada canción y encuentra sus notas, en el propio teléfono.

Nació de *Metal Hero*, el juego incluido en [XpiderMetal](https://github.com/jehutyxmetal/XpiderMetal).

## Capturas

<table>
<tr>
<td align="center"><img src="docs/capturas/inicio.png" width="190" alt="Inicio"><br><sub>Inicio</sub></td>
<td align="center"><img src="docs/capturas/nivel.png" width="190" alt="Elegir instrumento y nivel"><br><sub>Instrumento y nivel</sub></td>
<td align="center"><img src="docs/capturas/guitarra.png" width="190" alt="Guitarra en vertical"><br><sub>Guitarra</sub></td>
<td align="center"><img src="docs/capturas/editor.png" width="190" alt="Editor de notas"><br><sub>Editor de notas</sub></td>
</tr>
<tr><td align="center" colspan="4"><img src="docs/capturas/bateria.png" width="780" alt="Batería en horizontal"><br><sub>Batería en horizontal</sub></td></tr>
</table>

Las canciones, bandas y portadas de las capturas son inventadas.

## Qué tiene

- **Guitarra y batería**, en cuatro niveles, con notas largas, combos y Furia, que también puede activarse sola, con la barra llena o a la mitad. En vertical y en horizontal.
- **De tres a cinco trastes** en la guitarra, en cualquier nivel. Mover el dedo en una nota larga la hace vibrar y da más puntos.
- **Modo Slider:** en lugar de tocar cada nota, sigue el camino con el dedo. Continuo, por tramos con descansos, o mezclado con notas normales.
- **Experto:** todas las notas que el juego encuentra en la canción, sin quitar ninguna por ser rápida.
- **Blast beats:** las ráfagas de caja se reparten entre los dos pulgares.
- **Carrera:** crea tu banda, dibuja su logo o ponle una imagen, y llévala del garaje al festival. Cada concierto tiene su cartel, con canciones tuyas al
  azar según su género y su dificultad, o las que tú elijas antes de empezar. Puedes tener varias carreras, cada una con su banda.
  Las canciones se preparan en segundo plano mientras usas el juego, que te avisa cuando ya puedes tocar.
- **Tu música, a tu manera:** elige de qué carpetas salen las canciones y, al empezar una carrera, cuánto pueden durar las de los conciertos al azar.
- **Banda en 8 bits:** ponles nombre a sus cinco integrantes y elígelos entre 73 personajes, sus instrumentos y quién es el líder. Los instrumentos evolucionan
  con las estrellas que ganas. En la Furia los rodean los elementos, y el vocalista se transforma en guerrero azteca.
- **El pueblo:** la carrera se vive en un mapa por el que caminas. Ahí están los conciertos principales (con diamante), tocadas de una canción (con estrella),
  las quesadillas que curan y quienes buscan pelea. Con unos pesos, o con lo que vende la tiendita, algunos te dejan pasar. Pelear y tocar bien suben de
  nivel a la banda. Ahí te esperan los jefes que no venciste, para la revancha, y tus fans: con la playera de la banda, saludan, regalan
  objetos, dan experiencia, distraen o ahuyentan enemigos, y hasta entran solos a la pelea.
- **Modo historia:** si lo eliges al crear la banda, hay diálogos antes de cada concierto y peleas por turnos contra 14 jefes. Ataca al ritmo, haz parry para
  contraatacar, usa las habilidades de cada instrumento (36 en total), las Vibes de cada elemento y «El quinto», que se aprenden al avanzar, llama al huesero, levanta a los caídos con la ruleta del tarot o invoca a un jefe ya vencido. Ganar o perder cambia la escena que sigue, y quien
  cae se pierde el concierto hasta que le des una caguama.
- **Lugares con vida:** cada concierto tiene su luz, su clima y sus adornos, que cambian cada vez, con público en 8 bits que baila con la música.
- **Editor de notas:** corrige a mano lo que el juego no haya encontrado bien, y pruébalo al momento.
- **Escenario 2.5D** dibujado por código, en tres calidades y con un interruptor para quitar los movimientos y los destellos.
- **Personajes:** una banda de esqueletos con capa, un gallo que canta al empezar la Furia (se puede quitar), y un héroe y un ajolote que celebran al
  terminar la canción.
- **Calibración** del retraso del sonido, aparte para Bluetooth.
- **Biografías de los jefes:** desde el inicio, las de los que ya hayas vencido alguna vez.
- **Respaldo** en un archivo `.zip`: tus bandas y carreras, récords, jefes vencidos, configuración, ritmos y notas editadas. No lleva la música.
- **Conexión con XpiderMetal:** desde el menú del reproductor, *Jugar en Metal Hero* abre aquí la canción que suena. Hace
  falta XpiderMetal 1.0.127 o posterior.
- En español y en inglés.

## Instalar con Obtainium

Requiere Android 10 o posterior. En [Obtainium](https://github.com/ImranR98/Obtainium) elige **Añadir app** y pega esta dirección:

```
https://github.com/jehutyxmetal/XpiderMetalTrveHero
```

También puedes descargar el APK de [Releases](https://github.com/jehutyxmetal/XpiderMetalTrveHero/releases) e instalarlo.

## Privacidad

Tus canciones y tus resultados no salen del teléfono. Internet se usa solo si buscas una imagen para tu banda: lo que escribes se envía
a [Openverse](https://openverse.org), que da imágenes libres, y nada más. Solo pide permiso para leer tu música.
No tiene anuncios, compras ni cuentas.

## Limitaciones conocidas

- Se ha probado en un emulador, aún no en un teléfono real.
- Las notas se deducen de la mezcla completa, así que algunas no serán exactas. En las pruebas con canciones anotadas por personas,
  el bombo fue lo más fiable y la caja lo que más falla.
- Openverse permite unas diez búsquedas de imágenes al día.
- Los géneros son los que tengan escritos tus archivos: sin ellos, las canciones se eligen solo por su dificultad.
- En blast beats muy rápidos no se encuentran todas las cajas.
- Los toms no tienen carril propio.
- La primera vez que juegas una canción hay que esperar a que se analice, más cuanto más dura. Después se abre al momento.
- Si desinstalas el juego se pierde todo lo que no esté en un respaldo. Al restaurar en otro teléfono, copia antes la música: las canciones se reconocen por su título, artista y duración.

## Compilar

Hace falta un JDK 21 y el SDK de Android.

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

El plan y las decisiones están en [docs/PLAN.md](docs/PLAN.md), y los pasos de cada versión en [docs/PUBLICAR.md](docs/PUBLICAR.md).

## Licencia

[GPL-3.0](LICENSE). Las fuentes [Metal Mania](https://github.com/google/fonts/tree/main/ofl/metalmania) y
[Rajdhani](https://github.com/google/fonts/tree/main/ofl/rajdhani) son de sus autores, con la [SIL Open Font License 1.1](https://openfontlicense.org).
