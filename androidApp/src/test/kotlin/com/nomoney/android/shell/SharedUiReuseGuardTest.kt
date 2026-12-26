package com.nomoney.android.shell

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class SharedUiReuseGuardTest {

    private fun repoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".").canonicalFile
        return if (File(cwd, "settings.gradle.kts").exists()) cwd else cwd.parentFile
    }

    private fun uiKotlinSources(): List<File> {
        val root = repoRoot()
        val roots = listOf(
            File(root, "feature"),
            File(root, "androidApp/src/main/kotlin/com/nomoney/android/shell"),
            File(root, "androidApp/src/main/kotlin/com/nomoney/android/security"),
        )
        return roots
            .filter { it.exists() }
            .flatMap { dir ->
                dir.walkTopDown()
                    .filter { it.isFile && it.extension == "kt" && "Test" !in it.name && "/androidHostTest/" !in it.invariantSeparatorsPath && "/commonTest/" !in it.invariantSeparatorsPath }
                    .toList()
            }
            .sortedBy { it.invariantSeparatorsPath }
    }

    @Test
    fun `feature and shell screens do not keep local alias wrappers or legacy Chip imports`() {
        val forbiddenPatterns = listOf(
            "import com.nomoney.ui.chip.Chip" to "Use PixelChoiceChip / PixelActionChip / StatusBadge instead of legacy Chip",
            "private fun DiscreetActionPill(" to "Use CompactActionButton directly",
            "private fun ActionPill(" to "Use CompactActionButton directly",
            "private fun QuickHomeActionPill(" to "Remove dead handmade pill wrapper",
            "private fun NothingSelectablePill(" to "Use PixelChoiceChip directly",
            "private fun NothingPrimaryCta(" to "Use PrimaryCtaButton / FilledButton directly",
            "private fun NothingSheetInput(" to "Use NoMoneyTextField directly",
            "private fun SettingsSheetField(" to "Use NoMoneyTextField directly",
            "private fun FormTextField(" to "Use NoMoneyTextField directly",
            "private fun PagoMovilInput(" to "Use NoMoneyTextField directly",
            "private fun GrayDotChip(" to "Use PixelChoiceChip directly",
            "private fun ActionToolbarChip(" to "Use PixelActionChip directly",
        )

        val violations = mutableListOf<String>()
        for (file in uiKotlinSources()) {
            val text = file.readText()
            val rel = file.relativeTo(repoRoot()).invariantSeparatorsPath
            for ((needle, reason) in forbiddenPatterns) {
                if (needle in text) {
                    violations += "$rel -> '$needle' ($reason)"
                }
            }
        }

        assertTrue(
            violations.isEmpty(),
            "Found local UI wrappers or legacy controls bypassing shared core/ui:\n" + violations.joinToString("\n"),
        )
    }

    @Test
    fun `backup goals budgets recurring rates and security sheets use shared buttons instead of handmade clickable pills`() {
        val root = repoRoot()
        val targetFiles = listOf(
            "feature/backup/src/commonMain/kotlin/com/nomoney/feature/backup/BackupScreen.kt",
            "androidApp/src/main/kotlin/com/nomoney/android/security/BackupPassphraseSheet.kt",
            "feature/goals/src/commonMain/kotlin/com/nomoney/feature/goals/GoalsScreen.kt",
            "feature/budgets/src/commonMain/kotlin/com/nomoney/feature/budgets/BudgetsScreen.kt",
            "feature/recurring/src/commonMain/kotlin/com/nomoney/feature/recurring/RecurringScreen.kt",
            "feature/rates/src/commonMain/kotlin/com/nomoney/feature/rates/ConverterScreen.kt",
            "feature/settings/src/commonMain/kotlin/com/nomoney/feature/settings/SettingsScreen.kt",
            "feature/ledger/src/commonMain/kotlin/com/nomoney/feature/ledger/DashboardScreen.kt",
        )
        val handmadeCtaSnippets = listOf(
            "text = \"EXPORTAR RESPALDO JSON\"",
            "text = \"RESTAURAR DESDE ARCHIVO\"",
            "text = \"EXPORTAR MOVIMIENTOS CSV\"",
            "text = \"EXPORTAR CIFRADO\"",
            "text = \"EXPORTAR SIN CIFRAR\"",
            "text = \"DESCIFRAR Y RESTAURAR\"",
            "text = \"+ Aportar\"",
            "text = \"GUARDAR PIN\"",
            "text = \"CREAR PERFIL\"",
            "text = \"GUARDAR PERFIL\"",
            "text = \"COPIAR\"",
            "text = \"COMPARTIR\"",
            "text = \"Eliminar presupuesto\"",
        )

        val violations = mutableListOf<String>()
        for (rel in targetFiles) {
            val file = File(root, rel)
            val text = file.readText()
            for (snippet in handmadeCtaSnippets) {
                if (snippet in text) {
                    violations += "$rel still renders handmade BasicText button ($snippet) instead of NoMoneyButton/CompactActionButton"
                }
            }
        }

        assertTrue(
            violations.isEmpty(),
            "Found handmade pill buttons bypassing Dot Flow:\n" + violations.joinToString("\n"),
        )
    }
}
