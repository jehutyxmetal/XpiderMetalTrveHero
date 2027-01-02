# Cómo escribir la historia

Hay un archivo por lugar. Llena lo que quieras, en el orden que quieras: lo vacío se queda pendiente. Cuando un archivo esté listo, dímelo y lo
paso al juego (`app/src/main/assets/story/es.txt`), con su traducción.

| Archivo | Lugar | Clave | Se abre con |
| --- | --- | --- | --- |
| [1-garaje.md](1-garaje.md) | Garaje | `GARAGE` | 0 estrellas |
| [2-bar.md](2-bar.md) | Bar | `BAR` | 5 estrellas |
| [3-club.md](3-club.md) | Club | `CLUB` | 13 estrellas |
| [4-teatro.md](4-teatro.md) | Teatro | `THEATER` | 22 estrellas |
| [5-arena.md](5-arena.md) | Arena | `ARENA` | 32 estrellas |
| [6-festival.md](6-festival.md) | Festival y jefe final | `FESTIVAL` | 43 estrellas |

Lo marcado con **(por programar)** todavía no existe en el juego. Escríbelo igual: me sirve para saber qué hacer.

## Ficha técnica de los jefes

Son catorce, y se llaman como tus archivos. Cada uno trae 14 estados y 4 ataques de 4 tiempos. En el juego, esta ficha se abre antes de pelear con él.

### El chilaquil, cerbero guardian del reino

| Estados | Ataques |
| --- | --- |
| ![Estados de El chilaquil](jefes/chilaquil-estados.gif) | ![Ataques de El chilaquil](jefes/chilaquil-ataques.gif) |

- **Clave:** `chilaquil` · **Figura:** 74 · **Aparece en:** `GARAGE-1`, antes del concierto
- **Quién es:** Un perro callejero que se vuelve loco y ladra cuando la banda toca, atacando sin motivo.
- **Arma:** La rabia
- **Debilidad:** Agua

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Rabia furiosa | Mordida con espuma | chispas |
| 2 | Ladrido ensordecedor | Sónico contra la banda | ondas |
| 3 | Embestida salvaje | Frenesí de garras | tajos |
| 4 | Tornado de mordidas | Remolino de rabia | remolino |

### El motosimio, el señor del ruido

| Estados | Ataques |
| --- | --- |
| ![Estados de El motosimio](jefes/motosimio-estados.gif) | ![Ataques de El motosimio](jefes/motosimio-ataques.gif) |

- **Clave:** `motosimio` · **Figura:** 75 · **Aparece en:** `CLUB-2`, antes del concierto
- **Quién es:** Un motociclista imprudente que siempre ocasiona accidentes, se cruza sin fijarse y ruge su motor.
- **Arma:** Acelerón ruidoso
- **Debilidad:** Tierra

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Acelerón retumbante | Onda sonora de escape | ondas |
| 2 | Embestida contraflujo | Corte de carril suicida | chispas |
| 3 | Caballito descontrolado | Wheelie desbocado | fuego |
| 4 | Torbellino de escape | Dona ruidosa de humo | humo |

### El Bryan, el angel del cielo

| Estados | Ataques |
| --- | --- |
| ![Estados de El Bryan](jefes/bryan-estados.gif) | ![Ataques de El Bryan](jefes/bryan-ataques.gif) |

- **Clave:** `bryan` · **Figura:** 76 · **Aparece en:** `BAR-2`, antes del concierto
- **Quién es:** Un pandillero de las calles mexicanas, ágil y peligroso con su navaja de resorte.
- **Arma:** Navaja de bolsillo
- **Debilidad:** Sagrado

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Filo del barrio | Navajazo rápido | tajos |
| 2 | Corte en cruz | Doble tajo cruzado | tajos |
| 3 | Silbido y embestida | Llamado de barrio | humo |
| 4 | Tornado de navajas | Remolino de acero | remolino |

### Don notas, el musico orinico

| Estados | Ataques |
| --- | --- |
| ![Estados de Don notas](jefes/notas-estados.gif) | ![Ataques de Don notas](jefes/notas-ataques.gif) |

- **Clave:** `notas` · **Figura:** 77 · **Aparece en:** `CLUB-1`, antes del concierto
- **Quién es:** Un carismático y feroz músico de banda grupera, con botas picudas y sombrero.
- **Arma:** Su acordeón amplificado
- **Debilidad:** Aire

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Acordeonazo trueno | Onda sónica de fuelle | ondas |
| 2 | Embestida grupera | Huapango destructor | chispas |
| 3 | Rugido de tigre | Fuelle salvaje de notas | ondas |
| 4 | Torbellino de notas | Remolino musical | remolino |

### La kekas, señora de la masa

| Estados | Ataques |
| --- | --- |
| ![Estados de La kekas](jefes/kekas-estados.gif) | ![Ataques de La kekas](jefes/kekas-ataques.gif) |

- **Clave:** `kekas` · **Figura:** 78 · **Aparece en:** `BAR-1`, antes del concierto
- **Quién es:** Una señora de carácter firme que vende quesadillas en la calle. Defiende su puesto con comal de hierro y aceite hirviendo.
- **Arma:** Comal y aceite
- **Debilidad:** Agua

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Comalazo de hierro | Golpe contundente | chispas |
| 2 | Lluvia de aceite hirviendo | Fritura abrasiva | fuego |
| 3 | Vaporazo de la olla | Estallido de vapor | humo |
| 4 | Tornado de antojitos | Torbellino del comal | fuego |

### Viene Viene, guardian cuatro ruedas

| Estados | Ataques |
| --- | --- |
| ![Estados de Viene Viene](jefes/vieneviene-estados.gif) | ![Ataques de Viene Viene](jefes/vieneviene-ataques.gif) |

- **Clave:** `vieneviene` · **Figura:** 79 · **Aparece en:** `BAR-0`, antes del concierto
- **Quién es:** Un chavo que aparta lugares y ayuda a salir a los carros en la calle. Usa su trapo rojo como señalador y arma mortal.
- **Arma:** Trapo, franela y cubeta
- **Debilidad:** Aire

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Franelazo maestro | Látigo de trapo sónico | tajos |
| 2 | ¡Viene, viene! | Estampida de tráfico | chispas |
| 3 | Cubetazo de agua sucia | Ráfaga de calle | agua |
| 4 | Remolino de franela | Ciclón apartalugares | remolino |

### Anasofi, derrochadora positiva proloquesea

| Estados | Ataques |
| --- | --- |
| ![Estados de Anasofi](jefes/anasofi-estados.gif) | ![Ataques de Anasofi](jefes/anasofi-ataques.gif) |

- **Clave:** `anasofi` · **Figura:** 80 · **Aparece en:** `THEATER-1`, antes del concierto
- **Quién es:** Una chica de la alta sociedad que se queja de todo, graba historias y arma berrinches. Su papá influyente la saca de cualquier bronca.
- **Arma:** Smartphone y papá empresario
- **Debilidad:** Tierra

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | ¡Papá, sácame de aquí! | Invocación paterna | billetes |
| 2 | Berrinche viral | Historia de queja en redes | agua |
| 3 | ¿Sabes quién es mi papá? | Abuso de influencias | chispas |
| 4 | Tarjetazo VIP | Avalancha de privilegios | billetes |

### Uber, vigilante antiplataformas

| Estados | Ataques |
| --- | --- |
| ![Estados de Uber](jefes/uber-estados.gif) | ![Ataques de Uber](jefes/uber-ataques.gif) |

- **Clave:** `uber` · **Figura:** 81 · **Aparece en:** `THEATER-0`, antes del concierto
- **Quién es:** Chofer de taxi muy colérico que siempre se pasa los altos y rebasa a lo loco. Cuando hay bronca, llama por radio a todos sus cuates.
- **Arma:** Radio CB, cruceta y flota de taxis
- **Debilidad:** Agua

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Llamado a la base | ¡Paro de taxistas! | humo |
| 2 | Cerrón mortal | Rebase imprudente | chispas |
| 3 | Palazo de cruceta | Herramienta del sindicato | chispas |
| 4 | Bocinazo retumbante | Claxon ensordecedor | ondas |

### El cobrón, señor del crédito sin fin

| Estados | Ataques |
| --- | --- |
| ![Estados de El cobrón](jefes/cobron-estados.gif) | ![Ataques de El cobrón](jefes/cobron-ataques.gif) |

- **Clave:** `cobron` · **Figura:** 82 · **Aparece en:** `THEATER-2`, antes del concierto
- **Quién es:** Un cobrador implacable que persigue a los deudores a domicilio para entregar notificaciones de pago.
- **Arma:** Avisos de pago y tabla portapapeles
- **Debilidad:** Fuego

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Tormenta de avisos | Lluvia de requerimientos | papeles |
| 2 | Embestida en motito | Cobranza motorizada | chispas |
| 3 | Embargo inmediato | Reposesión de bienes | humo |
| 4 | Recargo moratorio | Intereses acumulados | billetes |

### La madre, guardiana de la fe pristina

| Estados | Ataques |
| --- | --- |
| ![Estados de La madre](jefes/madre-estados.gif) | ![Ataques de La madre](jefes/madre-ataques.gif) |

- **Clave:** `madre` · **Figura:** 83 · **Aparece en:** `CLUB-0`, antes del concierto
- **Quién es:** Una monja devota que se horroriza con la música estruendosa de la banda y la trata como perdición. Busca purificar a los músicos.
- **Arma:** Rezos, rosario y agua bendita
- **Debilidad:** Fuego

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Rezos exorcistas | Oración de purificación | luz |
| 2 | Agua bendita purificadora | Lluvia consagrada | agua |
| 3 | Clamor celestial | Coro de campanas | ondas |
| 4 | Expulsión de pecadores | Santuario sagrado | luz |

### Romina, la carisma viviente

| Estados | Ataques |
| --- | --- |
| ![Estados de Romina](jefes/romina-estados.gif) | ![Ataques de Romina](jefes/romina-ataques.gif) |

- **Clave:** `romina` · **Figura:** 84 · **Aparece en:** `ARENA-0`, antes del concierto
- **Quién es:** Según ella es famosa, y si algo no le parece se queja en vivo con sus fans. Desata campañas de cancelación y hordas de seguidores.
- **Arma:** Celular y legión de seguidores
- **Debilidad:** Tierra

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Funa masiva | Campaña de cancelación | rayos |
| 2 | ¡Ataquen, mis seguidores! | Horda de fans | fuego |
| 3 | Flash de aro de luz | Ceguera digital | luz |
| 4 | Directo de reclamos | Tormenta de quejas | remolino |

### Don Iker, cosechador del destino

| Estados | Ataques |
| --- | --- |
| ![Estados de Don Iker](jefes/iker-estados.gif) | ![Ataques de Don Iker](jefes/iker-ataques.gif) |

- **Clave:** `iker` · **Figura:** 85 · **Aparece en:** `GARAGE-2`, antes del concierto
- **Quién es:** Se la pasa tomando en la banqueta y te echa pláticas interminables y aburridas que nadie pidió.
- **Arma:** Su caguama bien fría y plática pesada
- **Debilidad:** Fuego

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Plática interminable | Aburrimiento mortal | papeles |
| 2 | Chorro de espuma | Caguamazo frío | agua |
| 3 | El filósofo de banqueta | Abrazo de compadre | humo |
| 4 | Remolino etílico | Tornado de caguamas | remolino |

### A la izquierda, cazaaguinaldos

| Estados | Ataques |
| --- | --- |
| ![Estados de A la izquierda](jefes/izquierda-estados.gif) | ![Ataques de A la izquierda](jefes/izquierda-ataques.gif) |

- **Clave:** `izquierda` · **Figura:** 86 · **Aparece en:** `ARENA-2`, antes del concierto
- **Quién es:** El oficial corrupto y prepotente que abusa de su autoridad. Usa su macana, su arma de cargo y su patrulla para extorsionar a cualquiera.
- **Arma:** Macana, pistola y patrulla
- **Debilidad:** Sagrado

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Macanazo represivo | Tunda de autoridad | chispas |
| 2 | Disparo de cargo | Fuego disuasivo | fuego |
| 3 | Embestida de patrulla | Ronda descontrolada | humo |
| 4 | La mordida / Multa total | Abuso de poder | papeles |

### El Moreno, el creado de paz

| Estados | Ataques |
| --- | --- |
| ![Estados de El Moreno](jefes/moreno-estados.gif) | ![Ataques de El Moreno](jefes/moreno-ataques.gif) |

- **Clave:** `moreno` · **Figura:** 87 · **Aparece en:** `FESTIVAL-2`, después del concierto
- **Quién es:** Líder político narcisista que odia la música de la banda y hará lo que sea por clausurar su concierto final.
- **Arma:** Política, clausuras y fuerza pública
- **Debilidad:** Aire

| # | Ataque final | Qué es | Efecto especial |
| --- | --- | --- | --- |
| 1 | Clausura municipal | Sellos de clausura | papeles |
| 2 | Desvío de recursos | Avalancha de corrupción | billetes |
| 3 | Fuerza pública | Desalojo del concierto | rayos |
| 4 | Discurso demagógico | Ondas de propaganda | ondas |

## La historia

La escribió Claude y la aprobaste. Ya está en el juego, en español y en inglés.

**De qué trata.** La banda solo quiere tocar. En cada lugar alguien se lo impide, y casi siempre es alguien que quería ser escuchado. Mientras la banda crece,
un inspector de guayabera junta papeles amarillos en su contra. Detrás está El Moreno, que no soporta que una plaza cante y no lo oiga a él.

| Lugar | Concierto 1 | Concierto 2 | Concierto 3 |
| --- | --- | --- | --- |
| [Garaje](1-garaje.md) | El vecino | El chilaquil | Don Iker |
| [Bar](2-bar.md) | Viene Viene | La kekas | El Bryan |
| [Club](3-club.md) | La madre | Don notas | El motosimio |
| [Teatro](4-teatro.md) | Uber | Anasofi | El cobrón |
| [Arena](5-arena.md) | Romina | solo diálogo | A la izquierda |
| [Festival](6-festival.md) | solo diálogo | El inspector | solo diálogo, y al terminar **El Moreno** |

- **Cada pelea** tiene dos finales. Ganar o perder cambia la escena que sigue, y luego se juntan antes del concierto.
- **Quien cae** en una pelea se pierde el concierto, hasta que le den una caguama.
- **Cada capítulo** sale antes de su concierto, siempre en orden. El siguiente espera a que se toque el anterior. Quien se adelanta a otro concierto ve primero lo que le falta.
- **El final** sale después del último concierto del Festival: `capitulo: FESTIVAL-2 | empieza: festival_jefe | cuando: despues`.

## Claves de la banda

El jugador elige quiénes son y cómo se llaman, así que en el guion se usa su puesto.

| Clave | Quién es | Para nombrarlo en un diálogo | Elemento al empezar |
| --- | --- | --- | --- |
| `LIDER` | El que el jugador eligió como líder; puede ser cualquiera de los cinco | `{lider}` | el de su puesto |
| `GUITARRISTA` | Guitarra, violín o arpa | `{guitarrista}` | Fuego |
| `BAJISTA` | Bajo, acordeón u órgano | `{bajista}` | Agua |
| `VOCALISTA` | Micrófono | `{vocalista}` | Sagrado |
| `BATERISTA` | Batería, tambores o xilófono | `{baterista}` | Tierra |
| `VIENTOS` | Flauta o trompeta | `{vientos}` | Aire |
| `NARRADOR` | Nadie: cuenta lo que pasa | — | — |

El jugador puede darle a cada quien otro elemento al crear o editar la banda, así que no lo des por hecho en los diálogos.

`{banda}` es el nombre de la banda. Como el líder también tiene un puesto, evita que `LIDER` y otro integrante se hablen entre ellos como
si fueran siempre personas distintas: pueden ser la misma.

## Claves de los demás personajes

Cada uno lleva una clave corta, en minúsculas y sin espacios (`vecino`, `dueno_bar`). Sirve para todo: hablar, pelear y nombrarlo con
`{vecino}`. La misma clave vale en todos los archivos, así que un personaje puede volver más adelante.

## Claves de los jefes

Quién es cada uno está en la [ficha técnica](#ficha-técnica-de-los-jefes), al principio. Escribe en «Aparece en» (o en la tabla del archivo de cada lugar)
el momento de cada uno, con la clave del concierto: `GARAGE-0` es antes del primer concierto del Garaje, `BAR-2` antes del tercero del Bar. Luego usa su
clave en el guion: para que hable (`chilaquil: …`), para pelear (`pelea: chilaquil | …`) y para nombrarlo (`{chilaquil}`). Un jefe puede aparecer
más de una vez, y puedes dejar fuera a los que no quieras.

**Ataques finales.** El jefe se prepara en un turno, y se ve cuál viene. En el siguiente golpea a toda la banda. El aviso da tiempo de protegerse con Tierra, o de calmarlo con la Bendición del Sagrado. Usa los cuatro por turnos, en orden, y todos pegan igual de fuerte.

Sus líneas para el guion, con números de ejemplo. Sus ataques ya vienen con la figura, así que no llevan `final`:

```
personaje: chilaquil | nombre: El chilaquil | figura: 74
rival: chilaquil | vida: 400 | ataque: 32 | velocidad: 11 | turnos: 2 | cada: 3
```

`cada: 3` quiere decir que se prepara cada tres turnos suyos. Un enemigo que no es jefe también puede tener un ataque final: `final: su nombre`.

**El quinto de los jefes.** Cuando a un jefe le pegan mucho, entra en Furia y suelta sus cuatro ataques seguidos contra toda la banda. Cada uno se puede parar.

## Comandos

| Clave | Quién | Qué hace |
| --- | --- | --- |
| `PELEAR` | Banda | Un golpe a un enemigo, con su instrumento. Sin costo |
| `VIBES` | Banda | Una de las tres de su elemento. Gasta Vibes, que vuelven poco a poco |
| `QUINTO` | Banda | Se llena con el daño recibido. Lleno, el personaje está en Furia y puede usarlo una vez |
| `INVOCAR` | Banda, solo Sagrado | Una vez por pelea llama a un jefe ya vencido y elige uno de sus cuatro ataques |
| `HUESERO` | Banda, solo Tierra | Una vez por pelea, el huesero cura a todos los que siguen en pie |
| `LEVÁNTATE PA'RRIBA` | Banda, solo Fuego | En Furia, en lugar del quinto: la ruleta del tarot levanta a los caídos con 20, 50, 80 o 100 % de vida |
| `PUBLICO` | Banda | Una vez por pelea, los fans curan a todos. Desde 10 fans |
| `ATACAR` | Enemigo | Un golpe a uno de la banda |
| `ARREMETER` | Enemigo | Un golpe más débil a toda la banda |
| `FINAL` | Jefe | Su ataque final: se prepara un turno y golpea a todos en el siguiente |
| `QUINTO` | Jefe | Sus cuatro ataques finales seguidos, si le pegaron mucho |
| `PODER` | Jefe | Otros poderes, con nombre propio **(por programar)** |

## Vibes y quintos

| Elemento | Sus tres Vibes | Su quinto |
| --- | --- | --- |
| Fuego | Llamarada, Brasas, Sangre ardiente | Erupción total |
| Agua | Manantial, Lluvia serena, Oleada | Diluvio negro |
| Tierra | Muralla, Raíces, Temblor | Derrumbe de la sierra |
| Aire | Ventarrón, Navajas de aire, Segundo aliento | Huracán de púas |
| Sagrado | Velación, Rayo de luz, Bendición | Juicio del quinto sol |

## Caguamas

Quien cae en una pelea no toca en los conciertos hasta que le den una caguama, y sí puede volver a pelear. Se compran en la tienda por 60 $ y caben 9. Cada pelea
deja dos si se gana y una si se pierde. La banda empieza con dos. Si caen los cinco, quien la lidera se levanta solo, para que siempre se pueda tocar.

## Números de referencia

- La banda empieza con una vida de 50 a 75 cada uno, un ataque de 8 a 14 y una velocidad de 7 a 14.
- El vecino, primer enemigo: vida 230, ataque 24, velocidad 11 y 2 turnos por ronda.
- La banda se hace más fuerte con sus estrellas, sus instrumentos y las peleas. Estos números mantienen la dificultad pareja en todos los
  lugares, para un enemigo solo, con velocidad 11 y 2 turnos. Salen de peleas simuladas:

| Lugar | Enemigo: vida | Enemigo: ataque | Jefe: vida | Jefe: ataque |
| --- | --- | --- | --- | --- |
| Garaje | 230 | 24 | 400 | 32 |
| Bar | 265 | 26 | 500 | 38 |
| Club | 310 | 28 | 600 | 43 |
| Teatro | 350 | 30 | 720 | 49 |
| Arena | 395 | 32 | 850 | 55 |
| Festival | 440 | 34 | 900 | 60 |

- Contra un enemigo así, pegar sin ritmo ni Vibes gana una de cada cuatro. Contra un jefe no alcanza: hay que usar las Vibes, y ayuda el ritmo.
- Si no sabes qué números poner, llena solo la casilla de **dificultad** y yo los calculo. Si van dos o tres enemigos juntos, también.

## Debilidades

Cada jefe tiene una: recibe la mitad más de daño con las Vibes, el quinto o la invocación de ese elemento. En la pelea sale su icono junto al nombre. Es la de su
ficha, al principio. Las resistencias quedan **(por programar)**.

## Estados

Los 14 de tus hojas salen en la ficha. En la pelea, un jefe se ve con miedo cuando van a pegarle, golpeado al recibir, con furia al atacar, confuso cuando el
aire lo retrasa, triste con la Bendición, cansado con poca vida, emocionado y eufórico al ganar y dormido al caer. Son solo dibujo. Para usar uno como efecto
de un poder **(por programar)**, escribe qué le hace a quien lo tiene y cuánto dura. Por ejemplo: `dormido`: pierde dos turnos.

## El formato de las escenas

```
# nombre_de_la_escena
fondo: BAR-0
NARRADOR: Lo que se cuenta.
LIDER: Lo que dice el líder de {banda}.
dueno_bar: Lo que contesta.
pelea: dueno_bar | gana: escena_a | pierde: escena_c
```

- Cada línea es una persona y lo que dice. Mejor corta: dos o tres renglones del teléfono.
- Una escena termina con `pelea`, con `sigue: otra_escena` o con `fin`, que abre el concierto.
- `fondo` es el concierto cuyo paisaje se ve. Cada lugar tiene tres, con otra luz y otro clima.
- En una pelea caben hasta tres enemigos: `pelea: uno, dos | …`.
- Perder nunca cierra los conciertos: lleva a otro diálogo.
- Los nombres de escena no se repiten entre archivos. Empiézalos con el lugar: `bar_entrada`, `bar_gana`.

## Figuras

El número va en la ficha del personaje. «Completas» quiere decir que tus plantillas traen sus poses de pelea.

| Número | Figura | Poses |
| --- | --- | --- |
| 1 | Cholo clásico | completas |
| 2 | Gorra de lado | completas |
| 3 | Chamarra de cuero | completas |
| 4 | Sudadera gigante | completas |
| 5 | Chaleco y bandana | completas |
| 6 | Grafitero | completas |
| 7 | Franela abierta | completas |
| 8 | Camiseta y cadena | completas |
| 9 | Cholo de la vieja escuela | completas |
| 10 | Encapuchado | completas |
| 11 | Sombrero de periódico | completas |
| 12 | Sombrero de paja | completas |
| 13 | Chaleco reflejante | completas |
| 14 | Camisa de mezclilla | completas |
| 15 | Mandil de herramientas | completas |
| 16 | Camiseta y bandana | completas |
| 17 | Gorra y mezclilla | completas |
| 18 | Faja de carga | completas |
| 19 | Toalla al cuello | completas |
| 20 | Maestro de obra | completas |
| 21 | Taquero | completas |
| 22 | Mecánico | completas |
| 23 | Cartero | completas |
| 24 | Enfermera | completas |
| 25 | Barrendero | completas |
| 26 | Vendedora de tamales | completas |
| 27 | Policía | completas |
| 28 | Bombero | completas |
| 29 | Repartidor | completas |
| 30 | Panadero | completas |
| 31 | Xoloitzcuintle | completas |
| 32 | Chihuahueño | completas |
| 33 | Firulais | completas |
| 34 | Perro de rancho | completas |
| 35 | Cachorro de barrio | completas |
| 36 | Gato naranja | completas |
| 37 | Gato negro | completas |
| 38 | Gato blanco | completas |
| 39 | Gato calicó | completas |
| 40 | Gato siamés | completas |
| 41 | Gato gris | completas |
| 42 | Gato carey | completas |
| 43 | Gato tuxedo | completas |
| 44 | Gato de azotea | completas |
| 45 | Gato callejero | completas |
| 46 | Tortuga | completas |
| 47 | Héroe | completas |
| 48 | Gallo | completas |
| 49 | Ajolote | completas |
| 50 | Pelirrojo | solo tocando; las de pelea se hacen por código |
| 51 | Rubio | solo tocando; las de pelea se hacen por código |
| 52 | Cara pintada | solo tocando; las de pelea se hacen por código |
| 53 | Vikingo | solo tocando; las de pelea se hacen por código |
| 54 | Campesino | completas, con 13 estados |
| 55 | Vaquero | completas, con 13 estados |
| 56 | Charro | completas, con 13 estados |
| 57 | Señor de guayabera | completas, con 13 estados |
| 58 | Taquero de pueblo | completas, con 13 estados |
| 59 | Obrero | completas, con 13 estados |
| 60 | Mariachi | completas, con 13 estados |
| 61 | Panadero de pueblo | completas, con 13 estados |
| 62 | Joven urbano | completas, con 13 estados |
| 63 | Abuelo | completas, con 13 estados |
| 64 | Campesina | completas, con 13 estados |
| 65 | Adelita | completas, con 13 estados |
| 66 | Vendedora | completas, con 13 estados |
| 67 | Abuela | completas, con 13 estados |
| 68 | Tehuana | completas, con 13 estados |
| 69 | Joven urbana | completas, con 13 estados |
| 70 | Cocinera | completas, con 13 estados |
| 71 | Artesana | completas, con 13 estados |
| 72 | Estudiante | completas, con 13 estados |
| 73 | China poblana | completas, con 13 estados |

Si necesitas a alguien que no está, describe cómo es en su ficha y pon `figura: nueva`.
