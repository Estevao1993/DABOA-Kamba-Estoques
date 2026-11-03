package com.daboa.kamba.estoques.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupSnapshotCodecTest {

    @Test
    fun roundTrip_preservesAllCurrentSnapshotSections() {
        val original = sampleSnapshot()
        val decoded = BackupSnapshotCodec.decode(BackupSnapshotCodec.encode(original))

        assertEquals(original.backupId, decoded.backupId)
        assertEquals(original.createdAtUtcMillis, decoded.createdAtUtcMillis)
        assertEquals(original.users.size, decoded.users.size)
        assertEquals(original.users.single().id, decoded.users.single().id)
        assertArrayEquals(original.users.single().passwordHash, decoded.users.single().passwordHash)
        assertArrayEquals(original.users.single().passwordSalt, decoded.users.single().passwordSalt)
        assertEquals(original.auditEvents, decoded.auditEvents)
        assertEquals(original.categories, decoded.categories)
        assertEquals(original.sectors, decoded.sectors)
        assertEquals(original.products, decoded.products)
    }

    @Test
    fun encode_isDeterministicRegardlessOfInputCollectionOrder() {
        val first = sampleSnapshot()
        val second = first.copy(
            users = first.users.reversed(),
            auditEvents = first.auditEvents.reversed(),
            categories = first.categories.reversed(),
            sectors = first.sectors.reversed(),
            products = first.products.reversed()
        )
        assertArrayEquals(BackupSnapshotCodec.encode(first), BackupSnapshotCodec.encode(second))
    }

    @Test
    fun decode_rejectsTruncatedSnapshot() {
        val encoded = BackupSnapshotCodec.encode(sampleSnapshot())
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotCodec.decode(encoded.copyOf(encoded.size - 1))
        }
    }

    @Test
    fun decode_rejectsTrailingBytes() {
        val encoded = BackupSnapshotCodec.encode(sampleSnapshot()) + byteArrayOf(0x01)
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotCodec.decode(encoded)
        }
    }

    @Test
    fun decode_rejectsMalformedUtf8() {
        val encoded = BackupSnapshotCodec.encode(sampleSnapshot())
        encoded[16] = 0xff.toByte()
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotCodec.decode(encoded)
        }
    }

    @Test
    fun encode_rejectsCategoryNameThatDoesNotMatchNormalizationPolicy() {
        val snapshot = sampleSnapshot()
        val invalid = snapshot.categories.single().copy(nameNormalized = "bebida")
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotCodec.encode(snapshot.copy(categories = listOf(invalid)))
        }
    }

    @Test
    fun encode_rejectsProductReferencingUnknownCategory() {
        val snapshot = sampleSnapshot()
        val invalid = snapshot.products.single().copy(categoryId = "missing-category")
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotCodec.encode(snapshot.copy(products = listOf(invalid)))
        }
    }

    @Test
    fun encode_rejectsProductCodeWithIncorrectNormalization() {
        val snapshot = sampleSnapshot()
        val invalid = snapshot.products.single().copy(codeNormalized = "other-code")
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotCodec.encode(snapshot.copy(products = listOf(invalid)))
        }
    }

    @Test
    fun encode_rejectsIncompatibleProductUnitAndQuantityType() {
        val snapshot = sampleSnapshot()
        val invalid = snapshot.products.single().copy(quantityType = "CONTAVEL")
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotCodec.encode(snapshot.copy(products = listOf(invalid)))
        }
    }

    @Test
    fun encode_rejectsDuplicateNormalizedCategoryNames() {
        val snapshot = sampleSnapshot()
        val duplicate = snapshot.categories.first().copy(id = "category-2")
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotCodec.encode(snapshot.copy(categories = snapshot.categories + duplicate))
        }
    }

    private fun sampleSnapshot() = BackupSnapshotCodec.Snapshot(
        backupId = "backup-test-001",
        createdAtUtcMillis = 1_800_000_000_000,
        users = listOf(
            BackupSnapshotCodec.UserRecord(
                id = "user-1",
                displayName = "Administrador",
                loginNormalized = "admin",
                passwordHash = ByteArray(32) { (it + 1).toByte() },
                passwordSalt = ByteArray(16) { (it + 1).toByte() },
                passwordScheme = "PBKDF2WithHmacSHA256",
                passwordCost = 120_000,
                isActive = true,
                isInitialAdmin = true,
                createdAtUtcMillis = 1_700_000_000_000,
                updatedAtUtcMillis = 1_700_000_000_000
            )
        ),
        auditEvents = listOf(
            BackupSnapshotCodec.AuditRecord(
                id = 7,
                eventType = "LOGIN",
                userId = "user-1",
                occurredAtUtcMillis = 1_700_000_000_100,
                resultCode = "SUCCESS"
            )
        ),
        categories = listOf(
            BackupSnapshotCodec.CategoryRecord(
                id = "category-1",
                name = "Bebidas",
                nameNormalized = "bebidas",
                isActive = true,
                createdAtUtcMillis = 1_700_000_000_000,
                updatedAtUtcMillis = 1_700_000_000_000
            )
        ),
        sectors = listOf(
            BackupSnapshotCodec.SectorRecord(
                id = "sector-1",
                name = "Armazém",
                nameNormalized = "armazem",
                isActive = true,
                createdAtUtcMillis = 1_700_000_000_000,
                updatedAtUtcMillis = 1_700_000_000_000
            )
        ),
        products = listOf(
            BackupSnapshotCodec.ProductRecord(
                id = "product-1",
                name = "Arroz integral",
                nameNormalized = "arroz integral",
                code = "SKU-1",
                codeNormalized = "sku-1",
                categoryId = "category-1",
                baseUnit = "kg",
                quantityType = "MENSURAVEL",
                isActive = true,
                createdAtUtcMillis = 1_700_000_000_000,
                updatedAtUtcMillis = 1_700_000_000_000
            )
        )
    )
}
