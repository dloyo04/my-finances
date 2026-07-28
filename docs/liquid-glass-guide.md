# Guía de Liquid Glass (`io.github.kyant0:backdrop`)

Cómo usar la librería `backdrop` para construir nuestro sistema de vidrio propio
(`:core:ui-glass`). Destilado de los tutoriales oficiales
(https://kyant.gitbook.io/backdrop) y verificado contra nuestro código. Esta es
la fuente de verdad: si algo acá contradice al código, el código está mal.

> Nuestro glass es un sistema **propio** montado sobre `backdrop`. El diseño en
> HTML no puede replicar vidrio real; estas reglas vienen de la librería, no del
> mockup.

---

## Modelo mental

El efecto vidrio son tres piezas:

1. **Un backdrop** (`LayerBackdrop`): una copia del contenido que está *detrás*
   del vidrio. Se captura con `Modifier.layerBackdrop(backdrop)` sobre el
   contenido de fondo.
2. **`Modifier.drawBackdrop(...)`**: dibuja ese backdrop en primer plano con
   efectos (blur, lens, etc.) recortado a una `shape`.
3. **`onDrawSurface`**: un overlay translúcido en el mismo draw pass, para
   legibilidad.

```kotlin
val backdrop = rememberLayerBackdrop {
    drawRect(backgroundColor) // fondo OPACO primero (ver Regla 5)
    drawContent()
}

Content(Modifier.layerBackdrop(backdrop)) // el contenido de fondo

Box(
    Modifier.drawBackdrop(
        backdrop = backdrop,
        shape = { CircleShape },
        effects = {
            vibrancy()
            blur(4f.dp.toPx())
            lens(16f.dp.toPx(), 32f.dp.toPx())
        },
        onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) },
    )
)
```

---

## Las reglas de oro

### 1. Orden de efectos: **color filter ⇒ blur ⇒ lens**

No es opcional. El orden altera el resultado. `vibrancy()`/`colorControls()`
van primero, después `blur`, y `lens` al final.

### 2. Siempre `dp.toPx()`, nunca píxeles crudos

Los efectos toman **píxeles**. Pasar un literal (`blur(20f)`) hace el efecto
dependiente de densidad: en pantallas de alta densidad queda diminuto y no se
lee como vidrio. Todos los tutoriales usan `<n>.dp.toPx()`.

### 3. Blur liviano; el **lens** es el que hace el vidrio

El tutorial usa `blur(4.dp)`. Un blur pesado convierte el fondo en papilla
uniforme y el `lens` no tiene bordes nítidos para refractar → deja de leerse
como vidrio. El brillo del efecto viene del `lens`, no del blur.

### 4. `lens` exige `CornerBasedShape` y tiene límites

- La `shape` debe ser `CornerBasedShape` (`RoundedCornerShape`, `CircleShape`).
- `refractionHeight` ∈ `[0, shape.minCornerRadius]`. Si se pasa, hay
  discontinuidades en las esquinas (aceptable, pero a tener en cuenta).
- `refractionAmount` ∈ `[0, size.minDimension]`.
- Solo Android 13+. Firma:
  `lens(refractionHeight, refractionAmount = height, depthEffect = false, chromaticAberration = false)`.

### 5. El backdrop necesita un fondo **opaco**

Si solo capturás contenido con zonas transparentes, el vidrio muestrea píxeles
transparentes y el efecto sale roto. Dibujá un fondo opaco primero:

```kotlin
rememberLayerBackdrop {
    drawRect(backgroundColor)
    drawContent()
}
```

### 6. `onDrawSurface` para legibilidad — balance belleza/lectura

El overlay (`drawRect(Color.White.copy(alpha = 0.5f))`) va dentro de
`drawBackdrop`, no como un `.background()` aparte. Subí el alpha si el texto no
se lee; bajalo si querés más transparencia.

### 7. Vidrio tintado: `BlendMode.Hue` + tinte

Para un vidrio de color (ej. botón de acción), no pintes un fill saturado
encima. Usá el hue del backdrop:

```kotlin
onDrawSurface = {
    val tint = Color(0xFF0088FF)
    drawRect(tint, blendMode = BlendMode.Hue) // adapta el hue del fondo
    drawRect(tint.copy(alpha = 0.75f))
}
```

### 8. Transformaciones: usá `layerBlock`, no `graphicsLayer`

Para animar escala/rotación del vidrio (ej. "press to scale"), poné la
transformación en el parámetro `layerBlock` de `drawBackdrop`. Si usás
`Modifier.graphicsLayer`, **el backdrop escala también** y queda desalineado.

```kotlin
drawBackdrop(
    ...,
    layerBlock = {
        val scale = lerp(1f, maxScale, progress)
        scaleX = scale
        scaleY = scale
    },
)
```

### 9. Vidrio sobre vidrio: `exportedBackdrop`

Un vidrio dentro de otro vidrio (ej. botón dentro de un bottom sheet de vidrio)
que use el mismo `LayerBackdrop` con `layerBackdrop` crea un **loop** →
`SIGSEGV`. La solución es `exportedBackdrop`: el sheet exporta su resultado como
backdrop del botón, sin redibujar contenido.

```kotlin
val sheetBackdrop = rememberLayerBackdrop()
Column(Modifier.drawBackdrop(backdrop = base, exportedBackdrop = sheetBackdrop, ...)) {
    Box(Modifier.drawBackdrop(backdrop = sheetBackdrop, ...)) // botón sobre el sheet
}
```

### 10. Combinar backdrops: `rememberCombinedBackdrop`

Cuando un elemento de vidrio tiene que refractar **más de un fondo a la vez**
(ej. un slider: el thumb debe refractar tanto el fondo general como el track de
color), se fusionan los backdrops con `rememberCombinedBackdrop(a, b)`.

```kotlin
BoxWithConstraints {
    val trackBackdrop = rememberLayerBackdrop()

    // track: se captura en su propio backdrop
    Box(Modifier.layerBackdrop(trackBackdrop).background(Color(0xFF0088FF), CircleShape) ...)

    // thumb: refracta fondo + track simultáneamente
    Box(
        Modifier.drawBackdrop(
            backdrop = rememberCombinedBackdrop(backdrop, trackBackdrop),
            shape = { CircleShape },
            effects = {
                lens(12f.dp.toPx(), 16f.dp.toPx(), chromaticAberration = true)
            },
        ).size(56f.dp, 32f.dp),
    )
}
```

- `backdrop` solo → el thumb refracta el fondo pero no el track.
- `trackBackdrop` solo → refracta el track pero no el fondo.
- `rememberCombinedBackdrop(backdrop, trackBackdrop)` → ambos. **Este es el
  correcto.**
- `chromaticAberration = true` en el `lens` da el borde prismático — buen toque
  en piezas chicas y móviles como un thumb.

### 11. Gates de plataforma y de test

- Efectos: **Android 12+**. `lens` y cualquier `RuntimeShader`: **Android 13+**.
- El `highlight`/`shadow` shader-backed por defecto de `drawBackdrop` **crashea
  Robolectric** (RuntimeShader AGSL). Por eso el tier host-testeable usa
  `drawPlainBackdrop` (solo efectos, sin highlight/shadow) y el tier full solo
  se valida on-device.

---

## Tipos de backdrop

| Factory | Para qué |
| --- | --- |
| `rememberLayerBackdrop` | Captura el contenido de un composable (vía `Modifier.layerBackdrop`). Depende de coordenadas. El caso base. |
| `rememberBackdrop` | Backdrop con comandos de dibujo custom. |
| `rememberCombinedBackdrop` | Fusiona varios backdrops en uno (Regla 10 — tabs, sliders). |
| `rememberCanvasBackdrop` | Dibuja contenido custom en un backdrop vacío. Independiente de coordenadas. |
| `emptyBackdrop` | No dibuja nada. |

## Cómo mapea a nuestro código

| Concepto tutorial | Nuestro equivalente (`:core:ui-glass`) |
| --- | --- |
| `rememberLayerBackdrop()` | `rememberBiyuyoBackdrop()` → `BiyuyoBackdrop` (oculta el tipo vendor) |
| `Modifier.layerBackdrop(b)` | `Modifier.biyuyoGlassSource(backdrop)` |
| `drawBackdrop(...)` full | `GlassSurfaceStyle` (tier full, on-device) |
| `drawPlainBackdrop(...)` | `GlassBasicSurfaceStyle` (tier basic, host-testeable) |
| Selección por capacidad | `selectGlassTier()` / `rememberGlassSurfaceStyle()` |
| Inyección de estilo | `BiyuyoTheme(surfaceStyle = rememberGlassSurfaceStyle(backdrop))` |

---

## Deltas pendientes contra estas reglas (para aplicar)

Revisado contra el código actual — lo que todavía no cumple:

- [x] **Regla 5** — la capa fuente del mesh ahora pinta `colors.background`
  opaco antes del mesh, así el vidrio no muestrea píxeles transparentes.
  (Aplicado en el catálogo; al llegar al shell del slice 3, replicar en el
  fondo de la app.)
- [x] **Regla 7** — `GlassSurfaceStyle` ya no compone el tinte con
  `compositeOver`; usa `BlendMode.Hue` + un wash sutil, para que el tinte
  adapte el hue del fondo en vez de lavarlo. (Tier full. El tier basic sigue
  con composite para no romper sus goldens de host.)
- [x] **Regla 4** — la refracción ahora se clampea a `size.minDimension * 0.5f`.
  Medido: un 16dp plano **superaba** el radio de cuatro roles (`segment` 10dp,
  `iconTile` 11dp, `input` 14dp, y todo `pill`, que siendo capsule tiene radio =
  mitad del lado corto, ~8dp en un chip). Límite conocido: el clamp ve el
  tamaño, no un radio concreto, así que una superficie GRANDE con esquina CHICA
  (la card de 26dp) sigue recibiendo los 16dp completos. El arreglo fino exige
  pasar el radio por `surfaceModifier` — contrato público, slice 3.
- [ ] **Hueco de la librería: `highlight` no conoce nuestras shapes.**
  `Lens.kt` resuelve `is RoundedRectangularShape -> shape.corners(...)` como su
  PRIMERA rama, así que el lens usa nuestras shapes continuas correctamente.
  Pero `HighlightStyle.getCornerRadii` hace
  `shape as? CornerBasedShape ?: FloatArray(4) { maxRadius }` — no conoce esa
  jerarquía y **asume capsule** (`maxRadius` = mitad del lado corto).
  Consecuencia acotada: el CAMINO del rim sale de `createOutline` y es correcto;
  lo que queda mal calculado es la distribución angular del especular a lo largo
  de ese rim, y por eso no se ve. No tiene arreglo de nuestro lado — el shader
  vive en `com.kyant.backdrop.internal`. Revisar en versiones futuras.
- [~] **Regla 8** — `BiyuyoButton` ya tiene press-to-scale, pero usa
  `graphicsLayer` porque `core/ui` no puede depender de `core/ui-glass` y por lo
  tanto no alcanza `layerBlock`. A 0.96–1.04 de escala la deriva de refracción no
  se ve; el arreglo formal es un hook de transform **por tier** en `SurfaceStyle`
  (contrato público ⇒ slice 3).
- [ ] **Regla 9** — al llegar a modales/bottom sheets de vidrio (slice 3+),
  usar `exportedBackdrop` para el patrón vidrio-sobre-vidrio.

---

## Guía de Apple sobre Liquid Glass (fuente externa)

Estas recomendaciones no salen de la librería `backdrop` sino del material de
Apple y de análisis de accesibilidad sobre iOS 26. Están acá porque **nos
aplican igual**: replicamos el mismo efecto, así que heredamos los mismos
problemas.

### El conflicto central que hay que tener presente

Hay una tensión real entre dos objetivos nuestros, y conviene decirla explícita
antes de cada decisión de fondo:

- **El vidrio necesita detalle detrás para verse como vidrio.** `lens()` refracta
  lo que está atrás; una mezcla suave no tiene alta frecuencia que doblar. Por
  eso la opción "Plano" del catálogo hace desaparecer el efecto.
- **Apple recomienda lo contrario para legibilidad:** *"minimal glass above busy
  imagery"*. Sobre fondos complejos el contraste puede caer **por debajo de WCAG
  2.2 AA**, y advierten explícitamente contra vidrio sobre video o fondos
  dinámicos.

No se resuelve eligiendo un lado: se resuelve **midiendo**. El número que importa
es **4.5:1 después del blur**, no antes.

### Reglas concretas

| Regla | Nuestro estado |
| --- | --- |
| Contraste mínimo **4.5:1 después del blur** | Verificado sobre fondo plano y sobre el ruido orgánico; **pendiente** medirlo sobre imágenes de fondo cuando lleguen |
| **Una sola hoja de vidrio primaria por vista** (toolbar, modal o panel flotante) | **Riesgo abierto en slice 3**: bottom bar + modal + cards de vidrio a la vez lo violan |
| Presupuesto de blur: **40px en teléfono**, 60px en tablet/desktop | Usamos 4dp — muy holgado |
| Saturar el contenido del backdrop **antes** de mostrarlo por el vidrio | Es nuestro `vibrancy()`; confirma el orden de la Regla 1 |
| El vidrio **invierte claro/oscuro** según lo que tiene detrás | **No implementado.** Candidato para slice 3 |
| Las sombras se acentúan cuando el texto scrollea por debajo | **No implementado.** Candidato para slice 3 |
| Fallback sólido cuando el usuario activa **Reduce Transparency** | La seam existe (`SolidSurfaceStyle` vía `BiyuyoTheme(surfaceStyle=)`); falta cablearla al setting del sistema |

### Fuentes

- [Apple WWDC25 — Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/)
- [Liquid Glass: ¿smart or bad for accessibility?](https://designedforhumans.tech/blog/liquid-glass-smart-or-bad-for-accessibility)
- [CSS-Tricks — Getting Clarity on Apple's Liquid Glass](https://css-tricks.com/getting-clarity-on-apples-liquid-glass/)
- [Inigo Quilez — Domain warping](https://iquilezles.org/articles/warp/) (para fondos procedurales)

---

## Costo de render: medido, no estimado

El vidrio no es gratis. Cada superficie de vidrio es una captura de backdrop más
los pases de blur, lens y highlight. **N superficies de vidrio en pantalla son N
juegos de pases**, y por eso "una sola hoja por vista" es a la vez una regla de
accesibilidad y una de rendimiento.

### Cómo medirlo (repetible)

```bash
adb shell dumpsys gfxinfo <package> reset
# interactuar: scrollear la pantalla que se quiere medir
adb shell input swipe 540 1500 540 600 300   # x8
adb shell dumpsys gfxinfo <package> | rg "Total frames|Janky|percentile|Missed Vsync|Slow issue|Pipeline"
```

El presupuesto por frame es `1000 / refresh_rate`. A 90Hz son **11.1ms**; a 60Hz,
16.7ms. El refresh real del device aparece en logcat como `fps:` en las líneas de
`libPowerHal`/`perfNotifyAppState`.

### Medición del catálogo (2026-07-27, TECNO LH7n, Android 14, tier=full)

```
frames:                164   (8 swipes)
Janky frames:          84  ->  51.22%
percentil 50:          48ms     (presupuesto: 11.1ms a 90Hz)
percentil 90:          113ms
Missed Vsync:          73
Slow issue draw cmds:  84       <- idéntico al conteo de jank
Pipeline:              Skia (OpenGL), no Vulkan
```

**Cómo leerlo.** Que `Slow issue draw commands` sea exactamente igual al número
de frames janky señala el cuello: no es el hilo de UI ni la composición, es
**emitir los comandos de dibujo** — o sea los pases de shader.

**Advertencias, para no sacar la conclusión equivocada:**

1. **El catálogo es un peor caso patológico**, no la carga esperada del producto.
   Renderiza todos los componentes con vidrio a la vez, más un slider con
   backdrop combinado y una barra animada. Una pantalla real tiene muchas menos
   superficies de vidrio. Esto mide el **techo**, no el uso normal.
2. **Los percentiles de GPU no son utilizables acá.** Aparecen como `4950ms`, que
   es el bucket terminal del histograma, no un frame real de 5 segundos. Usar los
   percentiles de frame y `Slow issue draw commands`.
3. **Pipeline = OpenGL, no Vulkan.** Los pases de `RenderEffect`/`RuntimeShader`
   son más caros en OpenGL, así que estos números son pesimistas respecto de un
   device con Vulkan.

### Qué hacer con esto

- Volver a medir **por pantalla real** en slice 3, no sobre el catálogo.
- Si una pantalla no entra en presupuesto, la primera palanca es **reducir la
  cantidad de superficies de vidrio**, no bajar el blur: el blur ya está en 4dp y
  el costo está en la cantidad de pases.
- El tier `basic` y `SolidSurfaceStyle` ya existen como degradación; medir cuánto
  recuperan es parte del mismo trabajo.

---

## Compositing direccional por tema (tres bugs medidos)

La lección más costosa de la calibración: **cualquier constante alfa o blend mode
sobre una superficie translúcida se comporta al revés según la luminancia de lo
que tiene detrás.** Un valor calibrado en claro no está "un poco corrido" en
oscuro — puede estar en su máximo o ser un no-op.

Los tres casos reales, con sus números:

### 1. Blend aditivo en el highlight

`HighlightStyle.Default` usa `BlendMode.Plus` con blanco al 0.5. Aditivo sobre
casi-blanco apenas se nota; sobre casi-negro es el delta máximo posible.

**Trampa adicional:** bajarle el alpha al *color del estilo* **no hace nada** en
un device con runtime shader. `HighlightNode.configurePaint` asigna
`paint.color` y después lo pisa con `setRuntimeShader`, y el shader recibe
`color.copy(alpha = 1f)`. El único control real es `Highlight.alpha`, que es
alpha de capa. Lo manejamos con el token `glassBorder` (0.72 claro / 0.16 oscuro).

### 2. El wash del tinte arrastra hacia el backdrop

Lo que el wash no cubre lo rellena el fondo, así que el alpha tiene que escalar
con **la distancia entre la base del vidrio y el tinte** — y no es simétrica:

```
claro    base L=0.875  vs tinte L=0.052  ->  brecha 0.823
oscuro   base L=0.027  vs tinte L=0.169  ->  brecha 0.142
```

La brecha en claro es ~6× la de oscuro, así que **claro necesita MÁS alpha**. Con
0.75 en ambos, un botón y un chip pidiendo el mismo color pintaban dos colores
distintos (53.5 de distancia en claro; 4.3 en oscuro).

> Escribimos un test afirmando "oscuro siempre lava más que claro" y **era falso**.
> No encodear el mecanismo como invariante hasta probarlo en el régimen opuesto:
> un test que pasa afirmando la generalización equivocada bloquea el arreglo
> correcto. El invariante real es un **piso** (0.75), no una dirección.

### 3. Las sombras no pueden funcionar en oscuro

Una sombra separa oscureciendo lo que hay detrás. Si el fondo ya es casi negro no
queda margen — verificado al extremo: **negro puro al 50% sobre `#0B0909` queda
bajo distancia 8**, el piso de lo perceptible.

```
sombra #0B1F3B @0.22  sobre fondo claro  ->  distancia 79.9
                      sobre fondo oscuro ->  distancia 12.0
```

No es un color mal elegido, es física. Los temas oscuros comunican elevación con
**luminancia de superficie** (`surface` → `surfaceVariant` → `surface3`), no con
sombra proyectada.

### Regla operativa

Antes de fijar cualquier alfa o blend mode:

1. Calcular el **resultado compuesto**, no el hex crudo.
2. Evaluarlo contra **los dos fondos**.
3. Si el valor viene de un tutorial, mirar sobre qué fondo corría ese tutorial.
   El de `backdrop` corre sobre `Color.White`.
4. La distancia RGB **no es** métrica de visibilidad para un fondo: ignora la
   frecuencia espacial. Un blob localizado y un campo lento de igual distancia se
   ven completamente distinto.
