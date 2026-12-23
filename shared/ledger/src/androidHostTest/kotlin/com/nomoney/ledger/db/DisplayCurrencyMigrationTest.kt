package com.nomoney.ledger.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.nomoney.ledger.usecase.EditAccountUseCase
import com.nomoney.money.CurrencyCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DisplayCurrencyMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `migration 6 to 7 preserves existing accounts with null display currency and persists updates`() = runTest {
        val dir = Files.createTempDirectory("ledger-mig-6-7-").toFile()
        val path = dir.resolve("ledger.db")
        try {
            SQLiteDatabase.openOrCreateDatabase(path, null).use { old ->
                old.execSQL("CREATE TABLE `profiles` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `icon` TEXT, `default_currency` TEXT NOT NULL DEFAULT 'USD', `is_archived` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))")
                old.execSQL("INSERT INTO `profiles` VALUES ('profile-personal', 'Personal', NULL, 'USD', 0)")
                old.execSQL("CREATE TABLE `accounts` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `account_type` TEXT NOT NULL, `currency_code` TEXT NOT NULL, `opening_balance_amount` TEXT NOT NULL, `opening_balance_currency_code` TEXT NOT NULL, `opening_date` TEXT NOT NULL, `archived_at` INTEGER, `v2_bank_institution_id` TEXT, `v2_bank_account_id` TEXT, `minimum_balance_amount` TEXT, `minimum_balance_currency_code` TEXT, `alert_enabled` INTEGER NOT NULL DEFAULT 0, `warning_threshold_ratio` REAL NOT NULL DEFAULT 1.2, `profile_id` TEXT NOT NULL DEFAULT 'profile-personal', PRIMARY KEY(`id`))")
                old.execSQL("CREATE TABLE `ledger_entries` (`id` TEXT NOT NULL, `entry_type` TEXT NOT NULL, `occurred_at` INTEGER NOT NULL, `recorded_at` INTEGER NOT NULL, `payee` TEXT, `note` TEXT, `category_id` TEXT, `income_source_id` TEXT, `v2_external_id` TEXT, `reconciliation_status` TEXT NOT NULL, `source_of_entry` TEXT NOT NULL, `recurring_occurrence_id` TEXT, `archived_at` INTEGER, `tags` TEXT NOT NULL DEFAULT '[]', `debt_direction` TEXT, `debt_counterparty_name` TEXT, `debt_status` TEXT, `debt_settled_at` INTEGER, `debt_info_known` INTEGER NOT NULL DEFAULT 1, `tags_known` INTEGER NOT NULL DEFAULT 1, PRIMARY KEY(`id`))")
                old.execSQL("CREATE INDEX `index_ledger_entries_income_source_id` ON `ledger_entries` (`income_source_id`)")
                old.execSQL("CREATE TABLE `postings` (`id` TEXT NOT NULL, `ledger_entry_id` TEXT NOT NULL, `account_id` TEXT NOT NULL, `amount` TEXT NOT NULL, `currency_code` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`ledger_entry_id`) REFERENCES `ledger_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                old.execSQL("CREATE INDEX `index_postings_ledger_entry_id` ON `postings` (`ledger_entry_id`)")
                old.execSQL("CREATE INDEX `index_postings_account_id` ON `postings` (`account_id`)")
                old.execSQL("CREATE TABLE `category_allocation` (`id` TEXT NOT NULL, `ledger_entry_id` TEXT NOT NULL, `category_id` TEXT NOT NULL, `amount` TEXT NOT NULL, `currency_code` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`ledger_entry_id`) REFERENCES `ledger_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                old.execSQL("CREATE INDEX `index_category_allocation_ledger_entry_id` ON `category_allocation` (`ledger_entry_id`)")
                old.execSQL("CREATE INDEX `index_category_allocation_category_id` ON `category_allocation` (`category_id`)")
                old.execSQL("CREATE TABLE `debt_commitments` (`id` TEXT NOT NULL, `profile_id` TEXT NOT NULL, `direction` TEXT NOT NULL, `counterparty_name` TEXT NOT NULL, `promised_amount` TEXT NOT NULL, `currency_code` TEXT NOT NULL, `revision` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`profile_id`) REFERENCES `profiles`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                old.execSQL("CREATE INDEX `index_debt_commitments_profile_id` ON `debt_commitments` (`profile_id`)")
                old.execSQL("CREATE TABLE `debt_movements` (`id` TEXT NOT NULL, `commitment_id` TEXT NOT NULL, `ledger_entry_id` TEXT NOT NULL, `kind` TEXT NOT NULL, `actual_amount` TEXT NOT NULL, `actual_currency` TEXT NOT NULL, `commitment_amount` TEXT NOT NULL, `commitment_currency` TEXT NOT NULL, `rate_base_currency` TEXT, `rate_quote_currency` TEXT, `confirmed_rate` TEXT, `revision` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`commitment_id`) REFERENCES `debt_commitments`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`ledger_entry_id`) REFERENCES `ledger_entries`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)")
                old.execSQL("CREATE INDEX `index_debt_movements_commitment_id` ON `debt_movements` (`commitment_id`)")
                old.execSQL("CREATE UNIQUE INDEX `index_debt_movements_ledger_entry_id` ON `debt_movements` (`ledger_entry_id`)")
                old.execSQL("INSERT INTO `accounts` VALUES ('a1', 'Banesco', 'BANK', 'VES', '1000', 'VES', '2026-01-01', NULL, NULL, NULL, NULL, NULL, 0, 1.2, 'profile-personal')")
                old.version = 6
            }
            val db = Room.databaseBuilder(context, AppDatabase::class.java, path.absolutePath)
                .addMigrations(MIGRATION_6_7)
                .setDriver(AndroidSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.Unconfined)
                .build()
            try {
                val repo = RoomAccountRepository(db.accountDao())
                val before = repo.getById("a1")!!
                assertNull(before.displayCurrency)

                val edit = EditAccountUseCase(repo)
                val res = edit(
                    accountId = "a1",
                    name = before.name,
                    accountType = before.accountType,
                    updateDisplayCurrency = true,
                    displayCurrency = CurrencyCode("USD"),
                )
                assertEquals(EditAccountUseCase.Result.Updated, res)
                assertEquals(CurrencyCode("USD"), repo.getById("a1")!!.displayCurrency)
            } finally {
                db.close()
            }
        } finally {
            dir.deleteRecursively()
        }
    }
}
