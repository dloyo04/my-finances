---
name: myfinances-money
description: "Trigger: Any monetary value, amount field, currency, FX rate, or financial calculation. Money invariants and exchange-rate rules for my-finances."
license: Apache-2.0
metadata:
  author: my-finances
  version: "1.0"
  scope: [root]
  auto_invoke:
    - "Writing or reading a monetary amount"
    - "Adding a currency field to a domain entity"
    - "Implementing FX conversion or exchange rate logic"
    - "Formatting money for display"
---

## Activation Contract

Load this skill when:
- Declaring any field that holds a monetary amount.
- Writing arithmetic on money (addition, subtraction, multiplication, division).
- Implementing or calling exchange-rate conversion.
- Displaying a monetary value in the UI.

## Hard Rules

- NEVER use `Double`, `Float`, or any binary floating-point type for a monetary amount — this is a correctness rule, not a style preference.
- ALL monetary values are `Money(amount: BigDecimal, currency: CurrencyCode)` from `:shared:money`. Use `BigDecimal` from `com.ionspin.kotlin:bignum` (already a transitive dependency via `:shared:money`).
- `Money` arithmetic: `+` and `-` require matching `currency` and throw `CurrencyMismatchException` on mismatch. Cross-currency arithmetic is always an error — convert first, then add.
- Exchange rates are FROZEN per transaction at the moment the entry is created. `ExchangeRateService.convert()` throws `NoRateAvailableException` when no quote exists on or before the requested date — it NEVER returns zero silently.
- Historical rates are NEVER recalculated retroactively. Changing today's rate must not alter the consolidated figures of any past entry.
- Rounding happens ONLY at display time using `Money.roundToDisplay()` (half-even, 2dp). Persist the full-precision `BigDecimal`; never persist a rounded value as truth.
- `BigDecimal.compareTo()` for numeric equality in tests — `toStringExpanded()` preserves stored scale instead of normalizing it, so two numerically equal values can render differently (e.g. `5120` vs `5120.00000000`), making string comparison unreliable.
- `USDT` is a distinct currency from `USD` in `CurrencyDefinition.CATALOG`. Never treat them as interchangeable.

## Decision Gates

| Situation | Action |
|-----------|--------|
| Need to add a monetary field | Use `Money` — never a raw `Double` or `Long` |
| Need to sum amounts across currencies | Convert each to base currency via `ExchangeRateService` first, then sum |
| No rate available for conversion | Let `NoRateAvailableException` propagate — handle at the use-case layer, NOT inside the service |
| Need to display an amount | Call `money.toDisplayString()` or `money.roundToDisplay()` — never format `BigDecimal` directly |
| Need to store a rate with a transaction | The frozen rate is the pair of transfer posting amounts. Compute the destination amount once at entry time and pass it as `TransferRequest.destinationAmount`; never recompute a saved entry from a later quote. |

## Execution Steps

1. Replace any `Double`, `Float`, `Long`, or `Int` amount field with `Money(amount: BigDecimal, currency: CurrencyCode)`.
2. For arithmetic, verify both operands share the same currency; if not, call `ExchangeRateService.convert()` first.
3. For display, call `money.toDisplayString()` or `money.roundToDisplay()` — never format `BigDecimal` directly.
4. For tests, use `BigDecimal.parseString("51.20")` and compare with `compareTo()`, never `==` or string equality.
5. Confirm the rate is frozen at entry-creation time — no retroactive recalculation.

## Output Contract

When reviewing: flag every `Double`/`Float` used for money and every silent fallback on missing rates.
When writing code: domain entities use `Money`; display code uses `toDisplayString()`; tests use `compareTo()`.

## References

- **Money type**: `shared/money/src/commonMain/kotlin/com/myfinances/money/Money.kt`
- **Currency catalog**: `shared/money/src/commonMain/kotlin/com/myfinances/money/CurrencyDefinition.kt`
- **Exchange service design**: engram topic `sdd/finance-tracker-v1/spec-exchange-rates`
- **Money domain invariants**: engram topic `sdd/finance-tracker-v1/design` §2
