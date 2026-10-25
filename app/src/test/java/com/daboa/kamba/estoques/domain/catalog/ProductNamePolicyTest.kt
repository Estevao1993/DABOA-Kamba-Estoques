package com.daboa.kamba.estoques.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductNamePolicyTest {
 @Test fun trimsAndNormalizesNamesIgnoringCaseAndAccents() {
  assertEquals("Arroz integral", ProductNamePolicy.displayName("  Arroz   integral "))
  assertEquals("arroz integral", ProductNamePolicy.normalized("ARROZ INTEGRAL"))
  assertEquals("cafe", ProductNamePolicy.normalized("Café"))
 }
 @Test fun validatesRequiredNameAndCode() {
  assertEquals("O nome do produto é obrigatório.", ProductNamePolicy.validateName(" "))
  assertNull(ProductNamePolicy.validateName("Arroz"))
  assertNull(ProductNamePolicy.validateCode(""))
  assertEquals("O código não pode conter espaços.", ProductNamePolicy.validateCode("AB 12"))
 }
}
