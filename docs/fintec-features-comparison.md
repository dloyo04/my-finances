# Análisis de Features de Fintec para My-Finances

> **Fecha:** 2026-07-30
> **Propósito:** Comparar las funcionalidades del proyecto web Fintec (`C:\Users\dloyo\Documents\dev\fintec`) con My-Finances, evaluando qué comportamientos, lógica e ideas podemos incorporar.
> **Stack Fintec:** Next.js 16 + TypeScript + Supabase (PostgreSQL) + Tailwind
> **Stack My-Finances:** Kotlin + KMP + Compose + Room (SQLite) + Hexagonal Architecture

---

## Índice

1. [Fee opcional en transferencias](#1-fee-opcional-en-transferencias)
2. [Simulación por banco (Binance Adjustment)](#2-simulación-por-banco-binance-adjustment)
3. [API de tasas externas (BCV, Binance)](#3-api-de-tasas-externas-bcv-binance)
4. [Comparación BCV vs Binance](#4-comparación-bcv-vs-binance)
5. [Rate Freshness Policy](#5-rate-freshness-policy)
6. [Tags en transacciones](#6-tags-en-transacciones)
7. [Balance Alerts](#7-balance-alerts)
8. [Unique constraint en budgets](#8-unique-constraint-en-budgets)
9. [Debt Mode y módulo de Deudas](#9-debt-mode-y-módulo-de-deudas)
10. [Metas de Ahorro (Goals)](#10-metas-de-ahorro-goals)
11. [Transacciones Recurrentes](#11-transacciones-recurrentes)
12. [Presupuestos (Budgets)](#12-presupuestos-budgets)
13. [Reportes y Analítica](#13-reportes-y-analítica)
14. [Backup / Restore y Exportaciones](#14-backup--restore-y-exportaciones)

---

## Clasificación de Recomendación

| Prioridad | Significado |
|:---------:|-------------|
| 🟢 **Recomendado** | Alto valor, bajo esfuerzo, diferencias notables para el usuario |
| 🟡 **Considerar** | Buen valor, pero requiere más esfuerzo o no aplica directamente |
| 🔴 **Baja prioridad** | Depende del mercado objetivo o valor marginal |

---

## 1. Fee opcional en transferencias

**Recomendación:** 🔴 Baja prioridad

### ¿Qué hace Fintec?

El campo `feeMinor` en `Transfer` representa una comisión bancaria que te cobraron al hacer una transferencia entre cuentas. Ejemplo: transferís $100 de tu cuenta del Banco A a tu cuenta del Banco B y el banco te cobra $2 de comisión.

### Implementación en Fintec

**Modelo (`types/domain.ts`):**
```typescript
export interface Transfer {
  id: string;
  fromTransactionId: string;
  toTransactionId: string;
  feeMinor?: number; // Fee in base currency (minor units)
  exchangeRate?: number;
  createdAt: string;
}
```

**Base de datos (PostgreSQL):**
```sql
ALTER TABLE transfers ADD COLUMN fee_minor BIGINT;  -- nullable, opcional
```

**API (`app/api/transfers/route.ts`):** El DTO `CreateTransferDTO` también tiene `feeMinor?: number`.

### Estado actual en Fintec

El fee está **definido en los tipos y en el schema de BD**, pero **no se usa activamente**:
- El mapeo Supabase funciona (fee_minor ↔ feeMinor)
- La UI de transferencias NO tiene campo para fee
- El motor de cálculo `exchange-calculations.ts` no lo considera

### Situación en My-Finances

My-Finances ya tiene `CreateTransferUseCase` que maneja transferencias entre cuentas con soporte multi-moneda (rate explícito o destinationAmount). No tiene campo de fee.

### ¿Deberíamos implementarlo?

**No por ahora.** El fee tiene sentido cuando:
1. Transferís entre bancos que cobran comisión
2. Usás métodos de pago con fee (Zelle, PayPal, etc.)

Para finanzas personales básicas, la mayoría de las transferencias entre cuentas propias no tienen comisión. Se puede agregar en v1.5+.

**Referencia en Fintec:** `C:\Users\dloyo\Documents\dev\fintec\types\domain.ts` — interfaz `Transfer`

---

## 2. Simulación por banco (Binance Adjustment)

**Recomendación:** 🔴 Baja prioridad (solo si apuntás al mercado venezolano)

### ¿Qué es?

Un **motor de ajuste puro** (zero live API calls, integer math) que simula cómo varía la tasa de Binance P2P según el **banco** y el **monto**. Específico del mercado venezolano donde el tipo de cambio en Binance P2P depende de qué banco uses para transferir.

### Implementación en Fintec

**Archivo completo (`lib/binance-adjustment.ts`):**

```typescript
export type BankId = 'mercantil' | 'banesco' | 'provincial' | 'paypal' | 'zelle' | 'other';
export type Side = 'BUY' | 'SELL';
export type AmountTier = 'small' | 'medium' | 'large';

// Offsets en basis points (1 BP = 0.01%)
const BANK_OFFSETS_BP: Record<BankId, { buy: number; sell: number }> = {
  mercantil:  { buy: 100, sell: -100 },   // +1% al comprar, -1% al vender
  banesco:    { buy: 0,   sell: 0 },       // Baseline, sin ajuste
  provincial: { buy: 50,  sell: -50 },     // +0.5% al comprar, -0.5% al vender
  paypal:     { buy: 200, sell: -200 },    // +2% al comprar (el más caro)
  zelle:      { buy: 150, sell: -150 },    // +1.5%
  other:      { buy: 0,   sell: 0 },
};

// Tiers de monto
const TIER_SMALL_MAX = 50000;     // ≤ $500
const TIER_MEDIUM_MAX = 200000;   // ≤ $2000
// > $2000 = large

const TIER_OFFSETS_BP: Record<AmountTier, number> = {
  small: 0,     // sin ajuste
  medium: 25,   // +0.25%
  large: 50,    // +0.5%
};

// Cálculo final
export function calculateAdjustedRate(
  baseRateMinor: number,
  side: Side,
  bank: BankId,
  amountMinor: number
): number {
  const bankOffset = getBankOffset(bank, side);
  const tier = getAmountTier(amountMinor);
  const totalBp = bankOffset + TIER_OFFSETS_BP[tier];
  const scaled = baseRateMinor * (10000 + totalBp);
  return Math.max(0, Math.round(scaled / 10000));
}
```

**Ejemplo práctico:** Tasa base 79.000 Bs/USD, comprando con Mercantil por $500:
- Bank offset: +100 BP
- Tier offset: 0 (small)
- Total: 100 BP = 1%
- Tasa ajustada: 79.000 × (10000 + 100) / 10000 = **79.790 Bs/USD**

### Safe Fallback

```typescript
export function withSafeFallback(rateMinor: number, isStale: boolean): number {
  if (!isStale) return rateMinor;
  if (rateMinor >= 70000 && rateMinor <= 90000) return rateMinor;
  return SAFE_FALLBACK_RATE; // 77000
}
```

### ¿Deberíamos implementarlo?

**Solo si apuntás al mercado venezolano.** Si My-Finances es para uso global, esta feature no aplica. Sin embargo, la **arquitectura de múltiples fuentes de cotización** que ya tenés en `exchange` (`DefaultExchangeRateSources` con BCV, Paralelo, Binance, EUR BCV) es exactamente lo que necesitás si querés soportar Venezuela.

**Referencia en Fintec:** `C:\Users\dloyo\Documents\dev\fintec\lib\binance-adjustment.ts`

---

## 3. API de tasas externas (BCV, Binance)

**Recomendación:** 🔴 Baja prioridad (depende del mercado)

### ¿Qué expone Fintec?

Fintec tiene dos endpoints REST públicos para consumir tasas de cambio:

**`GET /api/bcv-rates`:**
```json
{
  "success": true,
  "data": {
    "usd": 92.50,
    "timestamp": "2026-07-02T10:00:00Z",
    "source": "bcv-scrape"
  },
  "cached": true,
  "cacheAge": 3600,
  "fallback": false
}
```

**`GET /api/binance-rates`:**
```json
{
  "success": true,
  "data": {
    "usdt_ves": 92.80,
    "sell_min/avg/max": [92.50, 93.00, 93.50],
    "buy_min/avg/max": [91.50, 92.00, 92.50],
    "prices_used": 25,
    "lastUpdated": "2026-07-02T10:00:00Z"
  },
  "cached": true,
  "cacheAge": 1800
}
```

### Pipeline de scrape

1. Busca en BD la última tasa
2. Si está fresca (< 2h), la devuelve directo
3. Si está vieja, intenta un **live scrape** del BCV o Binance
4. Si el scrape funciona: persiste y devuelve dato fresco
5. Si falla: devuelve el dato viejo con `stale: true`
6. Si no hay datos: `503` con `fallback: true`

**Scrapers con 3 estrategias de parsing para BCV:**
1. Selectores CSS conocidos del HTML
2. DOM traversal (busca `<strong>` tags)
3. Regex fallback como última línea

### ¿Deberíamos implementarlo?

My-Finances es **offline-first**. No podés depender de una API externa. Pero sí podrías:
- Mantener `ExchangeRateSource` con implementación **manual** (el usuario ingresa la tasa)
- Agregar una **implementación remota opcional** que sincronice cuando haya conexión
- Usar las APIs de Fintec como fuente externa si el usuario tiene conexión

**Tu módulo `exchange` ya está preparado** — tiene `ExchangeRateSource`, `ExchangeRateQuote`, `DefaultExchangeRateSources` y `ExchangeRateService` puro.

**Referencia en Fintec:**
- `C:\Users\dloyo\Documents\dev\fintec\app\api\bcv-rates\route.ts`
- `C:\Users\dloyo\Documents\dev\fintec\app\api\binance-rates\route.ts`
- `C:\Users\dloyo\Documents\dev\fintec\lib\scrapers\bcv-scraper.ts`
- `C:\Users\dloyo\Documents\dev\fintec\lib\scrapers\binance-scraper.ts`

---

## 4. Comparación BCV vs Binance

**Recomendación:** 🔴 Baja prioridad (específico Venezuela)

### ¿Qué hace Fintec?

Calcula y formatea la **diferencia porcentual** entre la tasa oficial del BCV y la tasa de Binance P2P, con color coding visual.

### Implementación (`lib/rate-comparison.ts`)

```typescript
export interface RateComparison {
  bcvRate: number;
  binanceRate: number;
  percentageDifference: number;
  absoluteDifference: number;
  isBCVHigher: boolean;
  comparisonText: string;
}

export function calculateRateDifference(bcvRate: number, binanceRate: number): RateComparison {
  const absoluteDifference = Math.abs(bcvRate - binanceRate);
  const percentageDifference = ((absoluteDifference / Math.min(bcvRate, binanceRate)) * 100);
  const isBCVHigher = bcvRate > binanceRate;

  let comparisonText = '';
  if (isBCVHigher) {
    comparisonText = `BCV es ${percentageDifference.toFixed(1)}% más alto que Binance`;
  } else {
    comparisonText = `Binance es ${percentageDifference.toFixed(1)}% más alto que BCV`;
  }

  return { bcvRate, binanceRate, percentageDifference, absoluteDifference,
           isBCVHigher, comparisonText };
}
```

Funciones adicionales:
- `calculateAverageRateDifference()` — usa el promedio de sell/buy de Binance
- `calculateEurUsdRateDifference()` — comparación EUR/BCV vs USD/Binance
- `formatPercentageDifference()` — formatea con signo `+/-`
- `getPercentageColorClass()` — clases Tailwind (verde/alerta)
- `getPercentageIcon()` — `TrendingUp` o `TrendingDown`

**Concepto clave:** Usa `Math.min` como denominador para que el % sea conservador (usa la tasa más baja como base).

### ¿Deberíamos implementarlo?

**Solo si soportás múltiples fuentes de cotización.** La idea general de comparar fuentes es buena, pero la implementación específica BCV vs Binance es para Venezuela.

**Referencia en Fintec:** `C:\Users\dloyo\Documents\dev\fintec\lib\rate-comparison.ts`

---

## 5. Rate Freshness Policy

**Recomendación:** 🟡 Considerar — buena práctica si tenés tasas externas

### ¿Qué es?

Un sistema que clasifica qué tan actualizada está una tasa de cambio y determina si se puede usar para display, conversiones, o nada.

### Implementación en Fintec

**Estados de freshness (`lib/rates/freshness-types.ts`):**
```typescript
export type RateFreshness = 'fresh' | 'stale-warning' | 'incident' | 'hard-failure';
```

**Ventanas configurables (`lib/rates/freshness-config.ts`):**
```typescript
const DEFAULT_FRESHNESS_THRESHOLDS = {
  freshWindowMs: 24 * HOUR_MS,           // 24h → 'fresh'
  incidentWindowMs: 48 * HOUR_MS,        // 48h → 'stale-warning'
  hardFailureWindowMs: 7 * 24 * HOUR_MS, // 7d  → 'incident'
  // > 7d → 'hard-failure'
};
```

**Policy (`lib/rates/freshness-policy.ts`):**
```typescript
export class FreshnessPolicy {
  static evaluate({ timestamp, now, thresholds }): FreshnessEvaluation {
    if (timestamp === null || undefined) return hardFailure('missing-rate');
    const ageMs = now.getTime() - timestampMs;
    if (ageMs <= thresholds.freshWindowMs)
      return { freshness: 'fresh', stale: false };
    if (ageMs <= thresholds.incidentWindowMs)
      return { freshness: 'stale-warning', stale: true };
    if (ageMs <= thresholds.hardFailureWindowMs)
      return { freshness: 'incident', stale: true };
    return { freshness: 'hard-failure', stale: true, fallbackReason: 'hard-stale' };
  }
}
```

**Usability Policy — lo más importante:**
```typescript
// fresh y stale-warning: usable para todo
// incident: display con warning, NO para conversiones
// hard-failure: solo display, no conversiones
```

### ¿Por qué es importante?

Una tasa de hace 3 días puede dar resultados de conversión **muy errados**. La policy te protege: "mostrala, pero no la uses para cálculos".

### Situación en My-Finances

My-Finances no tiene estas policy porque `ExchangeRateService` es **100% puro** — recibe las quotes como parámetro, no decide sobre freshness. La freshness sería responsabilidad de quien **provee** las quotes.

### ¿Deberíamos implementarlo?

**Sí, como concepto.** Podrías tener un `RateFreshnessPolicy` que evalúe la edad de una `ExchangeRateQuote` y decida si es usable. Especialmente importante para el modo offline donde las tasas pueden quedar desactualizadas por días.

**Referencia en Fintec:**
- `C:\Users\dloyo\Documents\dev\fintec\lib\rates\freshness-types.ts`
- `C:\Users\dloyo\Documents\dev\fintec\lib\rates\freshness-config.ts`
- `C:\Users\dloyo\Documents\dev\fintec\lib\rates\freshness-policy.ts`

---

## 6. Tags en transacciones

**Recomendación:** 🟢 **Recomendado**

### ¿Qué hace Fintec?

Las transacciones pueden tener **tags** (etiquetas) como metadata adicional para filtrar y buscar. Ejemplo: `["urgente", "recurrente", "trabajo"]`.

### Implementación en Fintec

**Modelo (`types/domain.ts`):**
```typescript
export interface Transaction {
  // ...
  tags?: string[];
}
```

**En Supabase:** se almacena como array de PostgreSQL (`TEXT[]`) con el operador `overlaps` para búsqueda.

**En la UI:** input de texto separado por comas que se convierte a array:
```typescript
tags: formData.tags
  ? formData.tags.split(',').map(tag => tag.trim()).filter(Boolean)
  : [],
```

**Filtro en BD (Supabase):**
```typescript
if (filters.tags && filters.tags.length > 0) {
  query = query.overlaps('tags', filters.tags);
}
```

**Filtro en cliente:**
```typescript
filtered = filtered.filter(t =>
  t.tags?.some(tag => tags.includes(tag))
);
```

### ¿Deberíamos implementarlo?

**Totalmente.** Los tags son:
- **Fáciles de implementar** — una columna TEXT en `LedgerEntry` con formato serializado (JSON array o delimitado por comas)
- **Poderosos** — permiten filtrado y organización ad-hoc sin crear categorías
- **Flexibles** — el usuario los inventa sobre la marcha

En My-Finances se implementaría como:
```kotlin
// En LedgerEntryEntity
val tags: String?  // "urgente,trabajo,viaje" — serializado como CSV
```

O mejor, usando una **tabla separada** `entry_tags(entry_id, tag)` para queries eficientes.

**Referencia en Fintec:** `C:\Users\dloyo\Documents\dev\fintec\types\domain.ts` — interfaz `Transaction.tags`

---

## 7. Balance Alerts

**Recomendación:** 🟢 **Recomendado**

### ¿Qué hace Fintec?

Alertas configurables por cuenta que avisan cuando el saldo se acerca o está por debajo de un mínimo establecido.

### Implementación en Fintec

**Modelo — campos en Account (`types/domain.ts`):**
```typescript
export interface Account {
  // ...
  minimumBalance?: number; // en minor units
  alertEnabled?: boolean;
}
```

**Service completo (`lib/services/balance-alert-service.ts`):**

```typescript
export interface BalanceAlert {
  accountId: string;
  accountName: string;
  currentBalance: number;
  minimumBalance: number;
  currencyCode: string;
  alertType: 'warning' | 'critical';
}

export class BalanceAlertService {
  private static readonly WARNING_THRESHOLD = 1.2;  // 20% sobre mínimo
  private static readonly CRITICAL_THRESHOLD = 1.0;  // igual al mínimo

  static checkAccountBalance(account: Account): BalanceAlert | null {
    if (!account.alertEnabled || !account.minimumBalance) return null;

    const currentBalanceMajor = account.balance / 100;
    const minimumBalanceMajor = account.minimumBalance / 100;

    // critical: balance ≤ minimum * 1.0
    if (currentBalanceMajor <= minimumBalanceMajor * this.CRITICAL_THRESHOLD) {
      return { alertType: 'critical', ... };
    }
    // warning: balance ≤ minimum * 1.2
    if (currentBalanceMajor <= minimumBalanceMajor * this.WARNING_THRESHOLD) {
      return { alertType: 'warning', ... };
    }
    return null;
  }

  // Múltiples cuentas
  static checkAccountsBalance(accounts: Account[]): BalanceAlert[] { ... }

  // Toast notification (warning 5s, critical 10s)
  static showBalanceAlert(alert: BalanceAlert): void { ... }

  // Indicador visual para UI
  static getAlertStatus(account: Account): 'none' | 'warning' | 'critical' { ... }

  // Calcula cuánto falta para llegar al safe threshold
  static calculateAmountNeeded(account: Account): number { ... }
}
```

### ¿Deberíamos implementarlo?

**Sí, es una de las features más valiosas.** Darle al usuario la tranquilidad de saber que su cuenta está llegando al límite es un diferenciador importante.

En My-Finances, como `BalanceService` ya calcula el saldo derivado de postings, la alerta sería:
```kotlin
class CheckBalanceAlertsUseCase(
    private val accountRepository: AccountRepository,
    private val balanceService: BalanceService
) {
    fun execute(): List<BalanceAlert> {
        return accountRepository.getAllActive().mapNotNull { account ->
            val balance = balanceService.calculate(account.id)
            val threshold = account.minimumBalance?.let {
                when {
                    balance <= it -> BalanceAlert.Critical
                    balance <= it * 1.2 -> BalanceAlert.Warning
                    else -> null
                }
            }
            threshold
        }
    }
}
```

**Referencia en Fintec:**
- `C:\Users\dloyo\Documents\dev\fintec\lib\services\balance-alert-service.ts` — service COMPLETO
- `C:\Users\dloyo\Documents\dev\fintec\types\domain.ts` — interfaz `Account` (minimumBalance, alertEnabled)

---

## 8. Unique constraint en budgets

**Recomendación:** 🟢 **Recomendado (esencial)**

### ¿Qué es?

```sql
UNIQUE(user_id, category_id, month_year)
```

Garantiza que no existan **dos presupuestos** para la misma categoría en el mismo mes.

### ¿Por qué es necesaria?

Sin esta constraint, tu código tendría que:
1. Antes de crear un budget, checkear si ya existe uno para esa categoría+mes
2. Si existe, decidir si actualizar, rechazar o mergear
3. Manejar race conditions si se crean dos a la vez

**La constraint previene datos corruptos a nivel BD.**

### Situación en My-Finances

My-Finances ya tiene el módulo `shared:budgets` COMPLETO con:
- `BudgetEntity` con `categoryId` y `month`
- `BudgetDao` y `BudgetWriteDao`
- `CreateBudgetUseCase`, `EditBudgetUseCase`, `DeleteBudgetUseCase`
- `CalculateBudgetSpentUseCase`
- `AvailableToBudgetService`

**Hay que verificar si ya tiene la unique constraint en el schema.**

### ¿Deberíamos implementarlo?

**Sí, es una regla de negocio básica.** Si no está, hay que agregarla.

**Referencia en Fintec:** Migración SQL con `UNIQUE(user_id, category_id, month_year)`

---

## 9. Debt Mode y módulo de Deudas

**Recomendación:** 🟢 **Recomendado**

### ¿Qué hace Fintec?

Las deudas en Fintec **NO son una tabla separada**. Son transacciones con metadatos adicionales.

**Modelo (`types/domain.ts`):**
```typescript
export interface Transaction {
  // ...campos normales...
  isDebt?: boolean;
  debtDirection?: DebtDirection;  // OWE | OWED_TO_ME
  debtStatus?: DebtStatus;        // OPEN | SETTLED
  counterpartyName?: string;
  settledAt?: string;
}

export enum DebtDirection { OWE = 'OWE', OWED_TO_ME = 'OWED_TO_ME' }
export enum DebtStatus { OPEN = 'OPEN', SETTLED = 'SETTLED' }
```

### Debt Mode — filtro de 3 estados

```typescript
export type DebtMode = 'ALL' | 'ONLY_DEBT' | 'EXCLUDE_DEBT';
```

| Modo | Comportamiento |
|------|----------------|
| `ALL` | Todas las transacciones (default) |
| `ONLY_DEBT` | Solo transacciones con `isDebt === true` |
| `EXCLUDE_DEBT` | Oculta las transacciones de deuda |

**Lógica de filtrado (`transaction-reporting-boundaries.ts`):**
```typescript
export const OPERATIONAL_DEBT_MODE: DebtMode = 'EXCLUDE_DEBT';
export const DEBT_PORTFOLIO_MODE: DebtMode = 'ONLY_DEBT';

export function matchesDebtMode(transaction: Partial<Transaction>, debtMode: DebtMode = 'ALL'): boolean {
  const isDebt = isDebtTransaction(transaction);
  if (debtMode === 'ONLY_DEBT') return isDebt;
  if (debtMode === 'EXCLUDE_DEBT') return !isDebt;
  return true;
}
```

### DebtSummary

```typescript
export interface DebtSummary {
  totalOweBaseMinor: number;         // cuánto debés (suma de OWE)
  totalOwedToMeBaseMinor: number;    // cuánto te deben (suma de OWED_TO_ME)
  netDebtBaseMinor: number;          // diferencia
  openCount: number;                 // deudas abiertas
}
```

### ¿Por qué este approach?

Una deuda **es una transacción**. Prestaste $50 → EXPENSE con `isDebt=true`. Te pagaron → INCOME con `isDebt=true`. Usás el mismo form, la misma tabla, los mismos filtros.

**Los reportes usan `OPERATIONAL_DEBT_MODE` (EXCLUDE_DEBT) por defecto** para no contaminar ingresos/gastos reales con préstamos.

### ¿Deberíamos implementarlo?

**Sí, muy recomendado.** En My-Finances:
- Agregar `isDebt`, `debtDirection`, `counterpartyName`, `settledAt` a `LedgerEntryEntity`
- Un `DebtMode` enum en los reportes
- `DebtSummaryService` que calcula totales

Además, tu modelo ya tiene `EntryType.INCOME | EXPENSE | TRANSFER | ADJUSTMENT`. Las deudas serían INCOME/EXPENSE con `isDebt=true`.

**Referencia en Fintec:**
- `C:\Users\dloyo\Documents\dev\fintec\types\domain.ts` — interfaces `DebtDirection`, `DebtStatus`, `DebtMode`, `DebtSummary`
- `C:\Users\dloyo\Documents\dev\fintec\lib\reports\transaction-reporting-boundaries.ts` — lógica de filtrado
- Migración: `ADD COLUMN is_debt BOOLEAN DEFAULT FALSE`

---

## 10. Metas de Ahorro (Goals)

**Recomendación:** 🟢 **Recomendado**

### ¿Qué hace Fintec?

Metas de ahorro con target, deadline, historial de aportes, proyección de completion y cuenta asociada.

**IMPORTANTE:** My-Finances **YA tiene este módulo COMPLETO** en `shared:goals`. La comparación es para ver qué cosas extras tiene Fintec que podamos incorporar.

### Implementación en Fintec

**Modelo (`types/domain.ts`):**
```typescript
export interface SavingsGoal {
  id: string;
  name: string;
  description?: string;
  targetBaseMinor: number;
  currentBaseMinor: number;
  targetDate?: string;
  accountId?: string;       // cuenta vinculada (opcional)
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface GoalContribution {
  id: string;
  goalId: string;
  deltaBaseMinor: number;   // puede ser negativo (extracción)
  note?: string;
  source?: string;          // 'manual' | 'system'
  relatedTransactionId?: string;
  createdAt: string;
}

export interface GoalAnalytics {
  totalContributions: number;
  averageMonthlyContribution: number;
  contributionHistory: GoalContributionHistoryEntry[];
  projectedCompletionDate?: string;  // cuándo se completa al ritmo actual
  progressSource: 'manual_ledger' | 'linked_account';
  message?: string;
}
```

### Dos modos de progreso

1. **Manual ledger** (accountId = null): el usuario declara aportes. `currentBaseMinor` = suma de `deltaBaseMinor`.
2. **Cuenta vinculada** (accountId set): el progreso se sincroniza con el saldo de la cuenta. Al llamar `updateGoalProgress()`, lee el balance de la cuenta vinculada.

### Proyección de completion

```typescript
private calculateProjectedCompletionDate(goal, totalContributions, avgMonthly): string | undefined {
  if (avgMonthlyContribution <= 0) return undefined;
  const remainingAmount = goal.targetBaseMinor - totalContributions;
  if (remainingAmount <= 0) return new Date().toISOString();
  const monthsToCompletion = Math.ceil(remainingAmount / avgMonthlyContribution);
  const projectedDate = new Date();
  projectedDate.setMonth(projectedDate.getMonth() + monthsToCompletion);
  return projectedDate.toISOString();
}
```

### Lo que ya tiene My-Finances en `shared:goals`

```
domain/
├── SavingsGoal.kt              — entidad del dominio
├── GoalContribution.kt         — entidad de contribución
├── GoalProgress.kt             — progreso calculado
├── GoalAnalyticsService.kt     — analítica y proyecciones
├── ContributionSource.kt       — enum de fuentes de contribución
usecase/
├── CreateSavingsGoalUseCase.kt
├── EditSavingsGoalUseCase.kt
├── ArchiveSavingsGoalUseCase.kt
├── RecordGoalContributionUseCase.kt
├── CalculateGoalProgressUseCase.kt
```

### Diferencias con Fintec

| Feature | Fintec | My-Finances |
|---------|--------|-------------|
| Target + deadline | ✅ | ✅ (check `SavingsGoal.targetDate`) |
| Goal Contributions history | ✅ (con deltas negativos) | ✅ (check `GoalContribution.deltaBaseMinor`) |
| Proyección de completion | ✅ | ✅ (`GoalAnalyticsService`) |
| Cuenta vinculada | ✅ (accountId opcional) | ✅ (check `SavingsGoal.accountId`) |
| Indicadores visuales | Verde (completado), Rojo (vencido), Amarillo (≤30 días) | ❌ verificar |
| Delta negativo (extracción) | ✅ | ✅ |
| ContributionSource tracking | ✅ ('manual' / 'system') | ✅ (`ContributionSource` enum) |

**Referencia en Fintec:**
- `C:\Users\dloyo\Documents\dev\fintec\types\domain.ts` — interfaces `SavingsGoal`, `GoalContribution`, `GoalAnalytics`
- `C:\Users\dloyo\Documents\dev\fintec\components\goals\goal-card.tsx` — indicadores visuales

---

## 11. Transacciones Recurrentes

**Recomendación:** 🟡 **Considerar** (My-Finances ya lo tiene implementado)

**IMPORTANTE:** My-Finances **YA tiene este módulo COMPLETO** en `shared:recurring`.

### Modelo en Fintec (`types/recurring-transactions.ts`)

```typescript
interface RecurringTransaction {
  id: string;
  name: string;
  type: TransactionType;
  accountId: string;
  categoryId?: string;
  currencyCode: string;
  amountMinor: number;
  frequency: RecurringFrequency;  // daily | weekly | monthly | yearly
  intervalCount: number;           // cada N períodos
  startDate: string;
  endDate?: string;
  nextExecutionDate: string;
  isActive: boolean;
  lastExecutedAt?: string;
}
```

### Ejecución automática (cron)

El endpoint `/api/cron/recurring-transactions` es llamado por Vercel Cron Jobs:
1. Busca activas con `nextExecutionDate <= today`
2. Para cada una:
   - Crea la transacción real (atómicamente en SQL)
   - Actualiza el balance de la cuenta
   - Calcula el próximo `nextExecutionDate`

**Todo en una transacción SQL con `FOR UPDATE` (locking):**
```sql
SELECT * INTO v_rec FROM recurring_transactions WHERE id = p_id FOR UPDATE;
INSERT INTO transactions (...) VALUES (...);
UPDATE accounts SET balance = balance + delta WHERE id = v_rec.account_id;
UPDATE recurring_transactions SET next_execution_date = p_next_date WHERE id = p_id;
```

### Lo que ya tiene My-Finances en `shared:recurring`

```
domain/
├── RecurringTemplate.kt
├── RecurringOccurrence.kt
├── RecurringFrequency.kt        — daily, weekly, monthly, yearly
├── RecurringTemplateStatus.kt
├── RecurringOccurrenceStatus.kt
├── RecurringScheduleService.kt  — cálculo de próximas ejecuciones
├── EntryDirection.kt
├── GeneratedRecurrence.kt
usecase/
├── CreateRecurringTemplateUseCase.kt
├── EditRecurringTemplateUseCase.kt
├── CancelRecurringTemplateUseCase.kt
├── PauseRecurringTemplateUseCase.kt
├── ResumeRecurringTemplateUseCase.kt
├── ProcessDueRecurringTemplatesUseCase.kt
```

### Diferencias clave

| Feature | Fintec | My-Finances |
|---------|--------|-------------|
| Frecuencias | daily, weekly, monthly, yearly | ✅ same |
| Interval (cada N) | ✅ intervalCount | ✅ (check `RecurringTemplate.interval`) |
| Próxima ejecución calculada | ✅ nextExecutionDate | ✅ (`RecurringScheduleService`) |
| Ejecución automática | ✅ vía cron | ✅ (`ProcessDueRecurringTemplatesUseCase`) |
| Ocurrencias trackeadas | ❌ (no tiene tabla de ocurrencias) | ✅ (`RecurringOccurrence`) |
| Pausar/Reanudar | ❌ (solo active/inactive) | ✅ (`PauseRecurringTemplateUseCase` / `ResumeRecurringTemplateUseCase`) |

My-Finances está **MEJOR** que Fintec en este aspecto porque tiene `RecurringOccurrence` para trackear cada ocurrencia generada, y casos de uso separados para pausar/reanudar.

**Referencia en Fintec:** `C:\Users\dloyo\Documents\dev\fintec\types\recurring-transactions.ts`

---

## 12. Presupuestos (Budgets)

**Recomendación:** 🟢 **Recomendado**

**IMPORTANTE:** My-Finances **YA tiene este módulo COMPLETO** en `shared:budgets`.

### Modelo en Fintec (`types/domain.ts`)

```typescript
export interface Budget {
  id: string;
  userId: string;
  categoryId: string;
  monthYYYYMM: string;      // "202607"
  amountBaseMinor: number;  // límite
  spentMinor?: number;      // gastado (calculado)
  active?: boolean;
}
```

### Lo que ya tiene My-Finances en `shared:budgets`

```
domain/
├── Budget.kt                    — entidad del dominio
├── BudgetProgress.kt            — progreso calculado (spent vs limit)
├── AvailableToBudget.kt         — disponible para presupuestar
├── AvailableToBudgetService.kt  — cálculo de disponible
usecase/
├── CreateBudgetUseCase.kt
├── EditBudgetUseCase.kt
├── DeleteBudgetUseCase.kt
├── CalculateBudgetSpentUseCase.kt
├── CalculateAvailableToBudgetUseCase.kt
```

### Diferencias clave

| Feature | Fintec | My-Finances |
|---------|--------|-------------|
| Límite vs gastado | ✅ | ✅ (`BudgetProgress`) |
| Unique (category, month) | ✅ SQL constraint | ✅ verificar schema |
| Available to Budget | ❌ | ✅ (`AvailableToBudgetService`) |
| Cálculo de gastado desde postings | ❌ (campo calculado manual) | ✅ (`CalculateBudgetSpentUseCase`) |

**My-Finances gana** porque `CalculateBudgetSpentUseCase` calcula el gastado directamente desde los **postings** (la fuente más confiable), mientras que Fintec probablemente usa un campo calculado.

**Referencia en Fintec:** `C:\Users\dloyo\Documents\dev\fintec\types\domain.ts` — interfaz `Budget`

---

## 13. Reportes y Analítica

**Recomendación:** 🟢 **Recomendado**

**IMPORTANTE:** My-Finances **YA tiene gran parte implementado** en `shared:reporting`.

### Reportes en Fintec

| Reporte | Descripción |
|---------|------------|
| **Resumen mensual** | Income, expense, net, savings rate |
| **Cash flow chart** | Evolución diaria/semanal/mensual |
| **Gastos por categoría** | Top 10 con % y barra visual |
| **Por cuenta** | Income/expense/net por cada cuenta |
| **Patrón semanal** | Gastos por día de la semana |
| **Cartera de deudas** | Solo deudas abiertas |
| **Métricas rápidas** | Promedio diario, días activos, ratio gasto/ingreso |

### Lo que ya tiene My-Finances en `shared:reporting`

```
domain/
├── DashboardSummary.kt          — resumen del dashboard
├── DashboardService.kt          — servicio de dashboard
├── ProfitAndLossReport.kt       — reporte P&L
├── ProfitAndLossService.kt      — servicio P&L
├── CashFlowEntry.kt             — entrada de cash flow
├── CashFlowInterval.kt          — intervalo (DAILY, WEEKLY, MONTHLY)
├── CashFlowService.kt           — servicio de cash flow
├── CategoryBreakdownEntry.kt    — breakdown por categoría
├── AccountBalance.kt            — balance por cuenta
├── NetWorth.kt                  — patrimonio neto
├── NetWorthService.kt           — servicio de patrimonio
├── PeriodComparison.kt          — comparación entre períodos
├── ReportingFilters.kt          — filtros de reportes
export/
├── ReportExportService.kt       — exportación a CSV
├── MoneyFormatter.kt            — formato de moneda
usecase/
├── CalculateNetWorthUseCase.kt
```

### Diferencias clave

| Feature | Fintec | My-Finances |
|---------|--------|-------------|
| Dashboard summary | ✅ | ✅ (`DashboardService`) |
| P&L (Profit & Loss) | ❌ | ✅ (`ProfitAndLossService`) |
| Cash flow | ✅ | ✅ (`CashFlowService`) |
| Category breakdown | ✅ | ✅ (`CategoryBreakdownEntry`) |
| Account breakdown | ✅ | ✅ (`AccountBalance`) |
| Net worth | ❌ | ✅ (`NetWorthService`) |
| Period comparison | ❌ | ✅ (`PeriodComparison`) |
| CSV export | ❌ | ✅ (`ReportExportService`) |
| Debt-aware filtering | ✅ (DEBT_MODE) | ❌ |
| Weekly pattern | ✅ | ❌ |
| Savings rate | ✅ | ❌ |

**My-Finances está MUY avanzado en reporting**, incluso tiene features que Fintec no tiene (NetWorth, PeriodComparison, ProfitAndLoss). Lo que falta de Fintec: **Debt-aware filtering** (que requiere el módulo de deudas) y **patrón semanal**.

**Referencia en Fintec:**
- `C:\Users\dloyo\Documents\dev\fintec\components\reports\` — UI de reportes
- `C:\Users\dloyo\Documents\dev\fintec\lib\reports\transaction-reporting-boundaries.ts` — debt mode

---

## 14. Backup / Restore y Exportaciones

**Recomendación:** 🟢 **Recomendado**

**IMPORTANTE:** My-Finances **YA tiene este módulo COMPLETO** en `shared:backup`.

### Backup en Fintec

**Formato JSON versionado:**
```json
{
  "version": "1.0.0",
  "timestamp": "2026-07-30T10:00:00Z",
  "accounts": [...],
  "transactions": [...],
  "categories": [...],
  "budgets": [...],
  "goals": [...]
}
```

**Funcionalidades:**
- Exportación completa con filtros (fechas, categorías, cuentas, incluir inactivos)
- Importación con validación de integridad (referencias entre entidades)
- Política de duplicados: `skipExisting` (default) o `overwrite`
- Límites mensuales según suscripción (Free: 4 backups/mes)
- "Vaciar Cuenta" con confirmación por texto

### Lo que ya tiene My-Finances en `shared:backup`

```
domain/
├── BackupSnapshot.kt              — snapshot completo de backup
├── RestorePlan.kt                 — plan de restauración
├── RestoreResult.kt               — resultado de restauración
├── BackupValidationException.kt   — excepción de validación
service/
├── BackupCodec.kt                 — codec de serialización
├── BackupExportService.kt         — exportación de backup
├── BackupValidationService.kt     — validación de backup
usecase/
├── CreateBackupUseCase.kt
├── RestoreBackupUseCase.kt
data/
├── dto/                           — DTOs para cada módulo (LedgerDto, BudgetsDto, etc.)
├── mapper/                        — mappers DTO <-> dominio
├── serialization/                 — serializadores (BigDecimal, Instant, LocalDate)
```

My-Finances tiene una implementación **más profesional** que Fintec:
- DTOs separados por módulo (LedgerDto, BudgetsDto, GoalsDto, CategorizationDto, etc.)
- Serialización con código de verificación
- RestorePlan y RestoreResult para transaccionalidad
- Validación de integridad

**Referencia en Fintec:**
- `C:\Users\dloyo\Documents\dev\fintec\lib\services\backup-service.ts`
- `C:\Users\dloyo\Documents\dev\fintec\app\backups\backups-page-client.tsx`

---

## Resumen de estado actual

| Módulo | En Fintec | En My-Finances | Estado My-Finances |
|--------|:---------:|:--------------:|:------------------:|
| Fee en transfers | ✅ parcial | ❌ | No implementado |
| Simulación por banco | ✅ completo | ❌ | No aplica (VE) |
| API tasas externas | ✅ completo | ❌ | No aplica (offline) |
| Rate Freshness Policy | ✅ completo | ❌ | Concepto útil |
| Tags | ✅ completo | ❌ | **Para implementar** |
| Balance Alerts | ✅ completo | ❌ | **Para implementar** |
| Unique constraint budgets | ✅ SQL | ? | Verificar schema |
| Debt Mode + Deudas | ✅ completo | ❌ | **Para implementar** |
| Goals | ✅ completo | ✅ COMPLETO | Ya está |
| Recurring | ✅ completo | ✅ COMPLETO | Ya está (mejor) |
| Budgets | ✅ completo | ✅ COMPLETO | Ya está (mejor) |
| Reporting | ✅ completo | ✅ COMPLETO | Ya está (mejor) |
| Backup/Restore | ✅ completo | ✅ COMPLETO | Ya está (mejor) |

---

## Prioridades recomendadas para implementar

```mermaid
graph LR
    A[AHORA] --> B[Tags en transacciones]
    A --> C[Balance Alerts]
    A --> D[Debt Mode + Deudas]
    B --> E[DESPUÉS]
    C --> E
    D --> E
    E --> F[Rate Freshness Policy]
    E --> G[Unique constraint budgets]
    E --> H[CSV Export desde Reporting]
```

### 🟢 Fase 1 — Prioridad Alta (fácil, alto valor)

| Feature | Esfuerzo | Archivos a crear/modificar |
|---------|:--------:|---------------------------|
| **Tags en transacciones** | Bajo | `LedgerEntry.tags`, filtros en reporting |
| **Balance Alerts** | Bajo | `CheckBalanceAlertsUseCase`, `BalanceAlert` domain |
| **Debt Mode + Deudas** | Medio | `isDebt` en LedgerEntry, `DebtMode` en reporting |

### 🟡 Fase 2 — Prioridad Media

| Feature | Esfuerzo | Notas |
|---------|:--------:|-------|
| **Rate Freshness Policy** | Bajo | Para `ExchangeRateQuote` |
| **CSV Export** | Bajo | My-Finances ya tiene `ReportExportService` |
| **Unique constraint budgets** | Bajo | Verificar schema de `BudgetsDatabase` |

---

*Documento generado el 2026-07-30. Basado en el código fuente de Fintec (`C:\Users\dloyo\Documents\dev\fintec`) y My-Finances (`C:\Users\dloyo\Documents\dev\my-finances`).*
