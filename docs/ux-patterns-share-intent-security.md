# Guía de UX, Share Intent y `:shared:security` para Biyuyito

> **Propósito:** Documentar el diseño técnico de **Share Intent (`ACTION_SEND`)** y **`:shared:security` (gate biométrico/PIN + cifrado)** junto con un inventario honesto de principios de UX, organización de pantallas y utilidades observables para potenciar **Biyuyito** (`my-finances`) sin perder su identidad visual Nothing (`BiyuyoTheme` + `NothingSurfaceStyle`).
>
> **Alcance ético y técnico:** Las referencias externas parten únicamente de capacidades públicas observables (manifest, widgets, permisos, recursos públicos y patrones estándar de finanzas personales). No se extrae ni replica código propietario.

---

## Resumen ejecutivo (qué ataca cada bloque)

| Bloque | Problema actual en Biyuyito | Impacto UX / Seguridad | Módulos afectados |
| :--- | :--- | :--- | :--- |
| **1. Share Intent** | Registrar un pago móvil o transferencia bancaria exige abrir la app y teclear todo a mano. | Baja el registro de comprobantes a **1 tap de confirmación**. | `androidApp`, `:feature:quickentry` |
| **2. `:shared:security`** | Módulo vacío (`shared/security/README.md`), 8 DBs SQLite planas, backups JSON sin cifrar y `allowBackup="true"`. | Protege historial financiero en reposo, acceso y exportación. | `:shared:security`, `:shared:backup`, `androidApp`, 8 factories Room |
| **3. Organización UX y acciones** | El Dashboard no tiene botones de acción directa ni accesos a Pago Móvil, búsqueda o vencimientos; 9 pantallas viven enterradas en "Más". | Reduce taps en tareas diarias y mejora descubribilidad sin recargar el estilo Nothing. | `:feature:ledger`, `androidApp` (`BiyuyoShell`, `MoreMenuSheet`), widgets Glance |

---

## 1. Share Intent (`ACTION_SEND`) → `QuickEntry`

### Decisión de arquitectura

`MainActivity` ya tiene resuelta la mitad difícil: `parseLaunchAction(intent)` → `QuickEntryNavRoute` → `QuickEntryPrefill(mode, amount, currency, categoryName, accountName)`. El Share Intent solo agrega una **entrada nueva** a ese mismo contrato y un **parser puro KMP** sin dependencias de Android.

```mermaid
flowchart LR
    BankApp["App bancaria / WhatsApp / Galeria"] -->|"ACTION_SEND (text/plain o image/*)"| MainActivity["MainActivity (singleTop + onNewIntent)"]
    MainActivity -->|"Texto directo (Fase 1) / OCR on-device (Fase 2)"| Parser["SharedReceiptParser (KMP puro)"]
    Parser -->|"ParsedReceiptDraft"| Prefill["QuickEntryPrefill"]
    Prefill -->|"Abre modal pre-llenado"| QuickEntry["QuickEntryScreen (1 tap Guardar)"]
```

### Fase 1 — Texto compartido (`text/plain`, 100% offline, cero dependencias externas)

1. **`androidApp/src/main/AndroidManifest.xml`:**
   - Añadir `<intent-filter>` a `.MainActivity` para `android.intent.action.SEND` con `CATEGORY_DEFAULT` y `mimeType="text/plain"`.
   - Implementar `onNewIntent(intent: Intent)` en `MainActivity` (ya usa `launchMode="singleTop"`) para actualizar `launchActionState` cuando la app ya está abierta en memoria.
2. **Parser puro (`SharedReceiptParser` en `:feature:quickentry` `commonMain`):**
   - Entrada: `rawText: String`, `knownAccountNames: List<String>`.
   - Salida inmutable: `SharedReceiptDraft(amount: BigDecimal?, currency: CurrencyCode?, mode: QuickEntryMode?, reference: String?, suggestedAccountHint: String?, note: String)`.
   - Reglas de extracción iniciales (probadas con TDD en `commonTest`, nunca `Double`/`Float`):
     - **Montos y moneda:** detectar `Bs.`, `Bs`, `VES`, `USD`, `$`, `USDT`, `EUR`, `€` con normalización de separadores decimales latinoamericanos (`1.250,50` → `1250.50` y `1250.50` → `1250.50`).
     - **Referencia bancaria:** patrones `Ref`, `Referencia`, `Comprobante`, `Operación` → agregar automáticamente a `note`.
     - **Dirección (Gasto vs Ingreso):** heurística conservadora (`recibiste`, `abono` → `INCOME`; `pago`, `enviaste`, `transferencia`, `débito` → `EXPENSE`; si es ambiguo, default `EXPENSE`).
     - **Banco / cuenta sugerida:** matching por alias contra `knownAccountNames` (Banesco, Mercantil, BDV, BNC, Provincial, Bancamiga, Binance, Zelle, Cashea).
3. **Integración en `QuickEntryNavRoute`:**
   - Añadir `note: String? = null` a `QuickEntryNavRoute` y `QuickEntryPrefill` para llevar la referencia/resumen del comprobante.
   - Mostrar un chip sutil `"PRECARGADO DESDE COMPARTIR"` para que el usuario siempre revise y confirme antes de guardar (nunca guardar en silencio).

### Fase 2 — Captura / imagen compartida (`image/*`, opcional)

- Añadir `mimeType="image/*"` al `intent-filter`.
- Usar **ML Kit Text Recognition on-device** (procesamiento local, sin nube) en `androidApp` para extraer el texto plano de la captura del comprobante y pasarlo al **mismo** `SharedReceiptParser`.
- Respetar privacidad: la imagen se lee por `ContentResolver` en memoria y nunca se copia ni sube a servidores externos.

### Criterios de verificación (Share Intent)

- [ ] Compartir texto de Pago Móvil (formato `Bs. 1.450,00 Ref 8849201`) abre `QuickEntry` con `amount = 1450.00`, `currency = VES` y `note` con referencia.
- [ ] Compartir con la app cerrada (cold start) y con la app en segundo plano (`onNewIntent`) funciona igual.
- [ ] Un texto sin monto reconocible abre `QuickEntry` con la nota cargada y el campo monto listo, sin crashear.
- [ ] Si `:shared:security` está activo, el Share Intent pasa primero por el gate biométrico/PIN y luego entrega el draft pendiente.

---

## 2. `:shared:security` — Gate biométrico/PIN y cifrado

### Realidad arquitectónica actual (crítico antes de tocar código)

Al auditar `my-finances` aparecen **tres hechos concretos** que condicionan el diseño:

1. **8 bases de datos Room KMP independientes:** `:shared:ledger`, `:shared:categorization`, `:shared:exchange`, `:shared:sources`, `:shared:recurring`, `:shared:budgets`, `:shared:goals` y `:shared:onboarding` tienen cada una su `*DatabaseFactory.kt`.
2. **Room KMP usa `.setDriver(BundledSQLiteDriver())`**, no el antiguo `.openHelperFactory(...)`. El `SupportOpenHelperFactory` tradicional de SQLCipher **no es compatible directamente** con `.setDriver(...)`.
3. **`AndroidManifest.xml` tiene `android:allowBackup="true"`** (línea 9), y `:shared:backup` exporta JSON en texto plano (sin cifrar en v1).

### Estrategia incremental en 3 slices (≤ 400 líneas por PR)

#### Slice 1 — App Lock Gate (`:shared:security` + `androidApp`)

**Objetivo:** bloquear el acceso a la app (y ocultar contenido en multitarea) con biometría del sistema + PIN local de respaldo.

- **Dominio puro (`:shared:security/commonMain` — cero imports de Android):**
  - `SecuritySettings(lockEnabled: Boolean, biometricEnabled: Boolean, autoLockTimeoutSeconds: Int, hideInRecents: Boolean)`
  - `LockState` (`Unlocked`, `Locked(biometricAvailable: Boolean, remainingAttempts: Int, lockedUntilEpochMs: Long?)`)
  - Puertos:
    - `SecurityPreferencesPort` (lee/persiste configuración y hash/salt del PIN)
    - `BiometricAuthPort` (solicita autenticación biométrica nativa)
    - `PinHasherPort` (derivación lenta con **PBKDF2WithHmacSHA256**, ≥ 100,000 iteraciones + salt aleatorio de 16 bytes; nunca SHA-256 plano)
- **Adaptadores Android (`:shared:security/androidMain` + `androidApp`):**
  - `AndroidBiometricAuthenticator` usando `androidx.biometric:biometric` (`BIOMETRIC_STRONG or BIOMETRIC_WEAK`, con `FragmentActivity` en lugar de `ComponentActivity` para `MainActivity`).
  - `KeystoreSecurityStorage`: guarda el salt/hash del PIN en archivo cifrado con llave **AES-256-GCM** en Android Keystore.
  - `ProcessLifecycleOwner` para detectar paso a background y activar el bloqueo al superar `autoLockTimeoutSeconds` (0s / 30s / 1m / 5m).
  - `WindowManager.LayoutParams.FLAG_SECURE` configurable desde Settings cuando `hideInRecents = true` (bloquea screenshots y vista previa en apps recientes).
  - **`AndroidManifest.xml`:** cambiar `android:allowBackup="false"` (o agregar `android:dataExtractionRules` excluyendo `.db` y preferencias de seguridad).
- **Integración UI:**
  - En `MainActivity`, envolver el contenido de `StartupState.Ready` con un `SecurityGateOverlay` cuando `LockState is Locked` (manteniendo el fondo `nothingDotMatrixBackground` y `BiyuyoTheme`).
  - En `SettingsScreen`, activar la fila `SecurityRow()` que hoy está en placeholder.

#### Slice 2 — Backups cifrados (`:shared:backup` + `:shared:security`)

**Objetivo:** proteger los backups exportados vía SAF antes de salir del dispositivo.

- **Formato de sobre (`EncryptedBackupEnvelope` v2):**
  ```json
  {
    "format": "biyuyito-encrypted-backup",
    "version": 1,
    "kdf": "PBKDF2-HMAC-SHA256",
    "iterations": 210000,
    "saltBase64": "...",
    "ivBase64": "...",
    "ciphertextBase64": "..."
  }
  ```
- **Cifrado:** **AES-256-GCM** (confidencialidad + autenticación de integridad; cualquier manipulación falla al descifrar).
- **UX en `BackupScreen`:** permitir elegir "Backup cifrado (recomendado)" pidiendo frase de paso + confirmación, manteniendo lectura compatible de backups v1 en texto plano para no romper restauraciones existentes.

#### Slice 3 — Cifrado SQLite en reposo para las 8 bases Room KMP

**Objetivo:** que ningún archivo `.db` en `/data/data/com.myfinances.android/databases/` quede legible en claro.

- **Gestión de llave (DEK / KEK):**
  - Generar una **DEK aleatoria de 256 bits** al primer arranque.
  - Envolver la DEK con una **KEK no exportable en Android Keystore** (`AES/GCM/NoPadding`) y guardar solo el blob envuelto (`wrapped_dek`, `iv`).
  - Nunca derivar la llave de la BD directamente del PIN (cambiar el PIN no debe obligar a re-cifrar las 8 bases de datos).
- **Opciones de integración con Room KMP (tradeoff técnico explícito):**

| Opción | Cómo funciona | Ventaja | Tradeoff |
| :--- | :--- | :--- | :--- |
| **A. Driver `SQLiteDriver` sobre SQLCipher Android** *(Recomendada)* | Crear un `DatabaseDriverProvider` en `:shared:security` que entregue un `SQLiteDriver` cifrado (SQLCipher 4.x) inyectado por Koin a los 8 `*DatabaseFactory.kt`. | Conserva la arquitectura Room KMP actual (`.setDriver(...)`) y mantiene los tests JVM/Robolectric intactos usando `AndroidSQLiteDriver`. | Requiere un adaptador delgado entre `SQLiteDriver` y SQLCipher Android y ~5–6 MB extra de binario nativo (`libsqlcipher.so`). |
| **B. Cifrado solo a nivel de App Lock + Backups cifrados** | Depender del cifrado de disco de Android (FBE) para las `.db` locales y cifrar los backups exportados + bloquear acceso con Biometría/PIN. | 0 MB de binario nativo extra y cero riesgo de migración de 8 DBs. | En dispositivos rooteados o con extracción de `/data/data`, las `.db` siguen en SQLite estándar. |

- **Regla obligatoria de migración (si se implementa Opción A):**
  - Antes de abrir una `.db` existente con SQLCipher, detectar cabecera `"SQLite format 3\u0000"`.
  - Migrar atómicamente con `sqlcipher_export` a un archivo temporal `*.db.enc`, verificar apertura con `PRAGMA integrity_check` y **solo entonces** reemplazar el archivo original (respetando la regla de `AppDatabaseFactory.kt`: **cero `fallbackToDestructiveMigration`**).

### Criterios de verificación (`:shared:security`)

- [ ] `AGENTS.md` y `shared/security/README.md` actualizados al dejar de ser placeholder.
- [ ] Tests unitarios en `:shared:security` para hashing de PIN, bloqueo por intentos fallidos y timeouts de auto-bloqueo.
- [ ] `android:allowBackup="false"` aplicado en `AndroidManifest.xml`.
- [ ] Migración de prueba en frío (DB plana → DB cifrada) preserva 100% de cuentas y movimientos sin pérdida.

---

## 3. Principios UX, inventario de utilidades y huecos detectados en Biyuyito

### Contraste honesto: lo que Biyuyito ya hace mejor vs dónde pierde intuición

**Fortalezas propias de Biyuyito (NO tocar ni diluir):**
- Identidad visual Nothing inconfundible (`nothingDotMatrixBackground`, `NothingSurfaceStyle`, tipografía mono, cero ruido visual).
- Arquitectura offline-first real (6 permisos vs 38, sin SDKs de tracking/KYC/paywalls).
- Multi-perfil en el header (`ProfileSwitcherSheetContent`) y balance consolidado con cambio de moneda `USD / EUR / USDT`.
- Widgets Glance nativos interactivos (`QuickEntryWidget`, `ConverterWidget`, `PrivacyBalanceWidget`).

**Por qué hoy se siente "menos intuitiva" o con "botones faltantes" (evidencia directa del código):**

| Hallazgo en Biyuyito hoy | Archivo / Evidencia | Qué resuelve el patrón UX en apps maduras (como Rial) |
| :--- | :--- | :--- |
| **Sin botones de acción directa en el Hero del Dashboard** | `DashboardScreen.kt` — bajo el balance solo aparece la línea `MES ... · BCV ...`. | Una fila compacta de **3–4 acciones rápidas** justo debajo del balance (*Gasto*, *Ingreso*, *Transferir*, *Pago Móvil / Copiar*) evita adivinar qué hace el `+` y elimina el paso extra de cambiar el dropdown `Gasto ▾` dentro de `QuickEntry`. |
| **Tus datos de Pago Móvil no tienen acceso de 1 tap** | `MainActivity.kt` L115 ya persiste `pagoMovilProfiles`, pero el Dashboard no expone un botón para mostrarlos/copiarlos. | En uso diario en Venezuela, copiar tus datos de Pago Móvil para cobrar es tan frecuente como registrar un gasto. Un botón compacto `"Mis datos"` / `"Cobrar"` en el Dashboard (que abre un bottom sheet con 1 tap para copiar texto listo para WhatsApp) agrega utilidad inmediata. |
| **Búsqueda de movimientos escondida** | `BiyuyoShell.kt` L186 — el dock tiene `Inicio`, `Cuentas`, `+`, `Conversor`, `Más`; `Movimientos` solo se alcanza haciendo scroll hasta `"Ver todos"`. | Un icono de **lupa (`Search`) en el header del Dashboard** (al lado del ojo de privacidad) da acceso en 1 tap a `Movimientos` con el foco listo para filtrar por texto, categoría, cuenta o etiqueta. |
| **9 pantallas enterradas en el menú "Más" sin señales en el Home** | `MoreMenuSheet.kt` — `Presupuestos`, `Metas`, `Recurrentes`, `Reportes`, `Categorías`, `Fuentes`, `Tasas`, `Backup`, `Configuración`. | El Dashboard debería incluir **módulos resumidos tocables (glanceable cards)** cuando tienen datos activos: (1) **Próximos pagos** (los siguientes 2–3 vencimientos de `:shared:recurring`, tocable hacia `Recurrentes`), y (2) **Pulso de presupuesto del mes** (barra de progreso global de `:shared:budgets`, tocable hacia `Presupuestos`). |
| **Privacidad no es global** | `DashboardScreen.kt` L590 — `privacyHidden` es un `rememberSaveable` local de pantalla. | Subir el estado de privacidad a `AppPreferences` para que el ojo oculte montos consistentemente en `Inicio`, `Cuentas`, `Movimientos`, `Reportes` y `PrivacyBalanceWidget`. |
| **Sin flujo guiado de compras en cuotas (BNPL)** | Rial incluye catálogo explícito de créditos en cuotas locales (Cashea, Krece, Credimax, Creditotal, etc.) y vista dedicada de pagos/tarjetas. | Biyuyito ya tiene `DebtInfo` + `:shared:recurring`. Un flujo de **"Compra en cuotas"** (monto total, inicial, N cuotas, frecuencia quincenal/mensual) que genere automáticamente el gasto inicial + las ocurrencias futuras en `:shared:recurring` cubre todo el caso de uso BNPL sin crear un módulo nuevo. |
| **Catálogo visual de bancos/billeteras al crear cuenta** | Al crear una cuenta en Biyuyito, todo parte de texto libre genérico. | Un selector rápido de **plantillas de cuenta** (Efectivo, Banco local, Billetera digital, Cripto/USDT, BNPL/Cuotas) con presets de moneda y color/icono acelera el onboarding y hace la pantalla `Cuentas` escaneable al instante. |
| **Onboarding sin vista previa de valor** | Rial comunica sus 7 capacidades clave en stories breves (`registra`, `calculadora`, `control`, `presupuesto`, `metas`, `pagos`, `tarjetas`). | Mantener tu flujo corto con Biyuyito, asegurando que el usuario descubra desde el primer día el **conversor rápido**, los **widgets** y el **registro rápido**. |

---

## 4. Mapa sugerido de organización de pantallas (respetando estética Nothing)

### Distribución recomendada del Dashboard (`Inicio`)

```text
┌─────────────────────────────────────────────┐
│ [BY] Perfil ▾             [🔍]  [👁]        │  ← Header: Perfil + Buscar movimientos + Privacidad global
├─────────────────────────────────────────────┤
│ BALANCE CONSOLIDADO · DIC 2026 [USD|EUR|₮]  │
│ $ 1,420.50                                  │  ← Hero dot-matrix (tap cambia moneda)
│ MES +$ 210.00  ·  BCV $ 54.20               │
│                                             │
│ [ − Gasto ] [ + Ingreso ] [ ⇄ Transf ] [📋] │  ← Fila de 4 acciones primarias (4º: Mis datos Pago Móvil)
├─────────────────────────────────────────────┤
│ ⚠ ALERTA DE SALDO MÍNIMO (solo si aplica)   │  ← Ya existe
├─────────────────────────────────────────────┤
│ PRÓXIMOS PAGOS (Recurrentes / Cuotas)   →   │  ← Nuevo resumen compacto (top 2 próximos vencimientos)
├─────────────────────────────────────────────┤
│ PRESUPUESTO DEL MES  62% usado          →   │  ← Nuevo resumen compacto (solo si hay presupuestos activos)
├─────────────────────────────────────────────┤
│ TASAS EN VIVO (BCV / USDT)              →   │  ← Ya existe → abre Conversor
├─────────────────────────────────────────────┤
│ MOVIMIENTOS RECIENTES          Ver todos →  │  ← Ya existe
└─────────────────────────────────────────────┘
  [ Inicio ] [ Cuentas ] ( + ) [ Tasas ] [ Más ]
```

### Organización del menú "Más" (`MoreMenuSheet`)

Agrupar visualmente (o mantener en 2 bloques claros dentro del grid 3×3) por frecuencia de uso para reducir carga cognitiva:
- **Planificación (fila 1):** `Presupuestos`, `Metas`, `Recurrentes`
- **Análisis y estructura (fila 2):** `Reportes`, `Categorías`, `Fuentes`
- **Sistema (fila 3):** `Tasas`, `Backup`, `Configuración` *(con acceso a Seguridad / Icono de app)*

---

## 5. Roadmap sugerido por slices (orden de mayor retorno)

1. **Slice UX-1 — Quick Actions + Search + Privacidad global en Dashboard:** fila de 4 acciones (`Gasto`, `Ingreso`, `Transferir`, `Pago Móvil`), lupa en header hacia `Movimientos` y `privacyHidden` persistido en `AppPreferences`.
2. **Slice SEC-1 — `:shared:security` (App Lock Gate):** biometría + PIN PBKDF2 + auto-bloqueo + `FLAG_SECURE` + `allowBackup="false"`.
3. **Slice UX-2 — Share Intent (`ACTION_SEND` `text/plain`):** `SharedReceiptParser` en KMP + `onNewIntent` en `MainActivity` → `QuickEntryPrefill`.
4. **Slice UX-3 — Glanceable Dashboard Cards:** tarjetas compactas de `Próximos pagos` (`:shared:recurring`) y `Presupuesto del mes` (`:shared:budgets`) + widget Glance de próximos vencimientos.
5. **Slice SEC-2 — Backups cifrados (`:shared:backup`):** sobre AES-256-GCM con contraseña en exportación/restauración SAF.
6. **Slice UX-4 — Flujo de compras en cuotas (BNPL) + plantillas de cuentas:** asistente sobre `:shared:recurring` para compras en cuotas (quincenales/mensuales) sin duplicar arquitectura.
7. **Slice SEC-3 — Cifrado SQLite en reposo:** `EncryptedSQLiteDriver` centralizado con DEK envuelta en Keystore + migración verificada para las 8 bases Room KMP.

---

## 6. Apéndice: Mapa de pantallas observables y utilidades UX adicionales

> Para el análisis detallado de cada una de estas utilidades, su priorización y cómo encajarlas en los módulos KMP de Biyuyito, ver el informe dedicado: [`docs/rial-ux-utilities-report.md`](./rial-ux-utilities-report.md).

> Obtenido únicamente desde metadatos públicos (`assets/app.config`) y nombres de rutas Expo Router presentes en la tabla de cadenas del bundle (Hermes bytecode v98, `magic c61fbc03c103191f`), sin desensamblar ni extraer código propietario.

### Agrupación funcional de las 33 rutas Expo Router detectadas

| Dominio funcional | Rutas detectadas | Qué aporta como idea de UX para Biyuyito |
| :--- | :--- | :--- |
| **Home y balances** | `./(tabs)/index.tsx`, `./balances/detail.tsx` | Pantalla dedicada de **desglose de balances** (patrimonio por moneda y cuenta) tocable desde el Hero del Dashboard. |
| **Cuentas especializadas** | `./accounts/index.tsx`, `savings.tsx`, `investment.tsx`, `connect-bank.tsx`, `sync-info.tsx` | Diferenciar visualmente tipos de cuenta (corriente, ahorro, inversión, BNPL) sin necesitar Open Banking. |
| **Cuotas y tarjetas** | `./analytics/installments.tsx`, `./credit-cards/new.tsx` | Vista dedicada de **compromisos en cuotas** (cuánto debes este mes y los próximos en Cashea/Krece/tarjetas). |
| **Planificación diaria** | `./budgets/edit.tsx`, `./goals/new.tsx`, `./categories/index.tsx`, `./currency/rates.tsx` | Flujos ya cubiertos por Biyuyito; la diferencia clave está en exponer accesos directos desde `Inicio`. |
| **Utilidades de productividad** | `./templates/new.tsx`, `./shopping-list/product.tsx` | **Gestor de plantillas** (Biyuyito ya tiene `QuickEntryTemplate`, falta pantalla de creación/edición) y **lista de compras** con conversión a gasto real. |
| **Portabilidad de datos** | `./import.tsx`, `./export.tsx` | Separar **importar** (CSV / backup) y **exportar** (reportes CSV/PDF + backup cifrado) como acciones claras y visibles. |
| **Retención y hábito** | `./financial-profile/index.tsx`, `levels.tsx`, `./whats-new.tsx` | **Perfil financiero / niveles de hábito** (ideal para aprovechar a **Biyuyito** y sus emotes) + hoja breve de novedades al actualizar. |
| **Auth / Cloud / Monetización** | `./auth/*`, `./paywall.tsx`, `./settings/subscription.tsx` | **No aplica a Biyuyito** (offline-first, open source, sin cuentas en la nube ni paywall). |

### Nota sobre la prueba de REA

- **Lo que REA resolvió end-to-end:** conexión ADB, extracción con SHA-256 (`pull_adb_package`), inventario/extracción selectiva (`open_binary`, `inspect_artifact`, `extract_artifact`) y decompilación JADX completa de Kotlin/Compose (Biyuyito).
- **Límite comprobado en vivo:** `analyze_javascript_application` rechazó `assets/index.android.bundle` con `unsupported_target` porque está compilado en **bytecode binario de Hermes v98**, no JS plano — REA reporta explícitamente el límite en vez de inventar análisis.

