# 1. Garaje

Las claves, los comandos y el formato están en [LEEME.md](LEEME.md).

> Lo escribió Claude y lo aprobaste, menos [el inicio](#el-inicio-cómo-se-reunió-la-banda), que es un borrador **para que lo reescribas**. **Ya está en el juego.** Si cambias algo aquí, pide que lo pase al juego, que lee `app/src/main/assets/story/es.txt` y `en.txt`.

## El lugar

- **Se abre con:** 0 estrellas. Cada concierto tiene 3 canciones.
- **Lo que se ve:** Un terreno baldío de noche, con bardas de ladrillo, arbustos secos y vecinos platicando. No se ve un garaje cerrado.

| Momento | Clave del fondo | Clima |
| --- | --- | --- |
| Concierto 1 | `GARAGE-0` | luciérnagas, de noche |
| Concierto 2 | `GARAGE-1` | tormenta, luz gris |
| Concierto 3 | `GARAGE-2` | niebla, al amanecer |

## La historia de este capítulo

| Pregunta | Escribe aquí |
| --- | --- |
| ¿Cómo está la banda al llegar? | No existe. Cinco desconocidos encuentran el mismo papel en un poste; lo puso quien lidera, y no lo dice hasta que llegan todos. Así sirve con cualquier líder |
| ¿Qué quiere conseguir aquí? | Dar su primer concierto |
| ¿Quién o qué se lo impide? | El vecino, el perro del terreno y la plática de don Iker |
| ¿Qué cambia en la banda al salir? | Aprende que puede tocar aunque algo salga mal |
| ¿Qué recuerda de los capítulos anteriores? | Nada: aquí empieza todo. Aparece el inspector con su primer papel amarillo |

## Participantes

La banda ya está: `LIDER`, `GUITARRISTA`, `BAJISTA`, `VOCALISTA`, `BATERISTA`, `VIENTOS` y `NARRADOR`. Aquí van los demás.

| Clave | Nombre que se ve | Figura | Cómo es y cómo habla | Notas |
| --- | --- | --- | --- | --- |
| `vecino` | El vecino | 19 | Entra a trabajar a las cinco y no soporta el ruido. Le gustan los demos | primer enemigo; vuelve al final |
| `inspector` | El inspector | 57 | De guayabera. Apunta todo en fojas y pega papeles amarillos. Habla como un trámite. En secreto le gusta la música | sale desde el Garaje; se pelea en el Festival |
|  |  |  |  |  |
|  |  |  |  |  |

## Enemigos

Una ficha por cada uno. Copia la ficha si hay más.

### Enemigo 1

| Dato | Escribe aquí |
| --- | --- |
| Clave | `vecino` |
| Dificultad: fácil, media o difícil | fácil |
| Vida | 230 |
| Ataque | 24 |
| Velocidad | 11 |
| Turnos por ronda | 2 |
| Debilidad |  |
| Resistencias **(por programar)** |  |
| Comandos que usa | `ATACAR`, `ARREMETER` |

## Jefes que aparecen aquí

Claves: `chilaquil`, `motosimio`, `bryan`, `notas`, `kekas`, `vieneviene`, `anasofi`, `uber`, `cobron`, `madre`, `romina`, `iker`, `izquierda`, `moreno`. Quién es cada uno está en [LEEME.md](LEEME.md#ficha-técnica-de-los-jefes).

| Concierto | Clave del jefe | ¿Antes de tocar o después? | Por qué aparece |
| --- | --- | --- | --- |
| 1 | sin jefe |  | Se pelea con `vecino` |
| 2 | `chilaquil` | antes | El terreno es suyo y el ruido lo vuelve loco |
| 3 | `iker` | antes | Está sentado en medio y no deja pasar sin contar su historia |

## Jefe del lugar

Opcional. Si este lugar no tiene jefe, escribe «sin jefe» en la clave y borra lo demás.

| Dato | Escribe aquí |
| --- | --- |
| Clave | `iker` |
| Nombre que se ve | Don Iker |
| Quién es y qué quiere | Se la pasa tomando en la banqueta y te echa pláticas interminables y aburridas que nadie pidió. |
| Por qué se enfrenta a la banda | Está sentado en medio y no deja pasar sin contar su historia |
| Figura (número o `nueva`, y cómo se ve) | 85 |
| Tamaño: normal, grande o enorme **(por programar)** |  |
| Dificultad: fácil, media, difícil o brutal | difícil |
| Vida | 400 |
| Ataque | 32 |
| Velocidad | 11 |
| Turnos por ronda | 2 |
| Debilidad | fuego |
| Resistencias **(por programar)** |  |
| Qué gana la banda al vencerlo | Dos caguamas, poder invocarlo y el paso al siguiente lugar |

**Ataques.** Ya trae los cuatro, que usa por turnos. Están en su [ficha](LEEME.md#ficha-técnica-de-los-jefes).

## Escenas

### Fichas para el guion

Lo que el juego necesita saber antes de las escenas.

```
capitulo: GARAGE-0 | empieza: cartel
capitulo: GARAGE-1 | empieza: garaje_concierto2
capitulo: GARAGE-2 | empieza: garaje_concierto3

personaje: vecino | nombre: El vecino | figura: 19
rival: vecino | vida: 230 | ataque: 24 | velocidad: 11 | turnos: 2
personaje: chilaquil | nombre: El chilaquil | figura: 74
rival: chilaquil | vida: 400 | ataque: 32 | velocidad: 11 | turnos: 2 | cada: 3
personaje: iker | nombre: Don Iker | figura: 85
rival: iker | vida: 400 | ataque: 32 | velocidad: 11 | turnos: 2 | cada: 3
```

### El inicio: cómo se reunió la banda

> **Borrador para que lo reescribas.** Ya se juega así, antes del primer ensayo. Cambia lo que quieras entre las comillas de código y pide que lo pase al
> juego: ahí se copia al español y se traduce al inglés.

Qué pasa ahora, y qué puedes responder para cambiarlo:

| Escena | Dónde | Qué pasa | Preguntas para reescribirla |
| --- | --- | --- | --- |
| `cartel` | Afuera del bar | El bajista y el vocalista encuentran el papel | ¿Cómo se enteran de que se forma una banda? ¿Ya se conocían? |
| `plaza` | La plaza de la iglesia | El baterista y los vientos se ponen a tocar sin conocerse | ¿Qué los une? ¿Quién busca a quién? |
| `portal` | El centro | Al guitarrista lo sacan de una tienda y el papel le cae en la cara | ¿De dónde viene? ¿Qué dejó para entrar? |
| `baldio` | El terreno | Llegan los cinco, el líder confiesa que puso el papel, y eligen el nombre | ¿Por qué se quedan? ¿De dónde sale el nombre? ¿De quién es el garaje? |

Para que siga funcionando:

- La última escena termina con `sigue: ensayo`, que es el primer ensayo y la pelea con el vecino. Las demás terminan con `sigue:` y la que va después.
- El líder puede ser cualquiera de los cinco. Por eso no conviene que `LIDER` invite a otro integrante: podría estar invitándose a sí mismo.
- Los nombres, los personajes y los instrumentos los elige quien juega. Usa `{guitarrista}` o `{banda}`, no digas el instrumento exacto, y evita «él» o «ella».
- Puedes quitar o agregar escenas: cada una necesita su `# nombre` y su `fondo:`. Los fondos están en [LEEME.md](LEEME.md).
- Unas 30 líneas en total se leen en menos de dos minutos, y quien juega puede saltarlas.

```
# cartel
fondo: BAR-0
NARRADOR: Antes de {banda} no había banda. Había un papel pegado en un poste, frente al bar.
NARRADOR: «Se forma banda de metal. No importa si sabes tocar. Importa que no sepas parar. Terreno baldío, hoy a las nueve.»
BAJISTA: No dice quién lo puso. Tampoco pone teléfono.
VOCALISTA: ¡SE FORMA BANDA DE METAL!
NARRADOR: Lo leyó tan fuerte que se apagó la rocola del bar.
BAJISTA: Con esa voz no te hace falta micrófono.
VOCALISTA: Y con esa calma, a ti te hace falta una banda. ¿Vamos?
sigue: plaza

# plaza
fondo: CLUB-0
NARRADOR: Esa tarde, en la plaza, {baterista} lleva el ritmo sobre una banca. La banca ya pidió ayuda.
NARRADOR: Del otro lado de la iglesia, alguien le contesta con una melodía.
BATERISTA: ¿Quién me sigue?
VIENTOS: Yo no te sigo. Yo voy adelante.
NARRADOR: Tocan hasta que las campanas se rinden. En el suelo hay un papel, igual al del bar.
VIENTOS: «Importa que no sepas parar.» Nos están describiendo.
sigue: portal

# portal
fondo: THEATER-0
NARRADOR: A esa hora, en el centro, a {guitarrista} le piden que se vaya de una tienda de instrumentos.
GUITARRISTA: ¡Solo estaba probando el volumen!
NARRADOR: Eso fue hace cuatro horas. Llevaba una sola canción.
NARRADOR: El viento le pega un papel en la cara. Lo lee, sonríe y pregunta por dónde queda el terreno baldío.
sigue: baldio

# baldio
fondo: GARAGE-0
NARRADOR: A las nueve llegan cinco, cada quien por su lado. Nadie se conoce, y todos preguntan quién puso el papel.
LIDER: Fui yo. Me hice como que no sabía, para ver quién venía de verdad.
NARRADOR: Nadie se va. Alguien conecta el primer cable, y suena horrible. Suena perfecto.
BATERISTA: Falta el nombre.
NARRADOR: Discuten once nombres y casi se pelean por tres. Gana el último: {banda}.
GUITARRISTA: ¿Y dónde ensayamos?
LIDER: Ahí enfrente hay un garaje que nadie usa. Ya conseguí la llave.
VIENTOS: ¿Y los vecinos?
LIDER: Ni se van a enterar.
sigue: ensayo
```

### Antes del concierto 1

```
# ensayo
fondo: GARAGE-0
NARRADOR: Primer ensayo de {banda}. Son las once de la noche y el garaje tiembla.
LIDER: ¡Otra vez desde el principio! Y ahora más fuerte.
NARRADOR: Afuera se caen dos macetas.
GUITARRISTA: Eran de la casa de al lado. No cuentan.
NARRADOR: Alguien golpea la cortina del garaje. No lleva el ritmo.
vecino: ¿Saben qué hora es?
VOCALISTA: ¡Hora de {banda}!
vecino: Mañana entro a las cinco. O apagan eso, o lo apago yo.
vecino: En mis tiempos las bandas al menos te regalaban su demo.
BAJISTA: Creo que viene en serio.
pelea: vecino | gana: silencio | pierde: desvelo

# silencio
fondo: GARAGE-0
vecino: Está bien, está bien… Toquen. Pero que se les entienda la letra.
VOCALISTA: Eso no te lo puedo prometer.
LIDER: Si aguantamos esto, aguantamos un concierto.
sigue: manana

# desvelo
fondo: GARAGE-0
vecino: Se acabó. Buenas noches.
NARRADOR: El vecino se lleva el fusible. El garaje queda a oscuras.
LIDER: Mañana conseguimos otro. Y tocamos con la cortina abierta.
sigue: manana

# manana
fondo: GARAGE-0
NARRADOR: Al día siguiente hay gente en la banqueta. Y un señor de guayabera que no aplaude: apunta.
inspector: Ruido sin permiso. Foja uno.
NARRADOR: Pega un papel amarillo en la cortina y se va. {banda} toca de todos modos.
fin
```

### Antes del concierto 2

```
# garaje_concierto2
fondo: GARAGE-1
NARRADOR: Llueve. Se corrió la voz, y hoy vino gente de tres calles más allá.
VIENTOS: ¿Oyen eso? Alguien afina muy grave.
BATERISTA: Eso no afina. Eso gruñe.
NARRADOR: De entre los arbustos sale el dueño del terreno. Nadie sabe quién lo nombró dueño, pero nadie se lo discute.
chilaquil: ¡Grrrr!
VOCALISTA: Es El chilaquil. Dicen que mordió a una patrulla y que la patrulla pidió perdón.
BAJISTA: Mírenle las costillas. Ese perro no ha cenado.
chilaquil: ¡Guau! ¡GUAU!
pelea: chilaquil | gana: garaje2_gana | pierde: garaje2_pierde

# garaje2_gana
fondo: GARAGE-1
NARRADOR: El chilaquil da tres vueltas, se echa y se hace el dormido. Con un ojo abierto.
GUITARRISTA: Lo tomo como un permiso.
sigue: garaje2_listo

# garaje2_pierde
fondo: GARAGE-1
NARRADOR: El chilaquil se lleva un cable y lo entierra donde solo él sabe.
BAJISTA: Tocamos con un cable menos. Nadie va a notar la diferencia.
sigue: garaje2_listo

# garaje2_listo
fondo: GARAGE-1
LIDER: La lluvia no se va a quitar. Nosotros tampoco.
fin
```

### Antes del concierto 3

```
# garaje_concierto3
fondo: GARAGE-2
NARRADOR: Amanece con niebla. En la banqueta hay un señor sentado desde ayer, o desde el jueves.
iker: Siéntense, siéntense. Les voy a contar de cuando yo casi fui famoso.
GUITARRISTA: Don Iker, tocamos en diez minutos.
iker: Entonces es la versión corta. Todo empezó en mil novecientos ochenta y tantos…
NARRADOR: Pasan cuarenta minutos. Casi fue famoso tres veces y todavía no llega a la primera.
iker: Teníamos un demo, ¿eh? En casete. Lo presté y nunca volvió. Ya nadie regala demos.
VOCALISTA: El público nos espera allá, y él está justo en medio.
iker: ¿Cómo que se van? ¡Si no he llegado a lo bueno!
pelea: iker | gana: garaje3_gana | pierde: garaje3_pierde

# garaje3_gana
fondo: GARAGE-2
iker: Bueno… se los cuento luego. De cualquier modo, no me acuerdo del final.
sigue: garaje3_listo

# garaje3_pierde
fondo: GARAGE-2
NARRADOR: Llega el final de la historia. No tenía moraleja. El público se quedó a oírla y aplaudió.
VIENTOS: Ya nos calentó a la gente. Hay que aprovechar.
sigue: garaje3_listo

# garaje3_listo
fondo: GARAGE-2
NARRADOR: En la cortina ya son tres los papeles amarillos.
BAJISTA: El garaje nos va a quedar chico. O nos lo van a cerrar.
LIDER: Entonces hoy nos despedimos como se debe.
fin
```

## Pendientes y dudas

- 
