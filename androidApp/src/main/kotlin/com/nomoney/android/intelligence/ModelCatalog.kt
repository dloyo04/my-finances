package com.nomoney.android.intelligence

import com.nomoney.ingestion.domain.LocalModelId

/** Pinned model revisions prevent silent changes to executable model data. */
internal enum class ModelArtifact(
    val id: LocalModelId,
    val label: String,
    val minimumRamMb: Long,
    val sizeBytes: Long,
    val sha256: String,
    repository: String,
    revision: String,
    val fileName: String,
) {
    QWEN(
        LocalModelId.QWEN_3_5_0_8B, "Qwen 3.5 0.8B", 5500, 486539264,
        "61c65dbcaa86461184df1b60a82941c5d3e65fb535411d1b2192ccf222e98b35",
        "litert-community/Qwen3.5-0.8B", "912e9e56825d52994dd6b0ebdedffad7c0eaf129",
        "Qwen3.5-0.8B_mixed48_h1024.litertlm",
    ),
    GEMMA(
        LocalModelId.GEMMA_4_E2B, "Gemma 4 E2B", 7500, 2481831936,
        "3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415",
        "litert-community/gemma-4-E2B-it-litert-lm", "c6a1202a829ddd234650c1adaebfa7215c935c8b",
        "gemma-4-E2B-it.litertlm",
    );

    val modelCard = "https://huggingface.co/$repository/tree/$revision"
    val downloadUrl = "https://huggingface.co/$repository/resolve/$revision/$fileName"
    val sizeLabel: String get() = when (this) {
        QWEN -> "487 MB"
        GEMMA -> "2,48 GB"
    }
}
