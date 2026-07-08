package com.myfinances.reporting.export

import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.reporting.domain.AccountBalance
import com.myfinances.reporting.domain.CashFlowEntry
import com.myfinances.reporting.domain.ProfitAndLossReport

/**
 * Exports report data to CSV.
 *
 * PDF export is explicitly OUT OF SCOPE for this pass: a KMP-friendly PDF generator would
 * require a new heavy dependency (no existing precedent in this project's version catalog),
 * so only CSV is implemented here. See apply-progress for the flagged gap — a dedicated
 * PDF-rendering dependency choice needs a product/architecture decision before it's added.
 *
 * Pure and I/O-free: every method returns a [String] the caller writes to disk/shares —
 * this module does not touch platform file APIs (no androidMain split needed).
 */
class ReportExportService {

    private companion object {
        const val LINE_SEPARATOR = "\r\n"
    }

    /** CSV of raw ledger entries — one row per posting, since an entry may have 2 (transfers). */
    fun exportEntriesToCsv(entries: List<LedgerEntry>): String {
        val header = listOf("entryId", "occurredAt", "entryType", "payee", "categoryId", "accountId", "amount", "currency")
        val rows = entries.flatMap { entry ->
            entry.postings.map { posting ->
                listOf(
                    entry.id,
                    entry.occurredAt.toString(),
                    entry.entryType.name,
                    entry.payee.orEmpty(),
                    // a split entry has no single categoryId (its attribution lives in
                    // categoryAllocations instead), so this column is blank for split rows;
                    // expanding one row per allocation is a separate, out-of-scope change
                    entry.categoryId.orEmpty(),
                    posting.accountId,
                    MoneyFormatter.formatPlain(com.myfinances.money.Money(posting.amount, posting.currency)),
                    posting.currency.value,
                )
            }
        }
        return toCsv(header, rows)
    }

    /** CSV of per-account balances. */
    fun exportBalancesToCsv(balances: List<AccountBalance>): String {
        val header = listOf("accountId", "accountName", "balance", "currency")
        val rows = balances.map { balance ->
            listOf(
                balance.accountId,
                balance.accountName,
                MoneyFormatter.formatPlain(balance.balance),
                balance.balance.currency.value,
            )
        }
        return toCsv(header, rows)
    }

    /** CSV of a P&L report's totals plus its flattened category breakdown. */
    fun exportProfitAndLossToCsv(report: ProfitAndLossReport): String {
        val header = listOf("section", "categoryId", "categoryName", "amount", "currency")
        val currency = report.totalIncome.currency.value
        val rows = mutableListOf(
            listOf("TOTAL_INCOME", "", "", MoneyFormatter.formatPlain(report.totalIncome), currency),
            listOf("TOTAL_EXPENSES", "", "", MoneyFormatter.formatPlain(report.totalExpenses), currency),
            listOf("NET", "", "", MoneyFormatter.formatPlain(report.net), currency),
        )
        rows += flattenCategoryBreakdown("INCOME", report.incomeByCategory)
        rows += flattenCategoryBreakdown("EXPENSE", report.expensesByCategory)
        return toCsv(header, rows)
    }

    /** CSV of a cash-flow report's buckets. */
    fun exportCashFlowToCsv(entries: List<CashFlowEntry>): String {
        val header = listOf("date", "inflows", "outflows", "netChange", "runningBalance", "currency")
        val rows = entries.map { entry ->
            listOf(
                entry.date.toString(),
                MoneyFormatter.formatPlain(entry.inflows),
                MoneyFormatter.formatPlain(entry.outflows),
                MoneyFormatter.formatPlain(entry.netChange),
                MoneyFormatter.formatPlain(entry.runningBalance),
                entry.runningBalance.currency.value,
            )
        }
        return toCsv(header, rows)
    }

    private fun flattenCategoryBreakdown(
        section: String,
        nodes: List<com.myfinances.reporting.domain.CategoryBreakdownEntry>,
    ): List<List<String>> = nodes.flatMap { node ->
        listOf(
            listOf(section, node.categoryId, node.categoryName, MoneyFormatter.formatPlain(node.amount), node.amount.currency.value),
        ) + flattenCategoryBreakdown(section, node.children)
    }

    private fun toCsv(header: List<String>, rows: List<List<String>>): String {
        val builder = StringBuilder()
        builder.append(header.joinToString(",") { escapeCsvCell(it) })
        builder.append(LINE_SEPARATOR)
        rows.forEach { row ->
            builder.append(row.joinToString(",") { escapeCsvCell(it) })
            builder.append(LINE_SEPARATOR)
        }
        return builder.toString()
    }

    private fun escapeCsvCell(value: String): String =
        if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
}
