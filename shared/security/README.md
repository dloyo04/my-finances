# :shared:security — not implemented yet

This module is an empty placeholder. It contains **no source code**: only a build script,
so that the Gradle module and its `com.myfinances.security` namespace are reserved.

Nothing depends on it, and `:shared` does not re-export it. Adding code here changes no
behavior anywhere until a consumer declares a dependency on it.

## What it is meant to become

A PIN / biometric gate for app access — a cross-cutting capability, not a domain one.

## Why it is empty

It was scaffolded alongside the other capability modules before any of them had code, and
never revisited. Nothing was ever removed from it; there was never anything in it.

## Before writing code here

The build script is already wired for AGP 9's KMP library plugin, matching the other twelve
modules — Android target, JVM 21 toolchain, and an opted-in `androidHostTest` source set.
That configuration has never compiled or run anything. Treat it as a starting point to
verify, not as a working setup.

Two things need updating the moment this module gains real content:

- `AGENTS.md` describes this module as `PIN/biometric gate. Depends: :shared:money`. Both
  halves are aspirational: there is no gate, and this module's build script declares no
  dependency on `:shared:money`. Correct that line to match whatever actually gets built.
- `settings.gradle.kts` already includes the module, and `:shared` will need to re-export it
  if the app is meant to reach it through the aggregator like every other capability.

A security gate is also the kind of thing whose absence must not be inferred from its
presence in the module list. Until this file says otherwise, this app has no PIN or
biometric protection.
