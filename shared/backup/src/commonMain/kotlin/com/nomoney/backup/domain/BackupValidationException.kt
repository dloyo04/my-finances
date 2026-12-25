package com.nomoney.backup.domain

/**
 * Thrown when a backup bundle fails validation before it can become a [RestorePlan] — a
 * dangling cross-reference between two payload sections, or a domain invariant that
 * fails when a DTO is reconstructed back into its domain type. A caller never sees a
 * raw domain exception (e.g. `IllegalArgumentException` from an entity's `init {}`)
 * leak out of validation; it is always wrapped here.
 */
open class BackupValidationException(message: String, cause: Throwable? = null) : Exception(message, cause)

class MissingLedgerMetadataConfirmationException :
    BackupValidationException("Este respaldo no contiene todos los datos de deudas y etiquetas. No se pueden recuperar de este archivo.")

/**
 * Thrown when a backup bundle's manifest declares a `backupFormatVersion` this app build
 * does not know how to restore. Checked before any payload section is inspected, since a
 * version mismatch makes the rest of the bundle's shape unreliable to reason about.
 */
class UnsupportedBackupVersionException(val version: Int) :
    BackupValidationException("Backup format version $version is not supported by this app build")
