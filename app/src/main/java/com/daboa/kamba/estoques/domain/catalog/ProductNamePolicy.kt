package com.daboa.kamba.estoques.domain.catalog

import java.text.Normalizer
import java.util.Locale

object ProductNamePolicy {
 fun displayName(input: String): String = input.trim().replace(Regex("\\s+"), " ")
 fun normalized(input: String): String {
  val cleaned = displayName(input).lowercase(Locale.ROOT)
  return Normalizer.normalize(cleaned, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
 }
 fun validateName(input: String): String? {
  val name = displayName(input)
  return when {
   name.isBlank() -> "O nome do produto é obrigatório."
   name.length < 2 -> "O nome deve ter pelo menos 2 caracteres."
   name.length > 100 -> "O nome não pode ultrapassar 100 caracteres."
   else -> null
  }
 }
 fun validateCode(input: String): String? = when {
  input.trim().length > 64 -> "O código não pode ultrapassar 64 caracteres."
  input.trim().any { it.isWhitespace() } -> "O código não pode conter espaços."
  else -> null
 }
}
