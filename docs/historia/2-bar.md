# 2. Bar

Las claves, los comandos y el formato están en [LEEME.md](LEEME.md).

> Lo escribió Claude y lo aprobaste. **Ya está en el juego.** Si cambias algo aquí, pide que lo pase al juego, que lee `app/src/main/assets/story/es.txt` y `en.txt`.

## El lugar

- **Se abre con:** 5 estrellas. Cada concierto tiene 3 canciones.
- **Lo que se ve:** La fachada del bar «El Incendio», amarilla y roja, en una calle empedrada de noche.

| Momento | Clave del fondo | Clima |
| --- | --- | --- |
| Concierto 1 | `BAR-0` | brasas en el aire |
| Concierto 2 | `BAR-1` | lluvia, luz gris |
| Concierto 3 | `BAR-2` | confeti, luz roja |

## La historia de este capítulo

| Pregunta | Escribe aquí |
| --- | --- |
| ¿Cómo está la banda al llegar? | Con un poco de fama en su calle |
| ¿Qué quiere conseguir aquí? | Tocar en un lugar con techo y con gente que no la conoce |
| ¿Quién o qué se lo impide? | La calle: el que aparta lugares, el puesto de la entrada y el que cuida el poste |
| ¿Qué cambia en la banda al salir? | El barrio la adopta |
| ¿Qué recuerda de los capítulos anteriores? | Vienen «del garaje», y El inspector los sigue |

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
| 1 | `vieneviene` | antes | Tiene apartado el lugar donde va el equipo |
| 2 | `kekas` | antes | Su puesto tapa la entrada del bar |
| 3 | `bryan` | antes | Sin su permiso no se pasa |

## Jefe del lugar

Opcional. Si este lugar no tiene jefe, escribe «sin jefe» en la clave y borra lo demás.

| Dato | Escribe aquí |
| --- | --- |
| Clave | `bryan` |
| Nombre que se ve | El Bryan |
| Quién es y qué quiere | Un pandillero de las calles mexicanas, ágil y peligroso con su navaja de resorte. |
| Por qué se enfrenta a la banda | Sin su permiso no se pasa |
| Figura (número o `nueva`, y cómo se ve) | 76 |
| Tamaño: normal, grande o enorme **(por programar)** |  |
| Dificultad: fácil, media, difícil o brutal | difícil |
| Vida | 450 |
| Ataque | 34 |
| Velocidad | 11 |
| Turnos por ronda | 2 |
| ¿Se puede hacer amigo? Simpatía que necesita | sí, 100 |
| Regalo que más le gusta | `pan`. Pista: «Mi jefa hacía el mejor pan de la cuadra» |
| Debilidades **(por programar)** |  |
| Resistencias **(por programar)** |  |
| Qué gana la banda al vencerlo | El regalo `vela` y el paso al siguiente lugar |

**Ataques.** Ya trae los cuatro, que usa por turnos. Están en su [ficha](LEEME.md#ficha-técnica-de-los-jefes).

## Escenas

### Fichas para el guion

Lo que el juego necesita saber antes de las escenas.

```
capitulo: BAR-0 | empieza: bar_entrada
capitulo: BAR-1 | empieza: bar_concierto2
capitulo: BAR-2 | empieza: bar_concierto3

personaje: vieneviene | nombre: Viene Viene | figura: 79
rival: vieneviene | vida: 450 | ataque: 34 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: pan | cada: 3 | premio: demo
personaje: kekas | nombre: La kekas | figura: 78
rival: kekas | vida: 450 | ataque: 34 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: demo | cada: 3 | premio: maiz
personaje: bryan | nombre: El Bryan | figura: 76
rival: bryan | vida: 450 | ataque: 34 | velocidad: 11 | turnos: 2 | simpatia: 100 | gusta: pan | cada: 3 | premio: vela
```

### Antes del concierto 1

```
# bar_entrada
fondo: BAR-0
NARRADOR: El bar El Incendio. Se ha quemado dos veces y las dos siguió tocando la banda.
LIDER: Nuestro primer escenario con techo. Hay que bajar el equipo.
vieneviene: ¡Viene, viene, viene! ¡Quiébrele, quiébrele! ¡Aaahí!
GUITARRISTA: Venimos a pie.
vieneviene: Pues este lugar está apartado. Tengo mi cubeta.
BATERISTA: ¿Y dónde ponemos el equipo?
vieneviene: Son cincuenta por adelantado. O algo para la panza, que llevo aquí desde las seis.
NARRADOR: Viene Viene sacude la franela. Truena como un látigo.
pelea: vieneviene | gana: bar_gana | amigo: bar_amigo | pierde: bar_pierde

# bar_gana
fondo: BAR-0
vieneviene: Ya estuvo, ya estuvo. Pásenle. ¡Viene, viene… con cuidado con el escalón!
sigue: bar_listo

# bar_amigo
fondo: BAR-0
vieneviene: Con pan, lo que quieran. Les cuido el equipo. Y a ustedes también.
sigue: bar_listo

# bar_pierde
fondo: BAR-0
NARRADOR: El equipo entra por la puerta de atrás, mojado con agua de cubeta.
VOCALISTA: Huele a calle. Ya sonamos a calle.
sigue: bar_listo

# bar_listo
fondo: BAR-0
NARRADOR: Adentro hay diez mesas. En una, un señor de guayabera pide agua mineral y saca su pluma.
fin
```

### Antes del concierto 2

```
# bar_concierto2
fondo: BAR-1
NARRADOR: Llueve otra vez. Frente al bar hay una lona, un comal y una fila más larga que la del concierto.
VIENTOS: Nuestro público está cenando.
kekas: ¿Van a pedir o nada más van a estorbar?
VOCALISTA: Señora, su puesto tapa la entrada.
kekas: Este puesto estaba aquí antes que el bar, antes que la calle y antes que ustedes.
NARRADOR: Junto al aceite hay una grabadora vieja, con la casetera abierta y vacía.
kekas: Veinte años oyendo la misma estación. Ya ni ganas de echarle sabor.
LIDER: Solo queremos que la gente pase.
kekas: ¡Y yo quiero que no me muevan la fila!
pelea: kekas | gana: bar2_gana | amigo: bar2_amigo | pierde: bar2_pierde

# bar2_gana
fondo: BAR-1
kekas: Bueno, me recorro un metro. ¡Uno! Y la de queso es con queso, no me pregunten.
sigue: bar2_listo

# bar2_amigo
fondo: BAR-1
NARRADOR: La grabadora se traga el demo. Por primera vez en veinte años, el comal lleva otro ritmo.
kekas: ¡Ándenle, que la fila entre bailando! Las quesadillas se venden mejor adentro.
sigue: bar2_listo

# bar2_pierde
fondo: BAR-1
NARRADOR: La fila no se mueve. El dueño del bar abre las ventanas, y el concierto se oye hasta el comal.
BAJISTA: Público parado, sentado y comiendo. No está mal.
sigue: bar2_listo

# bar2_listo
fondo: BAR-1
NARRADOR: Esta noche el bar huele a masa, a lluvia y a cable caliente.
fin
```

### Antes del concierto 3

```
# bar_concierto3
fondo: BAR-2
NARRADOR: Última noche en El Incendio. Entre la banda y la puerta hay alguien recargado en el poste.
bryan: Fiu, fiu. ¿Y ustedes de qué barrio son?
BATERISTA: Del garaje.
bryan: Ese no me lo sé. Aquí, para pasar, se pide permiso. Y el permiso soy yo.
GUITARRISTA: ¿Otro más? ¿En qué ventanilla se piden los permisos en esta ciudad?
NARRADOR: El Bryan abre su navaja. Trae pegado un pedazo de bolillo.
bryan: Estaba cenando. Mi jefa hacía el mejor pan de la cuadra, y este ni a pan llega.
VOCALISTA: Extraña el pan de su mamá. Y trae una navaja. Con calma.
pelea: bryan | gana: bar3_gana | amigo: bar3_amigo | pierde: bar3_pierde

# bar3_gana
fondo: BAR-2
bryan: Tranquilos. Era de las de cortar fruta. Pásenle, yo cuido la puerta.
sigue: bar3_listo

# bar3_amigo
fondo: BAR-2
bryan: Sabe igualito… No estoy llorando, es el humo. Desde hoy, {banda} es del barrio.
sigue: bar3_listo

# bar3_pierde
fondo: BAR-2
NARRADOR: El Bryan se queda con la chamarra de alguien. Le queda mejor.
VIENTOS: Al menos entramos.
sigue: bar3_listo

# bar3_listo
fondo: BAR-2
inspector: Foja doce. Vibración de vasos, sonrisas después de medianoche.
BAJISTA: ¿Y él por qué nunca se ríe?
LIDER: Que apunte. Hoy le damos para llenar el cuaderno.
fin
```

## Pendientes y dudas

- 
