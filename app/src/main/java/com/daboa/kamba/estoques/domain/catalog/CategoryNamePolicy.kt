package com.daboa.kamba.estoques.domain.catalog

import java.text.Normalizer
import java.util.Locale

object CategoryNamePolicy {
    fun displayName(input: String): String = input.trim().replace(Regex("\\s+"), " ")

    fun normalizedName(input: String): String {
        val cleaned = displayName(input).lowercase(Locale.ROOT)
        return Normalizer.normalize(cleaned, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
    }

    fun validate(input: String): String? {
        val name = displayName(input)
        return when {
            name.isBlank() -> "O nome da categoria é obrigatório."
            name.length < 2 -> "O nome deve ter pelo menos 2 caracteres."
            name.length > 60 -> "O nome não pode ultrapassar 60 caracteres."
            else -> null
        }
    }
}
