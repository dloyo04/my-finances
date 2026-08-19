# PRD — Frontend Biyuyo (Compose Multiplatform)

> Documento vivo. Define **qué** construimos, **en qué orden** y **bajo qué contratos**.
> No es un diseño técnico detallado: cada slice tendrá su propio SDD change con spec y design.
>
> Fuentes de verdad:
> - **Diseño**: proyecto Claude Design `MyFinances` (`3cb60293-b719-486e-8960-aac4dbac21cb`) — 29 pantallas. Manda **la pantalla** sobre la hoja de tokens cuando discrepan (ver D6).
> - **Backend**: `AGENTS.md` — 13 módulos `:shared:*`, hexagonal, ya construido.
> - **Liquid glass**: [backdrop](https://github.com/Kyant0/backdrop) — `io.github.kyant0:backdrop:2.0.0` (ver D18).

---

## 1. Objetivo

Construir la UI de Biyuyo en **Compose Multiplatform**, consumiendo los casos de uso que ya existen en `:shared:*`, con Android como primer target e **iOS como target planificado** (no futuro hipotético: condiciona cada decisión desde el día uno — ver D1).

El backend está hecho. Esto es un **adaptador driver** del hexágono: la UI llama use cases, nunca repositorios ni Room.

### No-objetivos de la v1

- iOS ejecutándose. Compilando `commonMain`, sí; app iOS publicada, no.
- PIN / biometría — `:shared:security` está vacío (ver `shared/security/README.md`). El diseño ya lo marca como *"Próximamente"*.
- Cualquier pantalla que no exista en el proyecto de diseño.

---

## 2. Principio rector: componentes tontos, estilo inyectado

**Un componente no sabe cómo se ve. Sabe qué muestra.**

Razones concretas, no estéticas:

| Restricción | Consecuencia |
|---|---|
| `vibrancy`/`lens` requieren **API 33+**, el blur **API 31+**, y `minSdk = 26` | Tres tiers de efectos sobre el mismo componente (§5). |
| La librería está en `0.0.1-alpha02` y **toca todos los componentes** (D11) | Puede romper o quedar abandonada. Ya nos mordió una vez (R1). Su radio de impacto es toda la UI — por eso el aislamiento importa más, no menos. |
| iOS más adelante | El vidrio usa SkSL en iOS y AGSL en Android. Mismo componente, distinto motor. |
| El costo de render puede obligar a bajar efectos por tipo de superficie (R3) | Decisión de performance = cambio de preset, nunca de componente. |

Con el estilo cableado adentro de cada componente, eso son cuatro reescrituras. Con estilo inyectado, son **cuatro implementaciones de una interfaz**.

> Este documento ya cambió de objetivo una vez —de "translucidez en todo" a "liquid glass completo en todo" (D11)— y costó **una línea** en el composition root. Cero componentes tocados. Esa es la prueba de que el contrato paga.

### Las tres capas

```
feature/*         ← estado, ViewModels, navegación. Conoce use cases.
   │ usa
core/ui           ← componentes TONTOS. Params + lambdas. Cero lógica, cero DI, cero glass.
   │ pide un estilo a
core/designsystem  ← tokens, tema, y el CONTRATO SurfaceStyle.
   ▲ lo implementa
core/ui-glass     ← preset de vidrio real. ÚNICO módulo que conoce la librería backdrop.
```

**Regla de oro: `core/ui` no depende de `core/ui-glass`.** La flecha va al revés. Si `core/ui` importa `com.kyant.backdrop`, el diseño se rompió.

### El contrato

```kotlin
// core/designsystem
enum class SurfaceRole { Card, Dock, Modal }

@Stable
interface SurfaceStyle {
    @Composable fun surfaceModifier(shape: Shape, role: SurfaceRole = SurfaceRole.Card): Modifier
}

val LocalSurfaceStyle = staticCompositionLocalOf<SurfaceStyle> { TranslucentSurfaceStyle }
```

El rol es un **parámetro**, no un `CompositionLocalProvider` aparte: un modal se abre pasando `role = SurfaceRole.Modal` en el mismo call site, nunca envolviendo el árbol en un provider distinto. `role` gobierna el perfil de color/sombra/highlight; `shape` sigue siendo quien decide el radio — son dos ejes independientes.

```kotlin
// core/ui — un componente tonto. Nada acá sabe qué es el vidrio.
@Composable
fun AmountDisplay(
    currency: String,      // "$", ya formateado
    amount: String,        // "4,812.65", ya formateado
    modifier: Modifier = Modifier,
    style: SurfaceStyle = LocalSurfaceStyle.current,
)
```

Un componente de `core/ui` es tonto si cumple **todo** esto:

- [ ] Recibe datos ya formateados (`String`, no `Money`).
- [ ] Comunica hacia arriba solo con lambdas (`onClick: () -> Unit`).
- [ ] No inyecta nada. Sin Koin, sin ViewModel, sin estado de negocio.
- [ ] No importa nada de `:shared:*`.
- [ ] Se renderiza entero desde un `@Preview` con literales.

Ese último punto es el test. **Si no lo podés previsualizar con constantes, no es tonto.**

---

## 3. Tokens

### Superficies

| Rol | Claro | Oscuro |
|---|---|---|
| `background` | `#EEF3F0` | `#0E1613` |
| `surface` | `#FFFFFF` | `#16211D` |
| `surfaceVariant` | `#E6ECE8` | `#1D2A26` |
| `surface3` | `#D8E2DC` | `#26332E` |
| `onSurface` | `#0B1F3B` | `#EAF1EC` |
| `onSurfaceVariant` | `#46586B` | `#A6B4AE` |
| `onSurface3` | `#7C8B9A` | `#7C8B84` |
| `outline` | `#DCE6E1` | `#27322D` |
| `outlineSoft` | `#EAF0EC` | `#1E2925` |
| `primary` | `#1F6F54` | `#5FB88A` |

### Semánticos

| Rol | Claro | Fondo claro | Oscuro | Fondo oscuro | Icono |
|---|---|---|---|---|---|
| Ingreso | `#1F6F54` | `#DCEEE4` | `#5FB88A` | `#173A2D` | `arrow-down-left` |
| Gasto | `#E0654F` | `#FBE6E0` | `#F0987F` | `#3A211C` | `arrow-up-right` |
| Transferencia | `#6E96C4` | `#E6EDF5` | `#B7D0E8` | `#1F2C38` | `arrows-left-right` |
| Ajuste | `#C79118` | — | `#E6B44E` | — | `sliders-horizontal` |

Fuente: `PaletteBiyuyo.dc.html` (ver D15). El `TokenSheet` trae valores viejos de Transferencia y de los fondos de Ingreso/Transferencia.

Categorías (donut): claro `#B3241A #2C8CB8 #C79118 #8A5CC0 #3E9B6C` · oscuro `#FF6B5A #5FB8E6 #E6B44E #B98CE6 #7FD1A8`

El orden importa — es el que renderiza el donut de `Reportes.dc.html` (rojo, azul, ámbar, morado, verde), no una lista cualquiera.

**Ojo, son dos sistemas distintos.** Lo de arriba es la paleta de **series del donut** (5, ordenada). El árbol de `Categorias.dc.html` usa otra cosa: **8 colores nombrados** (`green red amber blue purple teal pink orange`), cada uno con su fondo claro/oscuro para el chip del icono. Ese segundo sistema entra cuando se construya la pantalla de categorías, no en el slice 0.

> **Regla de accesibilidad, literal del diseño:** *"Nunca solo color — siempre + signo, icono y etiqueta."*
> Un ingreso no es "lo verde": es `+`, flecha y palabra. **Requisito de componente:** `EntryRow` recibe signo e icono, no solo un color.

### Tipografía

Literal del `<link>` de Google Fonts de todas las pantallas:

```
family=Hanken+Grotesk:wght@400;500;600;700;800
family=JetBrains+Mono:wght@400;500;600;700
```

- **Hanken Grotesk** — UI y texto. Pesos 400–800.
- **JetBrains Mono** — **todas las cifras monetarias, siempre.** Pesos 400–700.

| Estilo | Tamaño / peso |
|---|---|
| Display mono | **42** / 700 |
| Headline | 28 / 700 |
| Title | 20 / 700 |
| Body | 15 / 500 |
| Label | 13 / 600, uppercase |

**Cifras tabulares — obligatorio.** El diseño aplica `font-feature-settings:'tnum'` a montos y reloj. Sin `tnum` los dígitos cambian de ancho al actualizarse y la columna de montos deja de alinear — justo lo que la monoespaciada busca evitar.

```kotlin
TextStyle(fontFeatureSettings = "tnum")   // va en el TEMA, no en cada call site
```

> **Nota (slice 0).** El código fija la forma citada `fontFeatureSettings = "\"tnum\""` (con comillas internas), no `"tnum"` como en el snippet de arriba — contradice literalmente esta línea. `TextPaint.setFontFeatureSettings` de Android documenta su formato como "igual al atributo CSS `font-feature-settings`", y esa gramática exige el tag entre comillas; `tnum` sin comillas solo funciona en Android por tolerancia de Minikin, y el motor de iOS (Skia) es una incógnita. Fijar la forma estrictamente conforme a CSS elimina esa variable antes de verificar si iOS honra `tnum` en absoluto.

Fuentes **empaquetadas** en `composeResources/font/`, no descargadas: Google Fonts downloadable es solo Android y necesitamos iOS.

### Iconografía

**Phosphor.** Decidido por el equipo — no es negociable ni deducido del HTML.

Librería: **`com.adamglin:phosphor-icon`** ([compose-phosphor-icon](https://github.com/adamglin0/compose-phosphor-icon)) — KMP real (Android, JVM, Native, Wasm), Maven Central, expone `ImageVector` con API tipo Material Icons. Soporta los pesos de Phosphor.

> **Contradicción conocida en el diseño — no la resuelvas por tu cuenta.**
> El `TokenSheet` **etiqueta** la sección *"Iconografía · Material Symbols Rounded"* y define CSS (`.mf-ico`, `.mf-fill`), pero **las 29 pantallas renderizan Phosphor** (`<i class="ph ph-wallet">`) y esas clases no se usan en ningún lado.
> **Gana Phosphor.** La etiqueta y el CSS son residuo de una versión anterior. Pendiente: limpiarlos en el proyecto de diseño.

Íconos en uso: `wallet`, `money`, `bank`, `piggy-bank`, `arrows-left-right`, `shopping-cart-simple`, `tag`, `seal-percent`, `calendar-blank`, `sliders-horizontal`, `chart-bar`, `repeat`, `lock-simple`, `storefront`, `currency-circle-dollar`, `arrows-clockwise`, `chart-line-up`, `cloud-arrow-up`, `arrow-u-up-left`, `coin`, `fingerprint`, `archive`, `squares-four`, `gear`, `calendar-x`.

### Espaciado y radios

Escala: `4, 8, 12, 16, 24, 32`.
Radios: `input 14` · `card 20–26` · `pill 999` · `dock 24` · `account card 18`.

### Fondo — mesh gradient

> **Corrección (slice 0c).** La tabla de 5 blobs que aparecía antes en esta sección salía de `Dashboard.dc.html`, confirmada como la pantalla **pre-rediseño**. Las tres pantallas posteriores al rediseño (`AccountsList`, `Categorias`, `Reportes`) no usan blobs: usan un `background-image: radial-gradient(...)` de **3 stops**, byte-idéntico entre las tres. La tabla de 5 blobs queda **superada** por la de abajo; no describe ninguna pantalla vigente.

El fondo **no** es `#EEF3F0` plano. Es ese color con un degradado radial de 3 stops encima:

| # | Centro | Color | Alfa | Stop final |
|---|---|---|---|---|
| 1 | `12% 6%` | `#1F6F54` (primary) | .24 | transparente al 42% |
| 2 | `92% 10%` | `#2F6FB0` (azul) | .20 | transparente al 42% |
| 3 | `55% 88%` | `#E0654F` (coral) | .12 | transparente al 48% |

**El porcentaje del stop final es una fracción del radio "farthest-corner", no del ancho.** `radial-gradient(circle at X Y, ...)` en CSS usa por defecto el sizing `farthest-corner`: el porcentaje se mide contra la distancia desde el centro hasta la esquina **más lejana** del área, no contra el ancho ni el alto por separado. Una implementación que use el ancho como base da un degradado demasiado angosto.

**El stop final es el color de inicio con alfa 0, nunca `Color.Transparent`.** `Color.Transparent` es negro transparente; bajo la interpolación no premultiplicada de Compose, eso arrastra la rampa hacia gris cerca del final. El color debe conservar su RGB y solo bajar el alfa a 0.

**Implementación: `Brush.radialGradient`, no `Modifier.blur()`.** Un degradado radial de color a transparente **es** un círculo difuminado — y funciona en API 26, mientras que `Modifier.blur()` es API 31+. Mismo resultado, cero restricción.

> `#2F6FB0` **no está en la paleta del `TokenSheet`** — solo existe en el fondo. Entra al tema como `backdropBlue`, no como rol semántico. Verde y coral coinciden numéricamente con `primary` y `expense.fg`, pero se declaran como constantes propias del mesh: esos roles cambian de valor en modo oscuro, y el mesh no.

---

## 4. Formato de dinero

**Lo que existe hoy no sirve para la UI.** Verificado en código:

```kotlin
Money.toDisplayString()       → "USD 1234.50"   // código, sin separador de miles, sin signo
MoneyFormatter.format(money)  → "$ 1234.50"     // vive en :shared:reporting/export — es para CSV
```

El diseño pide `4,812.65` · `−Bs. 640.00` · `+$ 450.00` · `Bs. 12,480`.

### Reglas (D7)

1. **Símbolos, no códigos.** `$` USD · `Bs.` VES · `₮` USDT · `€` EUR · `£` GBP · `R$` BRL · `¥` JPY · `KD` KWD.
   *(Nota: el diseño escribe `USD 450.00`; se decidió símbolos por sobre el diseño.)*
2. **Separador de miles obligatorio** — `4,812.65`, no `4812.65`. No existe en ningún formateador actual.
3. **Signo explícito**: `+` en ingresos, `−` en gastos. Parte de "nunca solo color".
4. **El menos es U+2212 (`−`), no el guion U+002D (`-`).** El `−` tiene el mismo ancho que el `+`; el guion no. Con `tnum` y montos en columna, el guion desalinea. Es el mismo problema que `tnum` resuelve para los dígitos, aplicado al signo.
5. **Decimales por moneda**, del catálogo (`CurrencyDefinition.decimalPlaces` — JPY tiene 0, KWD tiene 3). Nunca hardcodear 2.
6. **Símbolo y monto son elementos separados** — el diseño los renderiza a tamaños distintos (`USD` a 14px, `4,812.65` a 42px). El formateador debe poder devolver las partes, no solo un string pegado.

### Dónde vive

**En `:shared:money`** — decidido. Es conocimiento de dominio (símbolos, decimales por moneda), no de presentación.

> **Deuda conocida:** el catálogo tiene `USD → "$"` y `ARS → "$"` — **colisión de símbolo**. Se resolvió por producto: **ARS no se usa nunca**. Recomendación pendiente de aprobación: **eliminar ARS del catálogo**, porque el selector de moneda del onboarding lista `CurrencyDefinition.all` y mostraría dos filas con `$`. Confiar en que nadie la elija es más frágil que borrarla.

---

## 5. Estrategia de vidrio

### Objetivo: liquid glass completo, en todas las superficies

**Decidido por el equipo (D11).** Blur + saturación + `vibrancy` + refracción `lens`, en todos los componentes — no solo en dock y sheets.

### Por qué el mockup no lo muestra (y no hay que dejarse engañar)

El diseño es HTML, y **`backdrop-filter` de CSS no puede hacer refracción.** Su lista completa de filtros es: `blur`, `brightness`, `contrast`, `drop-shadow`, `grayscale`, `hue-rotate`, `invert`, `opacity`, `saturate`, `sepia`. No hay desplazamiento ni refracción en la especificación.

Por eso el mockup dice:

```js
backdropFilter: 'blur(28px) saturate(180%)'
```

Eso **no es el techo del diseño. Es el techo de CSS.** El mockup expresa la mejor aproximación que el navegador permite; la intención es liquid glass real.

> **Regla:** el mockup HTML es la fuente de verdad para **tokens, layout y color** — no para las capacidades del motor de render. Donde CSS no llega, manda la intención declarada, no la limitación de la herramienta.

### Los dos blurs (para no confundirlos)

```js
filter: blur(70px)          // el FONDO se difumina a sí mismo (los blobs)
backdropFilter: blur(28px)  // la SUPERFICIE difumina lo que tiene detrás
```

Los blobs ya vienen difuminados a 70–80px, así que el fondo no tiene detalle de alta frecuencia y el **blur** de las cards aporta poco sobre él. Pero **`lens` no difumina: deforma.** Curva lo que hay detrás en los **bordes** de la forma, y la aberración cromática mete franjas de color en el canto. Eso se ve sobre cualquier fondo — liso o no — porque es geometría del borde, no filtrado de contenido. Es la firma visual del liquid glass.

### Los tres tiers

Cada uno es una experiencia **completa**. Ninguno se ve roto.

| Preset | Módulo | API | Base | Efectos |
|---|---|---|---|---|
| `GlassSurfaceStyle` | `core/ui-glass` | **33+** | **~72%** | **El objetivo.** `blur(28f)` + `colorControls(saturation=1.8f)` + `vibrancy()` + `lens(refracción + aberración cromática)` + highlight + innerShadow |
| `GlassBasicSurfaceStyle` | `core/ui-glass` | 31–32 | ~10% | `blur(28f)` + `colorControls(saturation=1.8f)` + highlight. **Exactamente el mockup.** |
| `TranslucentSurfaceStyle` | `core/designsystem` | 26+ | ~18% | Translucidez **`.42`/`.09`** (claro/oscuro, no `.38` — ver D16) + borde + sombra + highlight (highlight solo en `Card`; `Dock`/`Modal` no lo llevan). Muy cerca del mockup. **No difumina ni satura** — eso es `blur`/`saturate`, propio de los tiers de `core/ui-glass`. Contraste verificado sobre el fondo real (mesh + vidrio), no solo `--bg` plano: `onSurface`/`onSurfaceVariant` ≥ 4.5:1 en ambos temas (ver §8). |

**Degradación en construcción, no en el call site:**

```kotlin
fun glassSurfaceStyle(backdrop: LayerBackdrop): SurfaceStyle = when {
    supportsShaders()      -> FullGlassSurfaceStyle(backdrop)   // API 33+
    supportsBackdropBlur() -> GlassBasicSurfaceStyle(backdrop)  // API 31-32
    else                   -> TranslucentSurfaceStyle           // API 26-30
}
```

**Testeable**: un test verifica que en API 26 el preset ES `TranslucentSurfaceStyle`, y en API 31 ES `GlassBasicSurfaceStyle`. Nada de `if (Build.VERSION…)` esparcido por las features.

### El pago del contrato

Cambiar el objetivo de "translucidez en todo" a "liquid glass completo en todo" cuesta **una línea en el composition root**:

```kotlin
CompositionLocalProvider(LocalSurfaceStyle provides glassSurfaceStyle(backdrop)) { … }
```

Cero componentes tocados, cero features tocadas. Ese es exactamente el motivo de existir de `SurfaceStyle`.

---

## 6. Estructura de módulos

```
core/designsystem   — tokens, BiyuyoTheme, SurfaceStyle, TranslucentSurfaceStyle. Cero componentes.
core/ui             — componentes tontos. Depende de: core/designsystem.
core/ui-glass       — GlassSurfaceStyle. Depende de: core/designsystem + backdrop. Solo lo ve app/.
feature/onboarding  — … :shared:onboarding
feature/ledger      — … :shared:ledger, :shared:categorization
feature/budgets     — … :shared:budgets
feature/goals       — … :shared:goals
feature/reporting   — … :shared:reporting
feature/backup      — … :shared:backup
app/                — composition root. Navegación. Elige el preset.
```

Misma disciplina que `:shared:*`: **nombres por capacidad, dependencias hacia abajo, sin ciclos.**
Una feature **nunca** importa otra feature. Si dos la necesitan, sube a `core/ui`.

---

## 7. Roadmap

Un SDD change por slice. PRs encadenados **< 400 líneas** (arriba dispara review 4R completa).

| # | Slice | Entregable | Por qué en este orden |
|---|---|---|---|
| **0** | `core/designsystem` | Tokens, `BiyuyoTheme` (claro/oscuro), fuentes, `SurfaceStyle`, `TranslucentSurfaceStyle`, mesh gradient. Sin componentes. | Todo lo demás lo importa. Tokens mal = mal en 29 pantallas. |
| **0.5** | Formateador en `:shared:money` | Reglas de §4, TDD estricto. | `core/ui` recibe strings; alguien los tiene que armar. |
| **1** | `core/ui` — kit base | `AmountDisplay`, `EntryRow`, `AccountCard`, `Chip`, `SegmentedToggle`, `ProgressBar`, `StatusBadge`, botones. `@Preview` + screenshot test cada uno. | Los que el `TokenSheet` ya especifica. |
| **2** | `core/ui-glass` | `GlassSurfaceStyle` + degradación + test de degradación. | **Después** del kit. Si va antes, el vidrio se filtra en los componentes. |
| **3** | Shell + navegación + Koin | Scaffold, dock, wiring de `sharedModules + sharedAndroidModules`. | Primer punto donde la UI toca el hexágono. |
| **4** | `feature/onboarding` | Wizard de primer arranque. | **El feature más chico que atraviesa TODA la arquitectura** (UI → use case → puerto → Room). Si el patrón está mal, nos enteramos con 300 líneas encima, no con 1500. |
| **5** | `feature/ledger` | Dashboard, lista, alta, splits. | El corazón, con el patrón ya validado. |
| **6** | `feature/budgets` + `feature/goals` | Presupuestos, metas. | Reusan lo de ledger. |
| **7** | `feature/reporting` + `feature/backup` + config | Reportes, tasas, export/restore, **switch de tema**. | Dependen de que haya datos. |

### Definición de "listo" por slice

1. **Compila en `commonMain`** — con target iOS declarado, esto es un error de build, no disciplina.
2. Cada componente nuevo: `@Preview` + screenshot test.
3. TDD estricto: RED verificado antes de tocar producción.
4. `./gradlew check` verde, y **tests declarados == tests ejecutados** (ver R4).
5. Review 4R según tier de riesgo.

---

## 8. Decisiones

| # | Decisión | Estado |
|---|---|---|
| D1 | ¿KMP con target iOS desde el inicio? | ✅ **KMP desde el slice 0.** Todos los `core/*` y `feature/*` nacen con `iosArm64`/`iosSimulatorArm64` declarado aunque no haya app iOS. Retrofitear multiplatform es caro, y el compilador de `commonMain` es el único guardián real de que no se filtre código Android. **Convierte el paso 1 del "listo" en un error de build.** |
| D2 | Navegación: Compose Navigation multiplatform vs Voyager vs Decompose. | **ABIERTA.** Se resuelve en el slice 3. |
| D3 | ¿Screenshot testing? | ✅ **Roborazzi.** El proyecto ya tiene Robolectric cableado (`libs.robolectric`, los `@RunWith(RobolectricTestRunner::class)` de los tests de DI), y Roborazzi corre encima. Paparazzi queda descartado: es solo Android y no acompaña a CMP. |
| D4 | Backdrop del vidrio. | ✅ **Ya estaba en el diseño** — mesh gradient, especificado al detalle (§3; corregido en slice 0c a 3 stops radiales, la tabla de 5 blobs quedó superada). Vía `Brush.radialGradient`. |
| D5 | ¿Hay que diseñar una variante flat para el 18%? | ✅ **NO.** `TranslucentSurfaceStyle` (translucidez + borde + sombra, API 26) reproduce el mockup, contraste verificado en §8/D16. No hay pantalla que dibujar — es un preset, no un rediseño. |
| D6 | Display mono: `TokenSheet` dice 40, `Dashboard` renderiza 42. | ✅ **42.** Manda la pantalla, no la hoja de tokens. Pendiente: corregir el `TokenSheet`. |
| D7 | Formato de dinero: símbolos o códigos, y dónde vive. | ✅ **Símbolos (`$`, `Bs.`, `₮`), formateador en `:shared:money`.** Reglas completas en §4. |
| D8 | Biyuyito: ¿vectorizar o rasterizar los 6 emotes? | ✅ **Vectorizar.** Ya son SVG en el diseño (paths a mano). Camino: SVG → vector drawable XML → `composeResources/drawable/`, que CMP lee desde `commonMain` (sirve para iOS). PNG sería 6 emotes × 5 densidades = 30 assets, sin tintado y borrosos en pantallas grandes. |
| D9 | Switch de tema. | ✅ **Va en `Configuracion`, slice 7.** Tres estados (Sistema / Claro / Oscuro), **no un booleano**, default = Sistema. Requiere persistencia — almacenamiento que hoy no existe. |
| D10 | ¿Eliminar ARS del catálogo de `:shared:money`? | ✅ **Sí, eliminado — pero la razón registrada acá era incorrecta.** El motivo original decía que "el selector del onboarding listaría dos filas idénticas", y eso nunca pasó: los dos shortlists del wizard están hardcodeados (`onboardingCurrencyOptions` = USD/VES/EUR, `accountCurrencyOptions` = USD/EUR/VES/USDT) y ARS no figuraba en ninguno. El problema real es `CurrencyDefinition.all`: ahí sí convivían `USD → "$"` y `ARS → "$"`, así que cualquier pantalla futura que liste el catálogo completo habría dibujado dos filas indistinguibles. No era un bug, era una trampa esperando al primer consumidor de `all`. Se eliminó ARS (no tenía ningún usuario: el target es Venezuela y `BaseCurrencyConfig` defaultea a USD) y se agregó un test que exige **símbolo único por moneda**, que es lo que impide que la trampa se rearme. |
| D11 | ¿Liquid glass completo en todo, o solo en dock/sheets? | ✅ **COMPLETO, EN TODAS LAS SUPERFICIES.** Blur + saturación + `vibrancy` + `lens`. El mockup muestra solo blur+saturate porque **CSS no puede hacer refracción** — es el techo del navegador, no el del diseño (ver §5). Consecuencias asumidas: el tier de API 33 vuelve a importar (~72% lo ve completo), y **R3 pasa a ser el riesgo principal, a medir en el slice 1**. |
| D12 | ¿Material3: alinear el BOM de `androidApp` a la alpha de CMP, fijar el material3 de CMP a estable, o mantener `core/ui` sin Material3 para siempre? | **ABIERTA.** El slice 0 la difiere deliberadamente — no depende de `compose.material3` en absoluto — pero el slice 1 ya no puede seguir difiriéndola. Lean no vinculante registrado en el slice 0: sin Material3 para siempre (cada componente del PRD es a medida, y `Surface`/`Card` pelearían con `SurfaceStyle`); la decisión queda en manos del slice 1. |
| D13 | ¿`Ajuste` se renderiza alguna vez como chip relleno (con fondo)? | ✅ **No — solo foreground, nunca chip relleno.** Verificado en código: `ReconciliationResult.kt:23-24` muestra que `AdjustmentEntry` lo produce `ReconciliationService`, nunca el usuario. Por eso el guion en su fila de §3 no era un olvido. Modelado como `SemanticColors.bg: Color?` — el tipo mínimo que no puede mentir. |
| D14 | El radio `card 20–26` de §3, ¿son dos tamaños reales o imprecisión de la hoja de tokens? | ✅ **26, token único.** Aplicando D6 (la pantalla manda sobre la hoja de tokens): `Dashboard` renderiza su `glassCardStyle` con `borderRadius: '26px'`. No se pre-divide en `cardSmall`/`cardLarge` sin un consumidor real (ver R4). |
| D15 | El proyecto de diseño trae **dos** fuentes de color que no coinciden: `TokenSheet.dc.html` y `PaletteBiyuyo.dc.html`. ¿Cuál manda? | ✅ **`PaletteBiyuyo` manda; el `TokenSheet` es referencia vieja.** Se titula "Paleta nueva — Verde + Azul" y argumenta cada rol en prosa: *"Transferencia = azul pálido (`#6E96C4`): movimiento neutro, discreto."* La transcripción inicial de §3 había tomado Transferencia (`#556785`) y dos fondos del `TokenSheet`; corregido. **La paleta de categorías no está en ninguna de las dos** — sale del donut de `Reportes.dc.html`, y también estaba mal (solo 2 de 5 colores coincidían). Regla general: **verificar contra la pantalla que lo renderiza**, no contra la hoja que lo resume — es D6 otra vez. |
| D16 | Opacidad del vidrio claro: `Dashboard` usa `rgba(255,255,255,.38)`, `Categorias`/`Reportes` usan `.42`. | ✅ **`.42`, tres pantallas contra una.** `BiyuyoGlassColors` (slice 0c-2): claro `glass=.42`/`glassBorder=.72`/`glassModal=.62`/`glassModalBorder=.85`; oscuro `glass=.09`/`glassBorder=.16`/`glassModal=rgba(22,33,29,.55)`/`glassModalBorder=.14`. `Dashboard`'s `.38` queda descartado — no se promedia. |
| D17 | Contraste WCAG del vidrio traslúcido sobre el mesh: ¿un único 4.5:1 alcanza para toda la tinta de texto? | ✅ **NO — contrato de dos niveles.** El chequeo original medía solo `onSurface` (11.67:1, un margen que nunca estuvo en riesgo) sobre `--bg` plano, sin el mesh de por medio. Recalculado sobre el compuesto real `background → mesh en su stop más fuerte → vidrio de Card → texto`: `onSurface` y `onSurfaceVariant` cumplen AA (**≥ 4.5:1**) en ambos temas. `onSurface3` es una tinta terciaria de bajo énfasis — nunca cumplió AA en ningún fondo (3.49:1 incluso sobre blanco puro) — y se verifica solo sobre sus superficies sólidas activas (`surface`, `background`) al piso de **3:1**, nunca contra el vidrio ni al 4.5:1. El único lugar donde el diseño combina `onSurface3` con la superficie de chip (`surfaceVariant`, `#E6ECE8`) es la insignia "Cancelado" (estado inactivo) — mide 2.91:1, por debajo incluso del 3:1, y queda diferida al slice 1 como decisión de ese componente puntual (aceptar el estado inactivo tal cual, o pasar esa insignia a `onSurfaceVariant`), no del token. |
| D18 | La librería de vidrio original (`0.0.1-alpha02`, R1) quedó abandonada — ¿migrar? | ✅ **Migrado a `io.github.kyant0:backdrop:2.0.0`.** Qué cambió: se cambió a una librería distinta y más madura — `io.github.kyant0:backdrop` (otro proyecto, otro mantenedor, no el autor original) — en su **release estable 2.0.0**, con soporte CMP verificado (Android + iOS), reemplazando la `0.0.1-alpha02` original. Por qué: una release 2.0.0 estable es una base de dependencia mucho más sólida que una alpha con un bug de paquete ya conocido (`LayerBackdrop` escondido fuera de la raíz, ver R1); el punto de R1 sobre aislar la dependencia en `core/ui-glass` sigue vigente igual, ahora contra una versión que no debería romper de nuevo bajo el pie. Estado: ✅ (slice 2, `feat/ui-glass-basic-tier`). |

> **Regla de proceso (a raíz de un incidente, 2026-07-16).** Cuando el diseño se contradice a sí mismo, o falta un dato, **va a esta tabla y se pregunta**. No se resuelve en silencio dentro de una sección de tokens. **Una decisión disfrazada de transcripción es peor que una decisión mal tomada: nadie sabe que se tomó.** Ver la nota de iconografía en §3.

---

## 9. Riesgos

### R1 — La librería de vidrio ya nos mordió una vez (histórico, mitigado en D18)

El `0.0.1-alpha02` original (grupo Maven anterior, previo a la migración de D18) escondía `LayerBackdrop` en un subpaquete `.backdrops`, **no** en la raíz de la librería (donde solo vivía la interfaz `Backdrop`). Costó un error de compilación en 4 archivos en el experimento de julio 2026.

Con D11 la librería está **en el camino crítico de toda la UI**, no en un rincón. Eso subía la apuesta: una alpha sostenía el look de las 29 pantallas. **D18 resuelve el punto de fondo:** el proyecto migró a `io.github.kyant0:backdrop:2.0.0`, una librería distinta y más madura (otro mantenedor) en release estable — el riesgo de "alpha abandonada" queda mitigado, aunque el razonamiento de aislamiento de abajo sigue vigente frente a cualquier dependencia externa.

**Mitigación:** `core/ui-glass` la aísla — es el único módulo que la importa. Si la librería rompe, cambia de API o queda abandonada, el daño es **un módulo y un preset**: las 29 pantallas siguen renderizando con `TranslucentSurfaceStyle`, que reproduce el mockup. El aislamiento no es ceremonia; es lo que convierte "se rompió el build entero" en "perdimos la refracción hasta que la arreglemos".

### R2 — Distribución de tiers

Datos de [apilevels.com](https://apilevels.com/) (Statcounter, abril 2026, uso acumulado): API 26+ = 96.1% · API 31+ = 78.8% · API 33+ = 68.9%. Normalizado sobre nuestra base (`/96.1`):

| Tier | Base | Qué ve |
|---|---|---|
| Liquid glass completo (33+) | **~72%** | El objetivo de D11 |
| Blur + saturación (31–32) | ~10% | Exactamente el mockup |
| Translucidez (26–30) | ~18% | Muy cerca del mockup |

Ese 18% son gama baja y teléfonos viejos — el perfil de quien más necesita una app para controlar su plata.

**Mitigación:** los tres tiers son experiencias completas (§5). Ninguno se ve roto ni "degradado a la vista": el peor caso es el mockup original.

### R3 — Costo de render — **el riesgo abierto principal**

`lens` + `vibrancy` + `blur` en **cada superficie** (D11) es un shader por frame por elemento. En `TransactionsList` scrolleando, eso puede ser decenas de superficies con shader simultáneas. Es el riesgo más probable de todo el documento.

**No se mitiga con teoría — se mide.** El slice 1 es el lugar: kit de componentes + lista larga + profiler, en un device real de gama media, no en el emulador.

Palancas disponibles si aparece el problema, **en este orden**:
1. `drawPlainBackdrop` (sin highlight/shadow) donde el canto no aporte.
2. Bajar `lens` solo en filas de lista, conservándolo en cards y dock.
3. Un tier intermedio: `GlassBasicSurfaceStyle` para listas, full glass para el resto.

Las tres son cambios de **preset**, no de componente — el contrato ya las soporta. **Ninguna decisión de performance debería obligar a tocar `core/ui`.**

### R4 — "Código que nadie ejercita"

El riesgo aprendido de la migración AGP 9: la deuda no fue código que fingía implementar, fue **scaffolding que sobrevivió porque compilaba**. Un kit de componentes es terreno fértil: un componente sin uso compila para siempre.

**Mitigación:** ningún componente entra a `core/ui` sin consumidor real o `@Preview` + screenshot test. Y **contar tests ejecutados contra `@Test` declarados en cada slice** — bajo el plugin KMP, un módulo sin `withHostTestBuilder {}` reporta BUILD SUCCESSFUL corriendo **cero** tests.

---

## 10. Referencias

- **Tokens**: `TokenSheet.dc.html`, `PaletteBiyuyo.dc.html`
- **Pantallas** (29): `Dashboard`, `DashboardEmpty`, `AddEntry`, `TransactionsList`, `AccountsList`, `AccountEdit`, `Categorias`, `CategoriaEdit`, `Presupuestos`, `MetasAhorro`, `MetaAhorroDetalle`, `Recurrentes`, `RecurrenteEdit`, `FuentesIngreso`, `FuenteIngresoEdit`, `TasasCambio`, `Reportes`, `Backup`, `Configuracion`, `Onboarding`, `MenuMas`
- **Marca**: `BiyuyoEmotes.dc.html` — 6 reacciones de Biyuyito: `¡Épale!` (bienvenida), `¡Anotado!` (guardado ok), `¡Lo lograste!` (logro), `¡Ojo!` (alerta/límite), `Pelando bola` (saldo en cero), `¿Qué pasó?` (error)
- **API de glass**: `drawBackdrop(backdrop, shape, effects, highlight, shadow, innerShadow)` · `drawPlainBackdrop(backdrop, shape, effects)` · efectos: `blur`, `colorControls`, `vibrancy`, `lens`, `opacity`
