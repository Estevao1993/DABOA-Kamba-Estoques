package com.daboa.kamba.estoques.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class CategoryNamePolicyTest {
    @Test
    fun displayNameTrimsAndCollapsesWhitespace() {
        assertEquals("Bebidas frias", CategoryNamePolicy.displayName("  Bebidas   frias  "))
    }

    @Test
    fun normalizedNameIgnoresCaseAccentsAndExtraWhitespace() {
        assertEquals(
            CategoryNamePolicy.normalizedName("  Bebidas  "),
            CategoryNamePolicy.normalizedName("BÉBIDAS")
        )
    }

    @Test
    fun validationRejectsBlankAndTooShortNames() {
        assertNotNull(CategoryNamePolicy.validate("   "))
        assertNotNull(CategoryNamePolicy.validate("A"))
    }

    @Test
    fun validationAcceptsNamesWithinLengthLimit() {
        assertNull(CategoryNamePolicy.validate("Medicamentos"))
        assertNotNull(CategoryNamePolicy.validate("A".repeat(61)))
    }
}
