# Informe de Utilidades, Pantallas y Patrones UX (Referencia Rial → Biyuyito)

> **Fecha:** 2026-12-12
> **Propósito:** Analizar en profundidad las utilidades, estructura de pantallas y decisiones de UX detectadas a nivel de arquitectura de información en Rial (`com.adimtnez.rial` v3.7.1), y traducirlas en propuestas concretas para **Biyuyito** (`my-finances`) respetando su arquitectura Hexagonal KMP, su enfoque offline-first y su identidad visual Nothing (`BiyuyoTheme` + `NothingSurfaceStyle`).
> **Fuente y alcance:** Inventario público del paquete (AndroidManifest, widgets, recursos públicos, `assets/app.config` y nombres de rutas Expo Router). Sin extracción de código propietario, sin credenciales y sin ejecución de la app analizada.

---

## Resumen ejecutivo y priorización para Biyuyito

| # | Utilidad / Patrón | Evidencia observable | Prioridad | Encaje en Biyuyito |
| :-: | :--- | :--- | :-: | :--- |
| **1** | **Desglose de balances (patrimonio por moneda/cuenta)** | `./balances/detail.tsx` | 🟢 Alta | Aprovecha `:shared:reporting` (`NetWorthService`) y se abre al tocar el Hero del Dashboard. |
| **2** | **Gestor de plantillas reutilizables** | `./templates/new.tsx` | 🟢 Alta | Biyuyito ya soporta `QuickEntryTemplate` en `:feature:quickentry`; solo falta persistencia + pantalla CRUD. |
| **3** | **Analítica de cuotas / BNPL y tarjetas** | `./analytics/installments.tsx`, `./credit-cards/new.tsx`, catálogo `credits_*` (Cashea, Krece, Credimax, Creditotal, Lysto, Quoota, Rapikom) | 🟢 Alta | Construible sobre `:shared:recurring` + `DebtInfo` en `:shared:ledger`, sin crear un módulo nuevo. |
| **4** | **Tipos de cuenta diferenciados (corriente / ahorro / inversión / BNPL)** | `./accounts/savings.tsx`, `./accounts/investment.tsx`, catálogo de bancos/billeteras | 🟢 Alta | Extiende la visualización y plantillas de creación en `:feature:accounts` y `:feature:onboarding`. |
| **5** | **Importar y Exportar separados y legibles** | `./import.tsx`, `./export.tsx`, plugin `./plugins/with-backup-rules-replace` | 🟡 Media | Evoluciona `:feature:backup` y `:shared:reporting` (`export`) con flujo claro de CSV/reportes + backup cifrado + `allowBackup="false"`. |
| **6** | **Lista de compras conectada al gasto real** | `./shopping-list/product.tsx` | 🟡 Media | Utilidad de alto valor cotidiano en contextos inflacionarios/multimoneda; módulo ligero opcional. |
| **7** | **Perfil financiero, niveles de hábito y Novedades** | `./financial-profile/index.tsx`, `./financial-profile/levels.tsx`, `./whats-new.tsx` | 🟡 Media | Potencia a **Biyuyito** (`BiyuyoEmotes`) con métricas locales de salud financiera sin gamificación invasiva. |
| **8** | **Auth en nube, Open Banking, KYC y Paywall** | `./auth/*`, `./accounts/connect-bank.tsx`, `./paywall.tsx`, Didit SDK, RevenueCat | 🔴 Descartar | Contradice el principio core de Biyuyito (offline-first, privado, open source, sin cuentas externas). |

---

## 1. Desglose de balances (`balances/detail`)

### Problema UX que resuelve
El Hero del Dashboard en Biyuyito ([DashboardScreen.kt](file:///C:/Users/dloyo/Documents/dev/my-finances/feature/ledger/src/commonMain/kotlin/com/myfinances/feature/ledger/DashboardScreen.kt#L682-L780)) muestra una única cifra consolidada (`USD / EUR / USDT`) y el delta mensual. Cuando el usuario quiere entender **de dónde sale ese número** (cuánto está en bolívares, cuánto en dólares efectivo, cuánto en USDT, qué pesa cada cuenta y qué tasa se aplicó), hoy tiene que saltar manualmente a `Cuentas` y hacer cuentas mentales.

### Propuesta para Biyuyito
- **Entrada natural:** botón o tap en la fila de balance consolidado del Dashboard (manteniendo el tap en los pills `USD / EUR / USDT` para cambiar divisa y un chevron `Detalle →` para abrir `BalanceDetailRoute`).
- **Contenido de la vista (estética Nothing):**
  1. **Patrimonio neto total** con switch `Incluir deudas / Excluir deudas` (reutilizando `DebtFilter` ya implementado en `NetWorthService` dentro de `:shared:reporting`).
  2. **Distribución por moneda** (barra segmentada minimalista + lista `USD`, `VES`, `USDT`, `EUR` con monto original y equivalente convertido).
  3. **Desglose por tipo de cuenta** (Efectivo, Bancos, Ahorros, Inversión, Deudas/Cuotas).
  4. **Transparencia de tasa aplicada:** pie de página mono indicando la tasa BCV / P2P y su fecha de actualización (`:shared:exchange`).
- **Módulos involucrados:** `:shared:reporting` (ya existente) + nueva pantalla ligera en `:feature:reports` o `:feature:ledger`.

---

## 2. Gestor de plantillas de movimientos (`templates/new`)

### Problema UX que resuelve
Los gastos cotidianos son altamente repetitivos (café, pasaje, recarga Digitel/Movistar, gasolina, pago de internet, almuerzo). En Biyuyito, `QuickEntryScreen` ya recibe `templates: List<QuickEntryTemplate>` ([QuickEntryScreen.kt](file:///C:/Users/dloyo/Documents/dev/my-finances/feature/quickentry/src/commonMain/kotlin/com/myfinances/feature/quickentry/QuickEntryScreen.kt#L78)), pero no existe una pantalla para **crear, editar, reordenar o guardar un movimiento actual como plantilla**.

### Propuesta para Biyuyito
- **Tres puntos de entrada sin fricción:**
  1. En `QuickEntryScreen`: toggle/acción `"Guardar como plantilla"` al registrar un movimiento frecuente.
  2. En `TransactionDetailScreen`: acción secundaria `"Crear plantilla desde este movimiento"`.
  3. En `Configuración` o `Más` → `"Plantillas rápidas"`: lista CRUD para crear/editar/archivar plantillas (nombre, tipo, monto opcional o fijo, moneda, categoría, cuenta y nota).
- **Conexión con widgets:** permitir fijar tus plantillas favoritas como presets del `QuickEntryWidget` (hoy `SettingsScreen` ya tiene `widgetPresets` — unificar ambos conceptos elimina duplicidad mental para el usuario).

---

## 3. Analítica de cuotas / BNPL y tarjetas (`analytics/installments`, `credit-cards/new`)

### Problema UX que resuelve
En Venezuela y LatAm, los pagos en cuotas sin tarjeta de crédito tradicional (**Cashea, Krece, Credimax, Creditotal, Lysto, Quoota, Rapikom**) y las tarjetas de crédito generan un problema financiero muy concreto: **el saldo de hoy engaña porque parte de ese dinero ya está comprometido en cuotas de las próximas 2 a 6 quincenas**.

Una lista plana de transacciones recurrentes no responde la pregunta clave del usuario: *"¿Cuánto de mi próximo ingreso ya se lo comen las cuotas?"*.

### Propuesta para Biyuyito (sin crear un módulo extra)
Biyuyito ya tiene las dos piezas del dominio: `DebtInfo` en `:shared:ledger` y `RecurringTemplate` / `RecurringOccurrence` en `:shared:recurring`.

```mermaid
flowchart LR
    Wizard["Flujo: Compra en cuotas"] -->|"1. Inicial"| Ledger["LedgerEntry inmediato (:shared:ledger)"]
    Wizard -->|"2. N cuotas quincenales/mensuales"| Recurring["RecurringTemplate finito (:shared:recurring)"]
    Recurring -->|"Proyeccion por fecha"| View["Vista Cuotas y Compromisos"]
    View -->|"Total proximo mes + timeline"| Dashboard["Tarjeta Proximos pagos en Inicio"]
```

- **Asistente de compra en cuotas (`InstallmentPlan` sobre `:shared:recurring`):**
  - Campos: descripción, proveedor/cuenta (ej. `Cashea`, `Krece`, `Tarjeta`), monto total, inicial pagada hoy (opcional), número de cuotas restantes, periodicidad (`quincenal / cada 14 días` o `mensual`) y fecha de la primera cuota.
  - Al confirmar: registra la inicial como gasto hoy (si > 0) y genera las `N` ocurrencias pendientes en `:shared:recurring` con fecha exacta de vencimiento.
- **Vista de compromisos / cuotas (pestaña dentro de `Recurrentes` o `Reportes`):**
  - **Resumen superior:** total comprometido en los próximos 15 días, este mes y el mes siguiente.
  - **Progreso por compra:** barra simple `2 / 4 cuotas pagadas` + botón de **1 tap `"Marcar cuota pagada"`** (que materializa el movimiento en `:shared:ledger`).
  - **Proyección mensual:** cuánta carga de cuotas baja a medida que terminan los planes activos.

---

## 4. Cuentas especializadas y catálogo local (`accounts/savings`, `accounts/investment`)

### Problema UX que resuelve
Cuando todas las cuentas aparecen como una lista homogénea, el usuario mezcla **dinero líquido para gastar hoy** (bancos/efectivo/Pago Móvil) con **dinero que no debería tocar** (ahorros, fondo de emergencia, inversiones, USDT reservados).

### Propuesta para Biyuyito
- **Agrupación clara en `AccountsScreen` por rol financiero:**
  1. **Disponible / Operativo:** Efectivo, Bancos locales, Billeteras digitales.
  2. **Ahorro y Reserva:** Cuentas de ahorro y metas vinculadas (`:shared:goals`).
  3. **Inversión / Cripto:** Posiciones en USDT/cripto u otros instrumentos.
  4. **Crédito / Cuotas:** Tarjetas y líneas BNPL.
- **Plantillas locales al crear una cuenta (sin assets pesados ni logos con copyright):**
  - En lugar de cargar decenas de PNGs de terceros, usar **presets ligeros de texto + monograma tipográfico estilo Nothing** (ej. `[BN]` Banesco, `[MR]` Mercantil, `[BV]` BDV, `[BC]` BNC, `[PV]` Provincial, `[BM]` Bancamiga, `[CS]` Cashea, `[KR]` Krece, `[₮]` Binance/USDT, `[$]` Efectivo USD) que pre-seleccionan moneda sugerida (`VES` / `USD` / `USDT`) y tipo de cuenta.
  - Mantiene el APK ultraligero, 100% coherente con la estética dot-matrix Nothing y libre de derechos de marcas de terceros.

---

## 5. Portabilidad de datos clara (`import`, `export`) y reglas de backup

### Problema UX que resuelve
Hoy en Biyuyito la pantalla de backup se percibe como una herramienta técnica ("exportar/restaurar JSON"). Un usuario común distingue dos tareas distintas:
- **Exportar:** sacar un reporte legible (CSV/resumen mensual) para Excel/contador, o sacar un respaldo completo cifrado para cambiar de teléfono.
- **Importar:** restaurar un respaldo o traer movimientos desde un CSV de otra app / banco.

### Propuesta para Biyuyito
- **Reorganizar `BackupRoute` en dos tarjetas o pestañas explícitas (`Exportar` / `Importar`):**
  - **Exportar:**
    1. *Respaldo completo Biyuyito* (JSON cifrado AES-256-GCM con contraseña — ver [ux-patterns-share-intent-security.md](file:///C:/Users/dloyo/Documents/dev/my-finances/docs/ux-patterns-share-intent-security.md#L100-L120)).
    2. *Exportar movimientos a CSV* (rango de fechas + cuenta/perfil, usando `:shared:reporting` `export` + Android Share Sheet para enviar directo por correo/Drive).
  - **Importar:**
    1. *Restaurar respaldo completo* (con vista previa de conteos del `BackupManifest` antes del reemplazo atómico).
    2. *Importar CSV* (Fase 2: asistente de mapeo de columnas `fecha / descripción / monto / moneda` con detección básica de duplicados).
- **Higiene de sistema (detectado vía `./plugins/with-backup-rules-replace`):**
  - Corregir `android:allowBackup="true"` en [AndroidManifest.xml](file:///C:/Users/dloyo/Documents/dev/my-finances/androidApp/src/main/AndroidManifest.xml#L9) pasando a `android:allowBackup="false"` (o reglas explícitas `data_extraction_rules.xml` excluyendo bases de datos y preferencias sensibles) para evitar fugas silenciosas hacia Google Auto Backup.

---

## 6. Lista de compras conectada al gasto (`shopping-list/product`)

### Problema UX que resuelve
En economías multimoneda con precios cambiantes, la gente arma listas de mercado en WhatsApp o notas y luego calcula cuánto gastará en bolívares y dólares, perdiendo el vínculo con su presupuesto de supermercado.

### Propuesta para Biyuyito (utilidad diferenciadora, 100% offline)
- **Flujo minimalista en 3 pasos:**
  1. Crear una lista (ej. *"Mercado semana"*), vinculada opcionalmente a una categoría (`Supermercado`) y presupuesto del mes.
  2. Agregar ítems con cantidad y precio unitario en `USD` o `VES` — la cabecera muestra el **total estimado en tiempo real en ambas monedas** usando `:shared:exchange` y cuánto queda disponible del presupuesto de esa categoría.
  3. Al terminar de comprar, marcar ítems y pulsar **"Registrar compra en movimientos"** → abre `QuickEntryPrefill` con el total marcado, categoría y nota resumida (1 tap para guardar).
- **Decisión de arquitectura:** dejarla como slice opcional posterior (no bloquea el core financiero), modelada como feature independiente (`:feature:shopping` o sub-flujo ligero) sin ensuciar `:shared:ledger`.

---

## 7. Perfil financiero, hábitos y Novedades (`financial-profile`, `levels`, `whats-new`)

### Problema UX que resuelve
Muchas apps de finanzas muestran números fríos sin responder *"¿voy bien o mal este mes?"*. Además, cuando una app evoluciona rápido, el usuario no se entera de las utilidades nuevas (widgets, Share Intent, cuotas, filtros).

### Propuesta para Biyuyito (aprovechando a **Biyuyito** sin caer en gamificación infantil)
- **Pulso financiero local (calculado 100% on-device desde `:shared:reporting` + `:shared:budgets` + `:shared:goals`):**
  - 4 indicadores objetivos y accionables (sin cuentas en la nube ni rankings):
    1. **Tasa de ahorro del mes** (`(Ingresos - Gastos) / Ingresos`).
    2. **Disciplina de presupuesto** (% de presupuestos activos dentro de límite).
    3. **Carga de compromisos** (% del ingreso mensual comprometido en cuotas/recurrentes).
    4. **Constancia de registro** (días activos del mes o racha sin presión punitiva).
  - Acompañado por un emote contextual de **Biyuyito** (`BiyuyoEmotes`) que resume el estado del mes con un mensaje claro.
- **Hoja breve `"Qué hay de nuevo"` (`WhatsNewSheet`):**
  - Comparar `lastSeenAppVersionCode` en `AppPreferences` contra `BuildConfig.VERSION_CODE`.
  - Si el usuario actualizó (no en `FirstRun`), mostrar un `BiyuyoBottomSheet` descartable en 1 tap con 2–3 bullets de mejoras nuevas y acceso directo si aplica (ej. *"Probar bloqueo biométrico"*).

---

## 8. Qué descartar explícitamente (y por qué protege a Biyuyito)

| Capacidad presente en Rial | Por qué NO incorporarla en Biyuyito |
| :--- | :--- |
| **Autenticación / nube (`auth/*`, Google Sign-In, Firebase)** | Rompe la promesa offline-first y de privacidad total de Biyuyito; introduce costos de servidor y superficie de ataque. |
| **KYC / verificación de identidad (Didit, MediaPipe Vision, NFC)** | Solo existe para integraciones fintech/cripto reguladas; añade >10 MB nativos y permisos invasivos (cámara/NFC). |
| **Open Banking (`connect-bank`, `sync-info`)** | Alta fragilidad y dependencia de agregadores pagos; en Biyuyito el **Share Intent (`ACTION_SEND`)** resuelve el 80% de la comodidad con 0% de riesgo de credenciales bancarias. |
| **Suscripciones y paywalls (`paywall`, RevenueCat, Play Integrity)** | Biyuyito es un proyecto personal open source sin fines de lucro; mantenerlo libre de SDKs comerciales conserva su velocidad y ligereza. |
| **Módulos de desarrollo en release (`dev/*`)** | En Biyuyito mantener el catálogo dev aislado solo en builds `debug` (sin empaquetar en `release`). |

---

## Orden recomendado de adopción (integrado con la guía anterior)

Si se prioriza el **mayor salto de intuición con menor esfuerzo técnico**, el orden óptimo es:

1. **Quick Wins sobre lógica ya existente (sin nuevas tablas):**
   - `BalanceDetail` sobre `NetWorthService` (`:shared:reporting`).
   - Quick Actions + Lupa + Pago Móvil de 1 tap en `DashboardScreen` (ver [ux-patterns-share-intent-security.md](file:///C:/Users/dloyo/Documents/dev/my-finances/docs/ux-patterns-share-intent-security.md#L168-L216)).
   - `WhatsNewSheet` + `allowBackup="false"`.
2. **Productividad diaria (alto uso real):**
   - Gestor de `QuickEntryTemplate` + integración con presets de widgets.
   - Asistente de **Compras en cuotas (BNPL)** + vista de compromisos sobre `:shared:recurring`.
   - Presets locales de cuentas (monogramas estilo Nothing) + agrupación por tipo en `AccountsScreen`.
3. **Diferenciadores posteriores:**
   - Exportación CSV legible + Importación CSV.
   - Pulso financiero con **Biyuyito** (`financial-profile` local).
   - Lista de compras multimoneda conectada al presupuesto (`shopping-list`).
