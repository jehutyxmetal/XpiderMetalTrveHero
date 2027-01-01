# 6. Festival

Las claves, los comandos y el formato están en [LEEME.md](LEEME.md).

> Lo escribió Claude y lo aprobaste. **Ya está en el juego.** Si cambias algo aquí, pide que lo pase al juego, que lee `app/src/main/assets/story/es.txt` y `en.txt`.

## El lugar

- **Se abre con:** 43 estrellas. Cada concierto tiene 6 canciones.
- **Lo que se ve:** Un foro al aire libre lleno, con el escenario sobre el agua y pantallas gigantes.

| Momento | Clave del fondo | Clima |
| --- | --- | --- |
| Concierto 1 | `FESTIVAL-0` | confeti, al atardecer |
| Concierto 2 | `FESTIVAL-1` | lluvia, luz gris |
| Concierto 3 | `FESTIVAL-2` | fuegos artificiales, de noche |

## La historia de este capítulo

| Pregunta | Escribe aquí |
| --- | --- |
| ¿Cómo está la banda al llegar? | En lo más alto, con todos sus conocidos entre el público |
| ¿Qué quiere conseguir aquí? | Tocar el concierto que nadie se ha atrevido a clausurar |
| ¿Quién o qué se lo impide? | El inspector y, al final, El Moreno |
| ¿Qué cambia en la banda al salir? | Ya no toca sola: canta toda la gente |
| ¿Qué recuerda de los capítulos anteriores? | Vuelven El vecino, El chilaquil y don Iker, y termina como empezó |

## Participantes

La banda ya está: `LIDER`, `GUITARRISTA`, `BAJISTA`, `VOCALISTA`, `BATERISTA`, `VIENTOS` y `NARRADOR`. Aquí van los demás.

| Clave | Nombre que se ve | Figura | Cómo es y cómo habla | Notas |
| --- | --- | --- | --- | --- |
| `inspector` | El inspector | 57 | De guayabera. Apunta todo en fojas y pega papeles amarillos. Habla como un trámite. En secreto le gusta la música | sale desde el Garaje; se pelea en el Festival |
| `vecino` | El vecino | 19 | El del Garaje. Pidió el día para venir | solo habla |
|  |  |  |  |  |
|  |  |  |  |  |

## Enemigos

Una ficha por cada uno. Copia la ficha si hay más.

### Enemigo 1

| Dato | Escribe aquí |
| --- | --- |
| Clave | `inspector` |
| Dificultad: fácil, media o difícil | media |
| Vida | 440 |
| Ataque | 34 |
| Velocidad | 11 |
| Turnos por ronda | 2 |
| Simpatía que necesita | 100 |
| Regalo que más le gusta | `demo` |
| Pista del regalo en el diálogo | «Ni una copia para mi casa…» |
| Regalo que deja al final | `copal` |
| Debilidades **(por programar)** |  |
| Resistencias **(por programar)** |  |
| Comandos que usa | `ATACAR`, `ARREMETER` |

## Jefes que aparecen aquí

Claves: `chilaquil`, `motosimio`, `bryan`, `notas`, `kekas`, `vieneviene`, `anasofi`, `uber`, `cobron`, `madre`, `romina`, `iker`, `izquierda`, `moreno`. Quién es cada uno está en [LEEME.md](LEEME.md#ficha-técnica-de-los-jefes).

| Concierto | Clave del jefe | ¿Antes de tocar o después? | Por qué aparece |
| --- | --- | --- | --- |
| 1 | sin jefe |  | Solo diálogo |
| 2 | sin jefe |  | Se pelea con `inspector` |
| 3 | `moreno` | después | Una plaza que canta no lo oye a él |

## Jefe final

Aparece después del último concierto del Festival.

| Dato | Escribe aquí |
| --- | --- |
| Clave | `moreno` |
| Nombre que se ve | El Moreno |
| Quién es y qué quiere | Líder político narcisista que odia la música de la banda y hará lo que sea por clausurar su concierto final. |
| Por qué se enfrenta a la banda | Una plaza que canta no lo oye a él |
| Figura (número o `nueva`, y cómo se ve) | 87 |
| Tamaño: normal, grande o enorme **(por programar)** |  |
| Dificultad: fácil, media, difícil o brutal | brutal |
| Vida | 750 |
| Ataque | 44 |
| Velocidad | 11 |
| Turnos por ronda | 2 |
| ¿Se puede hacer amigo? Simpatía que necesita | sí, 100 |
| Regalo que más le gusta | `demo`. Pista: «Ni un demo me ha llegado a la oficina.» |
| Debilidades **(por programar)** |  |
| Resistencias **(por programar)** |  |
| Qué gana la banda al vencerlo | Nadie vuelve a clausurar un concierto |

**Ataques.** Ya trae los cuatro, que usa por turnos. Están en su [ficha](LEEME.md#ficha-técnica-de-los-jefes).

**Fases (por programar).** Si cambia durante la pelea, di cuándo y cómo.

| Fase | Empieza cuando su vida baja a | Qué cambia: figura, poderes, debilidad | Qué dice |
| --- | --- | --- | --- |
| 1 | 100 % |  |  |
| 2 |  |  |  |

## Escenas

### Fichas para el guion

Lo que el juego necesita saber antes de las escenas.

```
capitulo: FESTIVAL-0 | empieza: festival_entrada
capitulo: FESTIVAL-1 | empieza: festival_concierto2
capitulo: FESTIVAL-2 | empieza: festival_concierto3
capitulo: FESTIVAL-2 | empieza: festival_jefe | cuando: despues

personaje: inspector | nombre: El inspector | figura: 57
rival: inspector | vida: 440 | ataque: 34 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: demo | premio: copal
personaje: moreno | nombre: El Moreno | figura: 87
rival: moreno | vida: 750 | ataque: 44 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: demo | cada: 3 | premio: copal
```

### Antes del concierto 1

```
# festival_entrada
fondo: FESTIVAL-0
NARRADOR: El Festival. Un escenario sobre el agua, pantallas gigantes y gente hasta donde alcanza la vista.
VIENTOS: ¿Ese de allá no es el vecino?
vecino: ¡Pedí el día! Traje a mis primos. ¡Y que se les entienda la letra!
NARRADOR: Hay un puesto de quesadillas, un acordeón calentando y alguien grita «viene, viene» a un camión de sonido.
chilaquil: ¡Guau!
BATERISTA: Vinieron todos. Hasta los que nos querían correr.
iker: Yo siempre lo dije. ¿Les conté de cuando los descubrí?
GUITARRISTA: Después del concierto, don Iker. La versión larga.
LIDER: Empezamos con macetas rotas. Miren esto.
fin
```

### Antes del concierto 2

```
# festival_concierto2
fondo: FESTIVAL-1
NARRADOR: Llueve, y la luz se pone gris. El hombre de la guayabera sube al escenario con un rollo entero de papel amarillo.
inspector: Foja cien. Orden de clausura. La firma ya viene puesta.
BAJISTA: Usted nos avisó. Usted ya se sabe las canciones.
inspector: Me sé las canciones y me sé el reglamento. Y solo uno de los dos me paga la renta.
VOCALISTA: ¿Y cuál tararea?
inspector: Cien fojas escribiendo sobre su música, y ni una copia para mi casa… ¡Basta! ¡Procedo!
pelea: inspector | gana: festival2_gana | amigo: festival2_amigo | pierde: festival2_pierde

# festival2_gana
fondo: FESTIVAL-1
inspector: Se me mojó la orden. Una orden mojada no vale. Artículo nueve.
sigue: festival2_listo

# festival2_amigo
fondo: FESTIVAL-1
NARRADOR: El inspector guarda el demo en la guayabera, del lado del corazón. Luego rompe la foja cien.
inspector: Renuncio. ¿Dónde se aplaude?
sigue: festival2_listo

# festival2_pierde
fondo: FESTIVAL-1
NARRADOR: El escenario queda envuelto en papel amarillo. Con las luces de atrás, parece escenografía.
GUITARRISTA: Se ve mejor que antes. No la quiten.
sigue: festival2_listo

# festival2_listo
fondo: FESTIVAL-1
inspector: Mañana viene él. En persona. Nunca lo hace.
LIDER: Entonces mañana tocamos como si fuera la última vez.
fin
```

### Antes del concierto 3

```
# festival_concierto3
fondo: FESTIVAL-2
NARRADOR: Última noche. Entre el público hay un palco con una sola silla. Está ocupada.
moreno: Toquen, toquen. Quiero ver bien lo que voy a cerrar.
BAJISTA: No parece enojado. Parece que nunca ha estado en un concierto.
VIENTOS: Pues que lo recuerde.
LIDER: Por el garaje. Por todos los que vinieron. ¡Somos {banda}!
fin
```

### El jefe final, después del último concierto

```
# festival_jefe
fondo: FESTIVAL-2
NARRADOR: Termina la última canción. El aplauso dura, y dura, y de pronto se va la luz. Queda un solo reflector.
moreno: Conciudadanos. Este ruido queda clausurado. Por su bien. Y por mi tranquilidad.
VOCALISTA: ¿Qué le hicimos?
moreno: Una plaza que canta no me oye a mí. Veinte años de discursos, y nadie ha coreado uno.
moreno: ¿Saben cuántas canciones me han dedicado? Ninguna. Ni un demo me ha llegado a la oficina.
GUITARRISTA: Todo esto… ¿por una canción?
moreno: ¡Todo esto por el ORDEN! ¡Sellos! ¡Fuerza pública! ¡Mi micrófono!
NARRADOR: Detrás de {banda}, alguien del público empieza a marcar el ritmo con las palmas. Luego otro. Luego todos.
LIDER: Una más. La última.
pelea: moreno | gana: final_gana | amigo: final_amigo | pierde: final_pierde

# final_gana
fondo: FESTIVAL-2
NARRADOR: El sello más grande se rompe a la mitad. El Moreno busca su discurso, pero nadie está mirando el papel.
moreno: ¿Y ahora qué hacen?
VOCALISTA: Ahora viene la otra.
NARRADOR: El Moreno se queda de pie en medio de la gente. Sin querer, mueve la cabeza a tiempo.
sigue: final_todos

# final_amigo
fondo: FESTIVAL-2
NARRADOR: El Moreno le da vueltas al casete. Tiene su nombre, escrito a mano.
moreno: No rima con nada, mi nombre… Y aun así lo intentaron.
moreno: Queda sin efecto la clausura. Queda sin efecto todo. ¿Cómo va el coro?
VIENTOS: Es fácil. Es puro grito.
sigue: final_todos

# final_pierde
fondo: FESTIVAL-2
NARRADOR: Los amplificadores se apagan, uno por uno. El Moreno sonríe. Dura tres segundos.
NARRADOR: Porque la gente ya se sabe la letra, y a la gente no se le puede bajar el volumen.
BATERISTA: Están tocando ellos. Nos están tocando a nosotros.
moreno: ¿Y eso… dónde se desconecta?
sigue: final_todos

# final_todos
fondo: FESTIVAL-2
NARRADOR: Esa noche {banda} tocó hasta que salió el sol. Nadie pegó un papel amarillo.
NARRADOR: En una calle cualquiera, otra banda baja la cortina de un garaje. Se caen dos macetas.
vecino: Ahí vamos otra vez…
LIDER: ¡Más fuerte!
fin
```

## Pendientes y dudas

- 
