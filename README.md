# Xpider Metal Trve Hero

Juego de ritmo para **Android**, al estilo de Guitar Hero y Rock Band, que se toca con **las canciones de tu propio teléfono**. El
juego escucha cada canción y encuentra sus notas, sin internet.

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

- **Guitarra y batería**, en tres niveles, con notas largas, combos y Furia, que también puede activarse sola. En vertical y en horizontal.
- **Blast beats:** las ráfagas de caja se reparten entre los dos pulgares.
- **Carrera:** crea tu banda, dibuja su logo y llévala del garaje al festival. Los conciertos se arman con tus canciones.
- **Editor de notas:** corrige a mano lo que el juego no haya encontrado bien, y pruébalo al momento.
- **Escenario 2.5D** dibujado por código, en tres calidades y con un interruptor para quitar los movimientos y los destellos.
- **Personajes:** una banda de esqueletos con capa, un gallo que canta al empezar la Furia, y un héroe y un ajolote que celebran al
  terminar la canción.
- **Calibración** del retraso del sonido, aparte para Bluetooth.
- **Respaldo** de los ritmos y de tus notas editadas en un archivo `.zip`.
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

La app no tiene permiso de internet: tus canciones y tus resultados no salen del teléfono. Solo pide permiso para leer tu música.
No tiene anuncios, compras ni cuentas.

## Limitaciones conocidas

- Se ha probado en un emulador, aún no en un teléfono real.
- Las notas se deducen de la mezcla completa, así que algunas no serán exactas. En las pruebas con canciones anotadas por personas,
  el bombo fue lo más fiable y la caja lo que más falla.
- En blast beats muy rápidos no se encuentran todas las cajas.
- Los toms no tienen carril propio.
- La primera vez que juegas una canción hay que esperar a que se analice, más cuanto más dura. Después se abre al momento.
- Si desinstalas el juego se pierden los récords y la banda: el respaldo solo lleva los ritmos y las notas editadas.

## Compilar

Hace falta un JDK 21 y el SDK de Android.

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

El plan y las decisiones están en [docs/PLAN.md](docs/PLAN.md), y los pasos de cada versión en [docs/PUBLICAR.md](docs/PUBLICAR.md).

## Licencia

[GPL-3.0](LICENSE). Las fuentes [Doto](https://github.com/oliverlalan/Doto),
[Space Grotesk](https://github.com/floriankarsten/space-grotesk) y [Space Mono](https://github.com/googlefonts/spacemono) son de sus
autores, con la [SIL Open Font License 1.1](https://openfontlicense.org).
