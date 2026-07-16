# PRD — Frontend Biyuyo (Compose Multiplatform)

> Documento vivo. Define **qué** construimos, **en qué orden** y **bajo qué contratos**.
> No es un diseño técnico detallado: cada slice tendrá su propio SDD change con spec y design.
>
> Fuentes de verdad:
> - **Diseño**: proyecto Claude Design `MyFinances` (`3cb60293-b719-486e-8960-aac4dbac21cb`) — 29 pantallas. Manda **la pantalla** sobre la hoja de tokens cuando discrepan (ver D6).
> - **Backend**: `AGENTS.md` — 13 módulos `:shared:*`, hexagonal, ya construido.
> - **Liquid glass**: [KMPLiquidGlass](https://github.com/Kashif-E/KMPLiquidGlass) — `io.github.kashif-mehmood-km:backdrop:0.0.1-alpha02`.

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
| El blur real de backdrop requiere **API 31+**; `minSdk = 26` | ~18% de usuarios no tiene blur real. **No es grave** — ver §5. |
| La librería está en `0.0.1-alpha02` | Puede romper o quedar abandonada. Ya nos mordió una vez (R1). |
| iOS más adelante | El vidrio usa SkSL en iOS y AGSL en Android. Mismo componente, distinto motor. |

Con el estilo cableado adentro de cada componente, eso son tres reescrituras. Con estilo inyectado, son **tres implementaciones de una interfaz**.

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

**Regla de oro: `core/ui` no depende de `core/ui-glass`.** La flecha va al revés. Si `core/ui` importa `com.kashif_e.backdrop`, el diseño se rompió.

### El contrato

```kotlin
// core/designsystem
@Stable
interface SurfaceStyle {
    @Composable fun surfaceModifier(shape: Shape): Modifier
}

val LocalSurfaceStyle = staticCompositionLocalOf<SurfaceStyle> { TranslucentSurfaceStyle }
```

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
| Ingreso | `#1F6F54` | `#DCF2E7` | `#5FB88A` | `#123528` | `arrow-down-left` |
| Gasto | `#E0654F` | `#FBE6E0` | `#F0987F` | `#3A211C` | `arrow-up-right` |
| Transferencia | `#556785` | `#E6EAF1` | `#9DB0D0` | `#1E2532` | `arrows-left-right` |
| Ajuste | `#C79118` | — | `#E6B44E` | — | `sliders-horizontal` |

Categorías (donut): claro `#1F6F54 #2C8CB8 #C79118 #B3241A #B0B8B1` · oscuro `#5FB88A #5FB8E6 #E6B44E #FF6B5A #7C8B84`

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

El fondo **no** es `#EEF3F0` plano. Es ese color con **5 blobs desenfocados** encima (`inset:0`, `pointer-events:none`, `z-index:0`):

| # | Posición | Tamaño | Color | Blur | Opacidad |
|---|---|---|---|---|---|
| 1 | `top:-70 left:-50` | 240 | `#1F6F54` (primary) | 70 | .32 |
| 2 | `top:-30 right:-70` | 210 | `#2F6FB0` (azul) | 70 | .28 |
| 3 | `top:160 left:30%` | 200 | `#E0654F` (coral) | 80 | .16 |
| 4 | `top:480 left:-40` | 220 | `#2F6FB0` | 80 | .16 |
| 5 | `top:620 right:-50` | 220 | `#1F6F54` | 80 | .18 |

Todos círculos (`border-radius:999px`).

**Implementación: `Brush.radialGradient`, no `Modifier.blur()`.** Un degradado radial de color a transparente **es** un círculo difuminado — y funciona en API 26, mientras que `Modifier.blur()` es API 31+. Mismo resultado, cero restricción.

> `#2F6FB0` **no está en la paleta del `TokenSheet`** — solo existe en el fondo. Entra al tema como `backdropBlue`, no como rol semántico.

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

### El hallazgo que define todo

Hay **dos blurs distintos** en el diseño, y confundirlos lleva a conclusiones equivocadas:

```js
filter: blur(70px)          // el FONDO se difumina a sí mismo (los blobs)
backdropFilter: blur(28px)  // la CARD difumina lo que tiene DETRÁS
```

**Los blobs ya vienen difuminados a 70–80px.** El fondo no tiene detalle de alta frecuencia. Y un blur gaussiano es un filtro pasa-bajos: **difuminar algo que ya es liso no hace prácticamente nada.**

La sensación de vidrio de las cards no viene del blur. Viene de:

```js
background: 'rgba(255,255,255,.38)',                                    // translucidez
border: '1px solid rgba(255,255,255,.75)',                              // canto
boxShadow: '0 14px 34px -16px …, inset 0 1px 0 rgba(255,255,255,.85)',  // sombra + highlight
```

**Todo eso es Compose puro en API 26.** Contraste verificado: texto `#0B1F3B` sobre card al 38% encima de un blob verde → **11.67:1**. Pasa WCAG AA holgado.

### Dónde el blur real SÍ se gana el sueldo

Sobre **contenido**, no sobre el fondo:

| Superficie | Qué tiene detrás | ¿Necesita blur real? |
|---|---|---|
| Cards, account cards, donut, lista | El mesh gradient (ya liso) | **No** |
| Íconos del header | El mesh gradient | **No** |
| **Dock** | La lista de movimientos scrolleando por debajo | **Sí** |
| **Bottom sheets / diálogos** | La pantalla entera | **Sí** |

### Los presets

| Preset | Módulo | API | Uso |
|---|---|---|---|
| `TranslucentSurfaceStyle` | `core/designsystem` | **26+** | **El default.** Translucidez + borde + sombra + highlight. Reproduce el diseño en todas las cards. |
| `GlassSurfaceStyle` | `core/ui-glass` | 31+ | `drawBackdrop` con `blur(28f)` + `colorControls(saturation=1.8f)`. **Solo dock y sheets.** Degrada a `TranslucentSurfaceStyle`. |

**No hay preset de vibrancy/lens.** El diseño no usa `vibrancy`, `lens`, refracción ni shaders custom — solo `blur` + `saturate` + translucidez. Construir hoy un `GlassVibrantSurfaceStyle` que nadie usa sería exactamente el R4 de este documento.

**Degradación en construcción, no en el call site:**

```kotlin
fun glassSurfaceStyle(backdrop: LayerBackdrop): SurfaceStyle =
    if (supportsBackdropBlur()) RealGlassSurfaceStyle(backdrop)
    else TranslucentSurfaceStyle
```

Así es **testeable**: un test verifica que en API 26 el preset ES `TranslucentSurfaceStyle`. Nada de `if (Build.VERSION…)` esparcido por las features.

### Qué pierde el 18% (API 26–30)

Solo esto: el dock y los sheets no difuminan el contenido que pasa por detrás — quedan translúcidos sin blur. **Las 29 pantallas se ven prácticamente idénticas.** No hay variante flat que diseñar.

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
4. `./gradlew test` verde, y **tests declarados == tests ejecutados** (ver R4).
5. Review 4R según tier de riesgo.

---

## 8. Decisiones

| # | Decisión | Estado |
|---|---|---|
| D1 | ¿KMP con target iOS desde el inicio? | ✅ **KMP desde el slice 0.** Todos los `core/*` y `feature/*` nacen con `iosArm64`/`iosSimulatorArm64` declarado aunque no haya app iOS. Retrofitear multiplatform es caro, y el compilador de `commonMain` es el único guardián real de que no se filtre código Android. **Convierte el paso 1 del "listo" en un error de build.** |
| D2 | Navegación: Compose Navigation multiplatform vs Voyager vs Decompose. | **ABIERTA.** Se resuelve en el slice 3. |
| D3 | ¿Screenshot testing? | ✅ **Roborazzi.** El proyecto ya tiene Robolectric cableado (`libs.robolectric`, los `@RunWith(RobolectricTestRunner::class)` de los tests de DI), y Roborazzi corre encima. Paparazzi queda descartado: es solo Android y no acompaña a CMP. |
| D4 | Backdrop del vidrio. | ✅ **Ya estaba en el diseño** — mesh gradient de 5 blobs, especificado al detalle (§3). Vía `Brush.radialGradient`. |
| D5 | ¿Hay que diseñar una variante flat para el 18%? | ✅ **NO — la pregunta estaba mal planteada.** El vidrio del diseño es translucidez + borde + sombra, todo API 26. El blur solo importa en dock y sheets. Ver §5. |
| D6 | Display mono: `TokenSheet` dice 40, `Dashboard` renderiza 42. | ✅ **42.** Manda la pantalla, no la hoja de tokens. Pendiente: corregir el `TokenSheet`. |
| D7 | Formato de dinero: símbolos o códigos, y dónde vive. | ✅ **Símbolos (`$`, `Bs.`, `₮`), formateador en `:shared:money`.** Reglas completas en §4. |
| D8 | Biyuyito: ¿vectorizar o rasterizar los 6 emotes? | ✅ **Vectorizar.** Ya son SVG en el diseño (paths a mano). Camino: SVG → vector drawable XML → `composeResources/drawable/`, que CMP lee desde `commonMain` (sirve para iOS). PNG sería 6 emotes × 5 densidades = 30 assets, sin tintado y borrosos en pantallas grandes. |
| D9 | Switch de tema. | ✅ **Va en `Configuracion`, slice 7.** Tres estados (Sistema / Claro / Oscuro), **no un booleano**, default = Sistema. Requiere persistencia — almacenamiento que hoy no existe. |
| D10 | ¿Eliminar ARS del catálogo de `:shared:money`? | **ABIERTA.** Recomendado: sí. ARS y USD comparten `$` y el selector del onboarding listaría dos filas idénticas. Toca `:shared:money`. |

> **Regla de proceso (a raíz de un incidente, 2026-07-16).** Cuando el diseño se contradice a sí mismo, o falta un dato, **va a esta tabla y se pregunta**. No se resuelve en silencio dentro de una sección de tokens. **Una decisión disfrazada de transcripción es peor que una decisión mal tomada: nadie sabe que se tomó.** Ver la nota de iconografía en §3.

---

## 9. Riesgos

### R1 — La librería de vidrio está en alpha y ya nos mordió

`0.0.1-alpha02` esconde `LayerBackdrop` en `com.kashif_e.backdrop.backdrops`, **no** en la raíz `com.kashif_e.backdrop` (donde solo vive la interfaz `Backdrop`). Costó un error de compilación en 4 archivos en el experimento de julio 2026.

**Mitigación:** `core/ui-glass` la aísla. Y tras el hallazgo de §5, la librería solo hace falta para **dock y sheets** — su superficie de daño es mínima. Si rompe, las 29 pantallas siguen renderizando con `TranslucentSurfaceStyle`.

### R2 — El 18% sin blur real (API 26–30)

Datos de [apilevels.com](https://apilevels.com/) (Statcounter, abril 2026): API 26+ = 96.1% · API 31+ = 78.8%. Normalizado sobre nuestra base: **~18% sin blur de backdrop.**

Ese 18% son gama baja y teléfonos viejos — el perfil de quien más necesita una app para controlar su plata.

**Mitigación:** ya resuelta por diseño (§5). Pierden el blur en dock y sheets. **Nada más.**

### R3 — Costo de render

**Mitigación:** el vidrio real va solo en dock y sheets — superficies grandes, pocas, y ya era donde lo necesitábamos. **Nunca por fila de lista.** Las cards usan translucidez pura, que no cuesta nada.

### R4 — "Código que nadie ejercita"

El riesgo aprendido de la migración AGP 9: la deuda no fue código que fingía implementar, fue **scaffolding que sobrevivió porque compilaba**. Un kit de componentes es terreno fértil: un componente sin uso compila para siempre.

**Mitigación:** ningún componente entra a `core/ui` sin consumidor real o `@Preview` + screenshot test. Y **contar tests ejecutados contra `@Test` declarados en cada slice** — bajo el plugin KMP, un módulo sin `withHostTestBuilder {}` reporta BUILD SUCCESSFUL corriendo **cero** tests.

---

## 10. Referencias

- **Tokens**: `TokenSheet.dc.html`, `PaletteBiyuyo.dc.html`
- **Pantallas** (29): `Dashboard`, `DashboardEmpty`, `AddEntry`, `TransactionsList`, `AccountsList`, `AccountEdit`, `Categorias`, `CategoriaEdit`, `Presupuestos`, `MetasAhorro`, `MetaAhorroDetalle`, `Recurrentes`, `RecurrenteEdit`, `FuentesIngreso`, `FuenteIngresoEdit`, `TasasCambio`, `Reportes`, `Backup`, `Configuracion`, `Onboarding`, `MenuMas`
- **Marca**: `BiyuyoEmotes.dc.html` — 6 reacciones de Biyuyito: `¡Épale!` (bienvenida), `¡Anotado!` (guardado ok), `¡Lo lograste!` (logro), `¡Ojo!` (alerta/límite), `Pelando bola` (saldo en cero), `¿Qué pasó?` (error)
- **API de glass**: `drawBackdrop(backdrop, shape, effects, highlight, shadow, innerShadow)` · `drawPlainBackdrop(backdrop, shape, effects)` · efectos: `blur`, `colorControls`, `vibrancy`, `lens`, `opacity`
