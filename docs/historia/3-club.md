# 3. Club

Las claves, los comandos y el formato están en [LEEME.md](LEEME.md).

> Lo escribió Claude y lo aprobaste. **Ya está en el juego.** Si cambias algo aquí, pide que lo pase al juego, que lee `app/src/main/assets/story/es.txt` y `en.txt`.

## El lugar

- **Se abre con:** 13 estrellas. Cada concierto tiene 4 canciones.
- **Lo que se ve:** Una plaza de día con una iglesia roja, una cruz de piedra y árboles enormes.

| Momento | Clave del fondo | Clima |
| --- | --- | --- |
| Concierto 1 | `CLUB-0` | hojas, de día |
| Concierto 2 | `CLUB-1` | confeti, al atardecer |
| Concierto 3 | `CLUB-2` | luciérnagas, oscuro |

## La historia de este capítulo

| Pregunta | Escribe aquí |
| --- | --- |
| ¿Cómo está la banda al llegar? | Ya llena bares |
| ¿Qué quiere conseguir aquí? | Ganarse una plaza donde ya había otras músicas y otras costumbres |
| ¿Quién o qué se lo impide? | Una iglesia, un músico de toda la vida y una moto |
| ¿Qué cambia en la banda al salir? | Aprende a compartir el lugar |
| ¿Qué recuerda de los capítulos anteriores? | El vecino, en una broma. Los papeles ya dicen «reincidentes» |

## Participantes

La banda ya está: `LIDER`, `GUITARRISTA`, `BAJISTA`, `VOCALISTA`, `BATERISTA`, `VIENTOS` y `NARRADOR`. Aquí van los demás.

| Clave | Nombre que se ve | Figura | Cómo es y cómo habla | Notas |
| --- | --- | --- | --- | --- |
|  |  |  |  |  |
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
| 1 | `madre` | antes | La iglesia está pared con pared y el ruido la espanta |
| 2 | `notas` | antes | Toca en esa plaza desde 1987 |
| 3 | `motosimio` | antes | Nadie puede sonar más fuerte que su escape |

## Jefe del lugar

Opcional. Si este lugar no tiene jefe, escribe «sin jefe» en la clave y borra lo demás.

| Dato | Escribe aquí |
| --- | --- |
| Clave | `motosimio` |
| Nombre que se ve | El motosimio |
| Quién es y qué quiere | Un motociclista imprudente que siempre ocasiona accidentes, se cruza sin fijarse y ruge su motor. |
| Por qué se enfrenta a la banda | Nadie puede sonar más fuerte que su escape |
| Figura (número o `nueva`, y cómo se ve) | 75 |
| Tamaño: normal, grande o enorme **(por programar)** |  |
| Dificultad: fácil, media, difícil o brutal | difícil |
| Vida | 525 |
| Ataque | 36 |
| Velocidad | 11 |
| Turnos por ronda | 2 |
| ¿Se puede hacer amigo? Simpatía que necesita | sí, 100 |
| Regalo que más le gusta | `pan`. Pista: «No he parado ni por un pan.» |
| Debilidades **(por programar)** |  |
| Resistencias **(por programar)** |  |
| Qué gana la banda al vencerlo | El regalo `cafe` y el paso al siguiente lugar |

**Ataques.** Ya trae los cuatro, que usa por turnos. Están en su [ficha](LEEME.md#ficha-técnica-de-los-jefes).

## Escenas

### Fichas para el guion

Lo que el juego necesita saber antes de las escenas.

```
capitulo: CLUB-0 | empieza: club_entrada
capitulo: CLUB-1 | empieza: club_concierto2
capitulo: CLUB-2 | empieza: club_concierto3

personaje: madre | nombre: La madre | figura: 83
rival: madre | vida: 525 | ataque: 36 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: pan | cada: 3 | premio: vela
personaje: notas | nombre: Don notas | figura: 77
rival: notas | vida: 525 | ataque: 36 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: demo | cada: 3 | premio: copal
personaje: motosimio | nombre: El motosimio | figura: 75
rival: motosimio | vida: 525 | ataque: 36 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: pan | cada: 3 | premio: cafe
```

### Antes del concierto 1

```
# club_entrada
fondo: CLUB-0
NARRADOR: El club está en una plaza, pared con pared con una iglesia roja. Es mediodía y la prueba de sonido ya despertó a las palomas.
madre: ¡Jesús, María y José! ¿Qué es ese estruendo?
VOCALISTA: La prueba de sonido, madre.
madre: ¡Las ventanas tiemblan! ¡Los santos me miran feo!
BATERISTA: Bajito no nos sale.
madre: Yo cierro los ojos y solo pido una cosa: que alguien llegue con pan para los niños, y no con escándalo.
LIDER: No venimos a faltarle al respeto a nadie.
madre: Entonces no les va a doler una purificadita.
pelea: madre | gana: club_gana | amigo: club_amigo | pierde: club_pierde

# club_gana
fondo: CLUB-0
madre: No se les sale nada… Será que no traían nada malo. Toquen, pero a la hora de misa, ni una nota.
sigue: club_listo

# club_amigo
fondo: CLUB-0
madre: Los niños ya están comiendo. Dicen que si pueden ir a oírlos. Y yo… voy a cuidarlos.
sigue: club_listo

# club_pierde
fondo: CLUB-0
NARRADOR: La banda sale empapada de agua bendita. El equipo saca chispas, pero chispas bonitas.
GUITARRISTA: Nunca había sonado tan limpio.
sigue: club_listo

# club_listo
fondo: CLUB-0
NARRADOR: Suenan las campanas. La banda espera a que terminen y entra justo en la última.
fin
```

### Antes del concierto 2

```
# club_concierto2
fondo: CLUB-1
NARRADOR: Atardece. En el kiosco ya hay un músico, con sombrero y con un letrero: «Plaza ocupada desde 1987».
notas: ¡Ajúa! Esta plaza tiene dueño, y el dueño tiene acordeón.
VIENTOS: Qué bien suena. Lástima que nos quiera correr.
notas: Ustedes gritan. Yo hago llorar. ¿Cuándo han hecho llorar a alguien?
GUITARRISTA: Nuestro vecino lloraba.
notas: Treinta años tocando, y los jóvenes ni me dejan una grabación de lo que hacen. ¡Pues que hable la música!
pelea: notas | gana: club2_gana | amigo: club2_amigo | pierde: club2_pierde

# club2_gana
fondo: CLUB-1
notas: Me ganaron en volumen. En sentimiento lo dejamos en empate.
sigue: club2_listo

# club2_amigo
fondo: CLUB-1
notas: A ver este demo… Aquí, en medio, falta un acordeón. ¿Me prestan el segundo coro?
VOCALISTA: Le prestamos hasta el tercero.
sigue: club2_listo

# club2_pierde
fondo: CLUB-1
NARRADOR: Don notas toca tres más, con la plaza entera cantando. Luego señala a la banda y le cede el público.
notas: Se los dejo calientito. No me lo enfríen.
sigue: club2_listo

# club2_listo
fondo: CLUB-1
NARRADOR: Del otro lado de la plaza, el señor de guayabera mueve el pie. Se da cuenta y lo detiene.
fin
```

### Antes del concierto 3

```
# club_concierto3
fondo: CLUB-2
NARRADOR: Última noche en el club. Un escape ruge en la plaza y no se va. Da vueltas.
motosimio: ¡BRRRUM! ¿Quién suena más fuerte que yo?
BATERISTA: Nosotros, pero con pausas.
motosimio: ¡Nadie le gana a mi escape! ¡Le quité el silenciador, el filtro y los frenos!
BAJISTA: ¿Los frenos?
motosimio: ¡Hacían ruido del aburrido! Llevo dando vueltas desde ayer. No he parado ni por un pan.
LIDER: Hay gente cruzando la plaza. Hay que pararlo ya.
pelea: motosimio | gana: club3_gana | amigo: club3_amigo | pierde: club3_pierde

# club3_gana
fondo: CLUB-2
NARRADOR: La moto se apaga con un pujido. La plaza entera oye el silencio y le aplaude.
motosimio: Nunca me habían aplaudido… y fue por callarme.
sigue: club3_listo

# club3_amigo
fondo: CLUB-2
motosimio: ¿Y si acelero en el coro? Una vez. Afinado. Lo prometo, con la boca llena.
sigue: club3_listo

# club3_pierde
fondo: CLUB-2
NARRADOR: El motosimio se va en una rueda, feliz, con medio puesto de globos enganchado.
VIENTOS: Cruzó en rojo. Con globos.
sigue: club3_listo

# club3_listo
fondo: CLUB-2
NARRADOR: En la puerta del club hay un sobre: una invitación del teatro del centro. Y, debajo, un papel amarillo.
GUITARRISTA: Ya no dice «ruido». Dice «reincidentes».
VOCALISTA: Suena a nombre de disco.
fin
```

## Pendientes y dudas

- 
