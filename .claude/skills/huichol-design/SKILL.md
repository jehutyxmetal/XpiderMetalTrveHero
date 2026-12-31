---
name: huichol-design
description: Aplica el sistema de diseño visual inspirado en el arte Huichol (Wixárika) fusionado con estética Rock/Metal neón (estilo Xpider Trve Hero) para crear interfaces web, textos, botones, toggles, checkboxes, radio buttons, inputs, sliders, modales y fondos procedurales.
---

# Skill: Diseño UI Huichol (Wixárika) x Rock/Metal

## Cuándo usar esta skill

Usa esta skill siempre que el usuario pida diseñar, estilizar o construir componentes de interfaz (páginas, menús, botones, formularios, modales, toggles, checkboxes, radio buttons, inputs de texto, sliders, tarjetas o HUD) con temática huichol, wixárika, arte mexicano neón, o bajo la identidad visual de **Xpider Trve Hero**.

---

## 1. Filosofía Estética

* **Concepto:** Cosmogonía y arte tradicional **Wixárika (Huichol)** (chaquira brillante, estambre sagrado, *Ojo de Dios / Tsikuri*, simetría geométrica radial y telarañas sagradas) fusionado con la energía eléctrica de un juego de ritmo estilo **Rock Band / Metal**.
* **Regla de Contraste:** Todos los colores neón de la chaquira deben descansar sobre un fondo **Negro Obsidiana** (`#07040A`) profundo para simular cera de Campeche con cuentas de cristal iluminadas.

---

## 2. Paleta de Colores (Design Tokens)

| Token / Rol | Hex / Valor | Uso Principal |
| :--- | :--- | :--- |
| `--bg-obsidian` | `#07040A` | Fondo principal de pantalla. |
| `--bg-panel` | `rgba(11, 6, 18, 0.88)` | Fondo de tarjetas, modales y menús (`backdrop-filter: blur(10px)`). |
| `--turquesa` | `#00F0FF` | Acento primario, Opciones, brillos neón, estados activos/focus. |
| `--peyote` | `#FF007F` | Acento secundario, subtítulos, alertas, degradados de energía. |
| `--solar` | `#FFD700` | Textos de jerarquía alta, Tienda, estrellas, bordes punteados. |
| `--cempasuchil` | `#FF6600` | Créditos, acentos cálidos, degradados de fuego. |
| `--carmesi` | `#E60026` | Acción destructiva/volver, Gira Mundial, botón cerrar, error. |
| `--cobalto` | `#0044FF` | Sombras profundas, degradados fríos, traste azul. |
| `--verde-nota` | `#00E676` | Acción primaria/confirmar (`JUGAR`), traste verde, éxito/ON. |

---

## 3. Tipografía y Tratamiento de Textos

### Fuentes (Google Fonts)

```html
<link href="https://fonts.googleapis.com/css2?family=Cinzel+Decorative:wght@700;900&family=Metal+Mania&family=Rajdhani:wght@600;700&display=swap" rel="stylesheet">
```

* **Display / Títulos (`h1`, `h2`, `h3`):** `'Metal Mania', 'Cinzel Decorative', cursive`. Siempre en `uppercase`, `letter-spacing: 0.06em`, `line-height: 0.95`.
* **UI / Cuerpo / Controles:** `'Rajdhani', sans-serif` (pesos `600`, `700`).

### Reglas de Degradado en Títulos (Yarn Glow)

* **Cálido (Primario):** `linear-gradient(180deg, #FFD700 0%, #FF6600 40%, #FF007F 75%, #00F0FF 100%)` con `filter: drop-shadow(0 0 12px rgba(255, 0, 127, 0.7))`.
* **Frío (Secundario):** `linear-gradient(180deg, #00F0FF 0%, #0044FF 55%, #FF007F 100%)` con `filter: drop-shadow(0 0 15px rgba(0, 240, 255, 0.7))`.
* **Subtítulos / Badges:** Color `#00F0FF` o `#FFD700`, `font-size: 11px - 14px`, `font-weight: 700`, `letter-spacing: 0.25em` a `0.45em`.

---

## 4. Componentes Comunes de UI

### A. Contenedores y Modales (`chaquira-frame`)

Usa un marco oscuro translúcido con borde animado diagonal que simula cuentas de chaquira:

```css
.chaquira-frame {
    position: relative;
    background: rgba(11, 6, 18, 0.88);
    backdrop-filter: blur(10px);
    border: 3px solid transparent;
    border-radius: 16px;
    background-clip: padding-box;
    box-shadow: 0 0 25px rgba(0, 240, 255, 0.2), inset 0 0 20px rgba(255, 0, 127, 0.15);
}
.chaquira-frame::before {
    content: '';
    position: absolute;
    inset: -4px;
    z-index: -1;
    border-radius: 20px;
    background: repeating-linear-gradient(
        45deg,
        #00F0FF 0px, #00F0FF 6px,
        #FF007F 6px, #FF007F 12px,
        #FFD700 12px, #FFD700 18px,
        #FF6600 18px, #FF6600 24px,
        #0044FF 24px, #0044FF 30px,
        #E60026 30px, #E60026 36px
    );
    background-size: 200% 200%;
    animation: chaquiraFlow 8s linear infinite;
}
@keyframes chaquiraFlow {
    0% { background-position: 0% 50%; }
    100% { background-position: 100% 50%; }
}
```

* **Borde Secundario:** `2px dashed rgba(255, 215, 0, 0.5)` para tarjetas internas.

### B. Botones de Menú (`menu-btn`)

* **Silueta:** Paralelogramo dinámico con `clip-path: polygon(16px 0, 100% 0, calc(100% - 16px) 100%, 0 100%);`
* **Gema de Traste (`fret-gem`):** Círculo de `24px x 24px` a la izquierda con borde blanco `2px`, brillo especular ovalado y `box-shadow` del color semántico (`--btn-color`).
* **Hover:** `transform: translateX(12px) scale(1.03)` + resplandor neón y cambio de color en el texto.

### C. Botones Secundarios y Píldoras

* **Píldora (HUD):** `border-radius: 9999px`, fondo `rgba(0,0,0,0.75)`, borde `2px solid #FFD700` (o `#00F0FF`). En hover se invierte el fondo y el texto pasa a `#07040A`.
* **Botón Cerrar (`✕`):** Círculo `36px x 36px`, fondo `rgba(230, 0, 38, 0.2)`, borde `1px solid #E60026`. En hover: fondo sólido `#E60026`.

### D. Toggles / Switches (`huichol-toggle`)

* **Estilo Switch (ON/OFF):**
  * **Track:** Píldora `54px x 28px`, fondo `#0d0614`, borde `2px solid #4b5563` en OFF; en ON: borde `#00F0FF` con `box-shadow: 0 0 12px rgba(0, 240, 255, 0.6)`.
  * **Thumb:** Cuenta de chaquira circular de `20px x 20px` con borde blanco `2px`. En OFF: `#E60026` o gris a la izquierda; en ON: `#00E676` desplazado a la derecha con glow.
* **Estilo Botón Toggle (Segmentado):** Botón con borde punteado o sólido en estado inactivo (`rgba(255,255,255,0.05)`) que al activarse adopta el fondo translúcido de su color neón (`rgba(255,215,0,0.2)`), borde sólido `#FFD700` y brillo exterior.

```css
.huichol-toggle {
    appearance: none;
    width: 54px;
    height: 28px;
    background: #0d0614;
    border: 2px solid #4b5563;
    border-radius: 9999px;
    position: relative;
    cursor: pointer;
    transition: all 0.25s ease;
}
.huichol-toggle::before {
    content: '';
    position: absolute;
    top: 2px; left: 2px;
    width: 20px; height: 20px;
    border-radius: 50%;
    background: #E60026;
    border: 2px solid #fff;
    transition: transform 0.25s ease, background 0.25s ease;
}
.huichol-toggle:checked {
    border-color: #00F0FF;
    box-shadow: 0 0 12px rgba(0, 240, 255, 0.55);
}
.huichol-toggle:checked::before {
    transform: translateX(26px);
    background: #00E676;
    box-shadow: 0 0 10px #00E676;
}
```

### E. Checkboxes (`huichol-checkbox`)

* **Concepto:** Rombo o cuadrado de chaquira (`22px x 22px`) inspirado en el **Ojo de Dios (Tsikuri)**.
* **Inactivo:** Fondo `#0d0614`, borde `2px solid rgba(255, 215, 0, 0.5)`, `border-radius: 4px` (o `transform: rotate(45deg)` para estilo rombo sagrado).
* **Activo (`:checked`):** Fondo `#00E676` (o `#FF007F`), borde `#FFFFFF`, `box-shadow: 0 0 12px rgba(0, 230, 118, 0.7)` y marca de verificación `✓` en `#07040A` en negrita.

```css
.huichol-checkbox {
    appearance: none;
    width: 22px;
    height: 22px;
    background: #0d0614;
    border: 2px solid rgba(255, 215, 0, 0.6);
    border-radius: 4px;
    display: grid;
    place-content: center;
    cursor: pointer;
    transition: all 0.2s ease;
}
.huichol-checkbox::before {
    content: '✓';
    color: #07040A;
    font-weight: 900;
    font-size: 14px;
    transform: scale(0);
    transition: transform 0.15s ease;
}
.huichol-checkbox:checked {
    background: #00E676;
    border-color: #FFFFFF;
    box-shadow: 0 0 12px rgba(0, 230, 118, 0.7);
}
.huichol-checkbox:checked::before {
    transform: scale(1);
}
```

### F. Radio Buttons (`huichol-radio`)

* **Concepto:** Cuentas concéntricas de chaquira o mini **gema de traste**.
* **Inactivo:** Círculo de `22px x 22px`, fondo `#0d0614`, borde `2px solid rgba(0, 240, 255, 0.5)`.
* **Activo (`:checked`):** Borde `#FFFFFF`, resplandor exterior `#00F0FF`, y punto interior de `10px x 10px` en `#FFD700` o `#FF007F` (simulando el centro de un mandala).

```css
.huichol-radio {
    appearance: none;
    width: 22px;
    height: 22px;
    border-radius: 50%;
    background: #0d0614;
    border: 2px solid rgba(0, 240, 255, 0.6);
    display: grid;
    place-content: center;
    cursor: pointer;
    transition: all 0.2s ease;
}
.huichol-radio::before {
    content: '';
    width: 10px;
    height: 10px;
    border-radius: 50%;
    background: #FFD700;
    box-shadow: 0 0 8px #FFD700;
    transform: scale(0);
    transition: transform 0.15s ease;
}
.huichol-radio:checked {
    border-color: #FFFFFF;
    box-shadow: 0 0 12px rgba(0, 240, 255, 0.8);
}
.huichol-radio:checked::before {
    transform: scale(1);
}
```

### G. Input Text (`huichol-input`)

* **Concepto:** Campo de texto de obsidiana con borde sagrado reactivo al foco.
* **Base:** Fondo `rgba(7, 4, 10, 0.9)`, texto `#FFFFFF` en `'Rajdhani'`, `font-weight: 600`, `border: 2px solid rgba(255, 215, 0, 0.35)`, `border-radius: 10px`, `padding: 10px 14px`.
* **Placeholder:** `rgba(209, 213, 219, 0.45)`.
* **Focus (`:focus`):** `outline: none`, `border-color: #00F0FF`, `box-shadow: 0 0 15px rgba(0, 240, 255, 0.4), inset 0 0 8px rgba(255, 0, 127, 0.2)`.
* **Error / Inválido:** `border-color: #E60026` con `box-shadow: 0 0 12px rgba(230, 0, 38, 0.5)`.

```css
.huichol-input {
    width: 100%;
    background: rgba(7, 4, 10, 0.9);
    color: #FFFFFF;
    font-family: 'Rajdhani', sans-serif;
    font-weight: 600;
    font-size: 16px;
    padding: 10px 14px;
    border: 2px solid rgba(255, 215, 0, 0.35);
    border-radius: 10px;
    transition: all 0.2s ease;
}
.huichol-input::placeholder {
    color: rgba(209, 213, 219, 0.45);
}
.huichol-input:focus {
    outline: none;
    border-color: #00F0FF;
    box-shadow: 0 0 15px rgba(0, 240, 255, 0.4), inset 0 0 8px rgba(255, 0, 127, 0.2);
}
```

### H. Sliders (`huichol-slider`)

* **Track:** Altura `8px`, `border-radius: 99px`, `background: linear-gradient(90deg, #0044FF, #00F0FF, #FFD700, #FF007F);`
* **Thumb:** Círculo `22px x 22px`, fondo `#FFFFFF`, borde `3px solid #FF007F`, `box-shadow: 0 0 12px #00F0FF`.

### I. Modales y Overlays

* **Backdrop:** `rgba(5, 2, 10, 0.82)` + `backdrop-filter: blur(8px)`.
* **Encabezado:** Título en `Metal Mania` del color semántico + subtítulo en mayúsculas `12px` + borde inferior semitransparente + botón `✕`.
* **Listas interactivas:** Filas con `rgba(255,255,255,0.05)` y borde sutil que se ilumina en hover.

---

## 5. Fondo Procedural

Cuando se diseñe una pantalla completa, incluir:

1. Fondo base `#07040A` con viñeta radial oscura (`radial-gradient(circle, transparent 30%, rgba(7,4,10,0.85) 85%, #07040a 100%)`).
2. Telaraña sagrada de 16 radios y anillos concéntricos rotando suavemente.
3. Rombos concéntricos estilo *Ojo de Dios (Tsikuri)* en colores neón.
4. Partículas brillantes simulando chaquira flotante.

---

## 6. Instrucciones de Ejecución para la IA

1. **Un solo archivo:** Si se solicita código HTML/CSS/JS, entrégalo en un único archivo autocontenido usando Tailwind CDN o CSS embebido.
2. **Coherencia semántica:** Asigna los colores de los trastes de Rock Band de forma consistente (Verde = Jugar/Confirmar/ON, Rojo = Volver/Gira/Error, Amarillo = Tienda/Calibrar/Punteado, Azul/Turquesa = Opciones/Focus/Perfil, Naranja = Créditos/Extras).
3. **Accesibilidad:** Garantiza alto contraste usando siempre texto blanco (`#FFFFFF`) o gris muy claro (`#D1D5DB`) sobre fondos obsidiana.