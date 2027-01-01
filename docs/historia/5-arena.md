# 5. Arena

Las claves, los comandos y el formato están en [LEEME.md](LEEME.md).

> Lo escribió Claude y lo aprobaste. **Ya está en el juego.** Si cambias algo aquí, pide que lo pase al juego, que lee `app/src/main/assets/story/es.txt` y `en.txt`.

## El lugar

- **Se abre con:** 32 estrellas. Cada concierto tiene 5 canciones.
- **Lo que se ve:** Un templo gótico iluminado que se refleja en un espejo de agua, de noche.

| Momento | Clave del fondo | Clima |
| --- | --- | --- |
| Concierto 1 | `ARENA-0` | nieve, de noche |
| Concierto 2 | `ARENA-1` | tormenta, luz gris |
| Concierto 3 | `ARENA-2` | brasas, luz roja |

## La historia de este capítulo

| Pregunta | Escribe aquí |
| --- | --- |
| ¿Cómo está la banda al llegar? | Famosa y cansada |
| ¿Qué quiere conseguir aquí? | Seguir siendo la misma |
| ¿Quién o qué se lo impide? | Las redes, la duda y la policía |
| ¿Qué cambia en la banda al salir? | Entiende que casi todos querían ser escuchados, igual que ella |
| ¿Qué recuerda de los capítulos anteriores? | Las macetas del garaje. El inspector se ablanda |

## Participantes

La banda ya está: `LIDER`, `GUITARRISTA`, `BAJISTA`, `VOCALISTA`, `BATERISTA`, `VIENTOS` y `NARRADOR`. Aquí van los demás.

| Clave | Nombre que se ve | Figura | Cómo es y cómo habla | Notas |
| --- | --- | --- | --- | --- |
| `inspector` | El inspector | 57 | De guayabera. Apunta todo en fojas y pega papeles amarillos. Habla como un trámite. En secreto le gusta la música | sale desde el Garaje; se pelea en el Festival |
|  |  |  |  |  |
|  |  |  |  |  |
|  |  |  |  |  |

## Enemigos

Una ficha por cada uno. Copia la ficha si hay más.

### Enemigo 1

| Dato | Escribe aquí |
| --- | --- |
| Clave | sin enemigo: aquí solo hay jefes |
| Dificultad: fácil, media o difícil |  |
| Vida |  |
| Ataque |  |
| Velocidad |  |
| Turnos por ronda |  |
| Simpatía que necesita |  |
| Regalo que más le gusta |  |
| Pista del regalo en el diálogo |  |
| Regalo que deja al final |  |
| Debilidades **(por programar)** |  |
| Resistencias **(por programar)** |  |
| Comandos que usa | `ATACAR`, `ARREMETER` |

## Jefes que aparecen aquí

Claves: `chilaquil`, `motosimio`, `bryan`, `notas`, `kekas`, `vieneviene`, `anasofi`, `uber`, `cobron`, `madre`, `romina`, `iker`, `izquierda`, `moreno`. Quién es cada uno está en [LEEME.md](LEEME.md#ficha-técnica-de-los-jefes).

| Concierto | Clave del jefe | ¿Antes de tocar o después? | Por qué aparece |
| --- | --- | --- | --- |
| 1 | `romina` | antes | Dice que la banda no la saludó |
| 2 | sin jefe |  | Solo diálogo |
| 3 | `izquierda` | antes | Lo manda El Moreno |

## Jefe del lugar

Opcional. Si este lugar no tiene jefe, escribe «sin jefe» en la clave y borra lo demás.

| Dato | Escribe aquí |
| --- | --- |
| Clave | `izquierda` |
| Nombre que se ve | A la izquierda |
| Quién es y qué quiere | El oficial corrupto y prepotente que abusa de su autoridad. Usa su macana, su arma de cargo y su patrulla para extorsionar a cualquiera. |
| Por qué se enfrenta a la banda | Lo manda El Moreno |
| Figura (número o `nueva`, y cómo se ve) | 86 |
| Tamaño: normal, grande o enorme **(por programar)** |  |
| Dificultad: fácil, media, difícil o brutal | difícil |
| Vida | 670 |
| Ataque | 42 |
| Velocidad | 11 |
| Turnos por ronda | 2 |
| ¿Se puede hacer amigo? Simpatía que necesita | sí, 100 |
| Regalo que más le gusta | `pan`. Pista: «Esto se arregla con una mordida. Y no he cenado.» |
| Debilidades **(por programar)** |  |
| Resistencias **(por programar)** |  |
| Qué gana la banda al vencerlo | El regalo `maiz` y el paso al siguiente lugar |

**Ataques.** Ya trae los cuatro, que usa por turnos. Están en su [ficha](LEEME.md#ficha-técnica-de-los-jefes).

## Escenas

### Fichas para el guion

Lo que el juego necesita saber antes de las escenas.

```
capitulo: ARENA-0 | empieza: arena_entrada
capitulo: ARENA-1 | empieza: arena_concierto2
capitulo: ARENA-2 | empieza: arena_concierto3

personaje: romina | nombre: Romina | figura: 84
rival: romina | vida: 670 | ataque: 42 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: demo | cada: 3 | premio: vela
personaje: izquierda | nombre: A la izquierda | figura: 86
rival: izquierda | vida: 670 | ataque: 42 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: pan | cada: 3 | premio: maiz
```

### Antes del concierto 1

```
# arena_entrada
fondo: ARENA-0
NARRADOR: La Arena. Nieva sobre un espejo de agua y un templo que parece hecho para {banda}.
VIENTOS: Aquí ya no se ve dónde termina la gente.
romina: ¡Hola, mi gente hermosa! Aquí, en vivo, con la banda que NO me saludó.
GUITARRISTA: Acabamos de llegar.
romina: ¿Ya oyeron? ¡Me gritó! Mándenme corazones, que estoy temblando.
VOCALISTA: Está transmitiendo todo.
romina: Dicen que soy pura queja. ¡Pues que alguien me dé algo bueno que estrenar! Un demo, algo. Pero no. Nadie piensa en Romina.
romina: ¡Seguidores! ¡Ya saben qué hacer!
pelea: romina | gana: arena_gana | amigo: arena_amigo | pierde: arena_pierde

# arena_gana
fondo: ARENA-0
romina: Me quedé sin pila… ¿Y ahora con quién hablo? ¿Con ustedes? ¿En persona?
BATERISTA: Duele al principio. Luego se quita.
sigue: arena_listo

# arena_amigo
fondo: ARENA-0
romina: ¡Gente, apaguen todo y oigan esto! Bueno, no apaguen. Pero oigan.
NARRADOR: Por una vez, los comentarios dicen todos lo mismo: «otra, otra».
sigue: arena_listo

# arena_pierde
fondo: ARENA-0
NARRADOR: {banda} es tendencia, por malas razones. Las entradas se agotan, por curiosidad.
BAJISTA: Vinieron a vernos caer. Se van a quedar a vernos tocar.
sigue: arena_listo

# arena_listo
fondo: ARENA-0
LIDER: Todo el mundo está mirando. Hay que darles algo que ver.
fin
```

### Antes del concierto 2

```
# arena_concierto2
fondo: ARENA-1
NARRADOR: Truena. El segundo concierto se retrasa por la tormenta y la banda se queda a solas en el escenario vacío.
BATERISTA: ¿Se acuerdan del garaje? Se caían las macetas.
VIENTOS: Ahora se caen los truenos.
BAJISTA: Llevamos meses peleando por tocar. A veces pienso que peleamos más de lo que tocamos.
GUITARRISTA: Cada uno de ellos quería algo. Casi siempre, que alguien lo escuchara.
VOCALISTA: Como nosotros.
NARRADOR: Al fondo, entre las butacas, hay un hombre de guayabera. Hoy no trae pluma.
inspector: No vine a apuntar. Vine a avisar. Mañana mandan al oficial, y él no usa papeles amarillos.
VIENTOS: ¿Por qué nos lo dice?
inspector: Porque llevo cuarenta fojas suyas… y ya me las sé de memoria.
NARRADOR: Se va antes de que se encienda la luz. Afuera, la gente aguanta la lluvia y no se mueve.
LIDER: Si ellos no se van, nosotros tampoco. A tocar.
fin
```

### Antes del concierto 3

```
# arena_concierto3
fondo: ARENA-2
NARRADOR: Última noche en la Arena. Una patrulla se estaciona en medio del escenario. Trae la torreta a tiempo.
izquierda: A ver, a ver. Oríllense a la orilla.
VOCALISTA: Estamos en un escenario.
izquierda: Pues oríllenlo. A ver: permiso, licencia, tarjeta de circulación de los tambores…
GUITARRISTA: ¿Por dónde nos movemos?
izquierda: A la izquierda. No, a la otra izquierda. Eso también es infracción.
izquierda: Pero no soy malo. Esto se arregla con una mordida. Y no he cenado.
BAJISTA: ¿Una mordida… de pan?
NARRADOR: El oficial se queda pensando. Nunca se lo habían ofrecido así. Luego se acuerda de quién lo mandó y saca la macana.
pelea: izquierda | gana: arena3_gana | amigo: arena3_amigo | pierde: arena3_pierde

# arena3_gana
fondo: ARENA-2
izquierda: Aquí no vi nada, no oí nada y nunca vine. ¿Me firman una playera?
sigue: arena3_listo

# arena3_amigo
fondo: ARENA-2
NARRADOR: El oficial da la mordida más honrada de su carrera. Deja migajas en el acta y el acta ya no se lee.
izquierda: Circulen, circulen. Y que sea fuerte.
sigue: arena3_listo

# arena3_pierde
fondo: ARENA-2
NARRADOR: La multa es por todo: por tocar, por no tocar y por preguntar. La paga el público, moneda por moneda.
BATERISTA: Nunca nos habían pagado para pagar.
sigue: arena3_listo

# arena3_listo
fondo: ARENA-2
izquierda: Yo nada más cumplo órdenes. Las da El Moreno. Y a él, el ruido… le da miedo.
NARRADOR: Falta un solo lugar. El más grande. El que nadie se ha atrevido a clausurar.
LIDER: El Festival.
fin
```

## Pendientes y dudas

- 
