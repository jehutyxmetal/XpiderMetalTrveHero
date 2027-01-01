# 4. Teatro

Las claves, los comandos y el formato están en [LEEME.md](LEEME.md).

> Lo escribió Claude y lo aprobaste. **Ya está en el juego.** Si cambias algo aquí, pide que lo pase al juego, que lee `app/src/main/assets/story/es.txt` y `en.txt`.

## El lugar

- **Se abre con:** 22 estrellas. Cada concierto tiene 4 canciones.
- **Lo que se ve:** Un portal con arcos y toldos rojos en el centro de la ciudad, con gente caminando.

| Momento | Clave del fondo | Clima |
| --- | --- | --- |
| Concierto 1 | `THEATER-0` | confeti, de día |
| Concierto 2 | `THEATER-1` | lluvia, luz gris |
| Concierto 3 | `THEATER-2` | niebla, oscuro |

## La historia de este capítulo

| Pregunta | Escribe aquí |
| --- | --- |
| ¿Cómo está la banda al llegar? | Con equipo nuevo, comprado a crédito |
| ¿Qué quiere conseguir aquí? | Que la tomen en serio |
| ¿Quién o qué se lo impide? | El tráfico, los privilegios y las deudas |
| ¿Qué cambia en la banda al salir? | Se vuelve conocida, y descubre que alguien compró todas sus multas |
| ¿Qué recuerda de los capítulos anteriores? | Los papeles amarillos del principio, firmados con una M |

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
| 1 | `uber` | antes | Le hablaron de pedir un viaje por teléfono |
| 2 | `anasofi` | antes | Quiere el camerino |
| 3 | `cobron` | antes | La banda compró su equipo a doce meses |

## Jefe del lugar

Opcional. Si este lugar no tiene jefe, escribe «sin jefe» en la clave y borra lo demás.

| Dato | Escribe aquí |
| --- | --- |
| Clave | `cobron` |
| Nombre que se ve | El cobrón |
| Quién es y qué quiere | Un cobrador implacable que persigue a los deudores a domicilio para entregar notificaciones de pago. |
| Por qué se enfrenta a la banda | La banda compró su equipo a doce meses |
| Figura (número o `nueva`, y cómo se ve) | 82 |
| Tamaño: normal, grande o enorme **(por programar)** |  |
| Dificultad: fácil, media, difícil o brutal | difícil |
| Vida | 595 |
| Ataque | 39 |
| Velocidad | 11 |
| Turnos por ronda | 2 |
| ¿Se puede hacer amigo? Simpatía que necesita | sí, 100 |
| Regalo que más le gusta | `pan`. Pista: «Ni un pan me han ofrecido.» |
| Debilidades **(por programar)** |  |
| Resistencias **(por programar)** |  |
| Qué gana la banda al vencerlo | El regalo `cafe` y el paso al siguiente lugar |

**Ataques.** Ya trae los cuatro, que usa por turnos. Están en su [ficha](LEEME.md#ficha-técnica-de-los-jefes).

## Escenas

### Fichas para el guion

Lo que el juego necesita saber antes de las escenas.

```
capitulo: THEATER-0 | empieza: teatro_entrada
capitulo: THEATER-1 | empieza: teatro_concierto2
capitulo: THEATER-2 | empieza: teatro_concierto3

personaje: uber | nombre: Uber | figura: 81
rival: uber | vida: 595 | ataque: 39 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: demo | cada: 3 | premio: cafe
personaje: anasofi | nombre: Anasofi | figura: 80
rival: anasofi | vida: 595 | ataque: 39 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: demo | cada: 3 | premio: copal
personaje: cobron | nombre: El cobrón | figura: 82
rival: cobron | vida: 595 | ataque: 39 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: pan | cada: 3 | premio: cafe
```

### Antes del concierto 1

```
# teatro_entrada
fondo: THEATER-0
NARRADOR: El teatro del centro. Arcos, toldos rojos y un solo problema: hay que llegar.
uber: ¡Súbanse, súbanse! Los llevo por donde yo me sé.
NARRADOR: Cuatro altos después, {banda} va en sentido contrario y el taxímetro marca una fortuna.
BAJISTA: Mejor nos bajamos aquí. Podemos pedir un viaje por teléfono.
NARRADOR: El taxi frena. Se hace un silencio terrible.
uber: ¿Por te-lé-fo-no? ¿Por APLICACIÓN?
VIENTOS: Pero si usted se llama Uber…
uber: ¡Uber me puso mi madre, treinta años antes que a ellos! ¡Base, base, tenemos un catorce!
GUITARRISTA: El estéreo todavía traga casetes. Y no trae ninguno.
pelea: uber | gana: teatro_gana | amigo: teatro_amigo | pierde: teatro_pierde

# teatro_gana
fondo: THEATER-0
uber: Está bueno. Les cobro la dejada mínima, y porque me cayeron bien.
sigue: teatro_listo

# teatro_amigo
fondo: THEATER-0
NARRADOR: El demo suena en el taxi. Por la radio, toda la base pide que le suba.
uber: ¡Atención, unidades! Hoy todos los viajes terminan en el teatro.
sigue: teatro_listo

# teatro_pierde
fondo: THEATER-0
NARRADOR: La banda llega a pie, cargando el equipo, seguida de veinte taxis que no dejan de pitar.
BATERISTA: Entramos con escolta. Y a tiempo de compás.
sigue: teatro_listo

# teatro_listo
fondo: THEATER-0
LIDER: Un teatro de verdad. Con butacas. La gente se va a sentar a oírnos.
VOCALISTA: Hay que lograr que se levante.
fin
```

### Antes del concierto 2

```
# teatro_concierto2
fondo: THEATER-1
NARRADOR: Segunda función. En el camerino de {banda} hay flores, un espejo con focos y alguien que no es {banda}.
anasofi: O sea, hola. ¿Ustedes son los que cargan las cosas?
BATERISTA: Somos los que tocan.
anasofi: Ay, no. Este camerino me lo prometió mi papi. Yo vine a grabarme, no a oír… eso.
VOCALISTA: La función empieza en diez minutos.
anasofi: ¡Estoy teniendo el peor día de mi vida! Nadie me da nunca nada exclusivo. ¡Ni una canción antes que a los demás!
NARRADOR: Anasofi levanta el teléfono. Son dos peligros: lo que graba y a quién llama.
pelea: anasofi | gana: teatro2_gana | amigo: teatro2_amigo | pierde: teatro2_pierde

# teatro2_gana
fondo: THEATER-1
anasofi: Mi papi dice que no va a venir… que está oyendo el concierto en la fila tres.
sigue: teatro2_listo

# teatro2_amigo
fondo: THEATER-1
anasofi: ¿Un demo que nadie más tiene? O sea… ¿nadie, nadie? Okey. Me caen bien. No lo repitan.
sigue: teatro2_listo

# teatro2_pierde
fondo: THEATER-1
NARRADOR: La banda se viste en el pasillo. La queja de Anasofi ya tiene un millón de vistas, y todas preguntan qué banda es.
VIENTOS: Nos hizo el favor más enojado del mundo.
sigue: teatro2_listo

# teatro2_listo
fondo: THEATER-1
NARRADOR: Se apagan las luces. Por primera vez, el teatro corea el nombre de {banda}.
fin
```

### Antes del concierto 3

```
# teatro_concierto3
fondo: THEATER-2
NARRADOR: El equipo nuevo suena enorme. Lo malo de comprar a doce meses es que pasan doce meses.
cobron: Buenas noches. ¿Se encuentra {banda}? Es la visita ciento catorce.
GUITARRISTA: No está. Salió de gira.
cobron: Están en el escenario. Con su nombre en el cartel. De dos metros.
BAJISTA: Después de esta función le pagamos, se lo juro.
cobron: Todos juran. Nadie invita. Dieciséis años tocando puertas, y ni un pan me han ofrecido.
cobron: Pago inmediato, o me llevo los amplificadores, las luces y el telón.
LIDER: Sin amplificadores no hay función. Hay que negociar.
pelea: cobron | gana: teatro3_gana | amigo: teatro3_amigo | pierde: teatro3_pierde

# teatro3_gana
fondo: THEATER-2
cobron: Queda reestructurada la deuda. En la próxima visita traigo audífonos.
sigue: teatro3_listo

# teatro3_amigo
fondo: THEATER-2
NARRADOR: El cobrón come en silencio. Luego arranca una hoja de la tabla y la dobla en forma de avioncito.
cobron: El sistema perdió su expediente. Qué pena. Pasa muy seguido desde ahorita.
sigue: teatro3_listo

# teatro3_pierde
fondo: THEATER-2
NARRADOR: Se lleva un amplificador y deja un recibo. El teatro tiene tan buena acústica que nadie lo extraña.
VOCALISTA: Yo sí lo extraño.
sigue: teatro3_listo

# teatro3_listo
fondo: THEATER-2
cobron: Un consejo, gratis. Alguien compró todas sus multas amarillas. Todas. Y ese no acepta abonos.
NARRADOR: La firma de los papeles es siempre la misma: una M muy grande.
LIDER: Entonces vamos a tocar donde quepa más gente. A ver si nos cierra a todos.
fin
```

## Pendientes y dudas

- 
