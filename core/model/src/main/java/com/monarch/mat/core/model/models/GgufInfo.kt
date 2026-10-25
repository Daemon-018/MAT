package com.monarch.mat.core.model.models

/**
 * Header-level facts about a GGUF model file.
 *
 * Deliberately shallow: only the first metadata block is read, never the tensor
 * data, so discovery stays fast on multi-gigabyte files.
 */
data class GgufInfo(
    val version: Int,
    val tensorCount: Long,
    val metadataCount: Long,
    val architecture: String? = null,
    val modelName: String? = null,
    val fileType: Int? = null,
) {
    /** Human-readable quantization derived from `general.file_type`, when known. */
    val quantization: String?
        get() = fileType?.let { QUANTIZATION[it] }

    companion object {
        /**
         * llama.cpp `llama_ftype` values. Only the widely used ones are named;
         * unknown values stay `null` rather than being guessed.
         */
        val QUANTIZATION: Map<Int, String> = mapOf(
            0 to "F32",
            1 to "F16",
            2 to "Q4_0",
            3 to "Q4_1",
            7 to "Q8_0",
            8 to "Q5_0",
            9 to "Q5_1",
            10 to "Q2_K",
            11 to "Q3_K_S",
            12 to "Q3_K_M",
            13 to "Q3_K_L",
            14 to "Q4_K_S",
            15 to "Q4_K_M",
            16 to "Q5_K_S",
            17 to "Q5_K_M",
            18 to "Q6_K",
            19 to "IQ2_XXS",
            20 to "IQ2_XS",
            21 to "IQ3_XXS",
            22 to "IQ1_S",
            23 to "IQ4_NL",
            24 to "IQ3_S",
            25 to "IQ2_S",
            26 to "IQ4_XS",
            27 to "IQ1_M",
            28 to "BF16",
        )
    }
}
