package com.daboa.kamba.estoques.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import com.daboa.kamba.estoques.domain.catalog.CategoryNamePolicy
import com.daboa.kamba.estoques.domain.catalog.SectorNamePolicy
import com.daboa.kamba.estoques.domain.catalog.ProductNamePolicy
import com.daboa.kamba.estoques.security.PasswordHasher
import java.util.Locale

/**
 * Canonical plaintext snapshot codec. The returned bytes must only be persisted
 * inside the authenticated encrypted backup envelope.
 */
object BackupSnapshotCodec {
    private val MAGIC = byteArrayOf(0x44, 0x41, 0x42, 0x4f, 0x41, 0x53, 0x4e, 0x50) // DABOASNP
    const val CURRENT_VERSION = 1
    private const val MAX_COLLECTION_ITEMS = 100_000
    private const val MAX_STRING_BYTES = 1_048_576
    private const val MAX_SECRET_BYTES = 4_096
    private const val MAX_SNAPSHOT_BYTES = 64 * 1024 * 1024

    data class Snapshot(
        val backupId: String,
        val createdAtUtcMillis: Long,
        val users: List<UserRecord>,
        val auditEvents: List<AuditRecord>,
        val categories: List<CategoryRecord>,
        val sectors: List<SectorRecord>,
        val products: List<ProductRecord>
    )

    data class UserRecord(
        val id: String,
        val displayName: String,
        val loginNormalized: String,
        val passwordHash: ByteArray,
        val passwordSalt: ByteArray,
        val passwordScheme: String,
        val passwordCost: Int,
        val isActive: Boolean,
        val isInitialAdmin: Boolean,
        val createdAtUtcMillis: Long,
        val updatedAtUtcMillis: Long
    )

    data class AuditRecord(
        val id: Long,
        val eventType: String,
        val userId: String?,
        val occurredAtUtcMillis: Long,
        val resultCode: String
    )

    data class CategoryRecord(
        val id: String,
        val name: String,
        val nameNormalized: String,
        val isActive: Boolean,
        val createdAtUtcMillis: Long,
        val updatedAtUtcMillis: Long
    )

    data class SectorRecord(
        val id: String,
        val name: String,
        val nameNormalized: String,
        val isActive: Boolean,
        val createdAtUtcMillis: Long,
        val updatedAtUtcMillis: Long
    )

    data class ProductRecord(
        val id: String,
        val name: String,
        val nameNormalized: String,
        val code: String?,
        val codeNormalized: String?,
        val categoryId: String,
        val baseUnit: String,
        val quantityType: String,
        val isActive: Boolean,
        val createdAtUtcMillis: Long,
        val updatedAtUtcMillis: Long
    )

    fun encode(snapshot: Snapshot): ByteArray {
        validate(snapshot)
        val bytes = BoundedByteArrayOutputStream(MAX_SNAPSHOT_BYTES)
        DataOutputStream(bytes).use { out ->
            out.write(MAGIC)
            out.writeInt(CURRENT_VERSION)
            out.writeString(snapshot.backupId)
            out.writeLong(snapshot.createdAtUtcMillis)

            out.writeInt(snapshot.users.size)
            snapshot.users.sortedBy { it.id }.forEach { user ->
                out.writeString(user.id)
                out.writeString(user.displayName)
                out.writeString(user.loginNormalized)
                out.writeBytesField(user.passwordHash, MAX_SECRET_BYTES)
                out.writeBytesField(user.passwordSalt, MAX_SECRET_BYTES)
                out.writeString(user.passwordScheme)
                out.writeInt(user.passwordCost)
                out.writeBoolean(user.isActive)
                out.writeBoolean(user.isInitialAdmin)
                out.writeLong(user.createdAtUtcMillis)
                out.writeLong(user.updatedAtUtcMillis)
            }

            out.writeInt(snapshot.auditEvents.size)
            snapshot.auditEvents.sortedBy { it.id }.forEach { event ->
                out.writeLong(event.id)
                out.writeString(event.eventType)
                out.writeNullableString(event.userId)
                out.writeLong(event.occurredAtUtcMillis)
                out.writeString(event.resultCode)
            }

            out.writeInt(snapshot.categories.size)
            snapshot.categories.sortedBy { it.id }.forEach { category ->
                out.writeString(category.id)
                out.writeString(category.name)
                out.writeString(category.nameNormalized)
                out.writeBoolean(category.isActive)
                out.writeLong(category.createdAtUtcMillis)
                out.writeLong(category.updatedAtUtcMillis)
            }

            out.writeInt(snapshot.sectors.size)
            snapshot.sectors.sortedBy { it.id }.forEach { sector ->
                out.writeString(sector.id)
                out.writeString(sector.name)
                out.writeString(sector.nameNormalized)
                out.writeBoolean(sector.isActive)
                out.writeLong(sector.createdAtUtcMillis)
                out.writeLong(sector.updatedAtUtcMillis)
            }

            out.writeInt(snapshot.products.size)
            snapshot.products.sortedBy { it.id }.forEach { product ->
                out.writeString(product.id)
                out.writeString(product.name)
                out.writeString(product.nameNormalized)
                out.writeNullableString(product.code)
                out.writeNullableString(product.codeNormalized)
                out.writeString(product.categoryId)
                out.writeString(product.baseUnit)
                out.writeString(product.quantityType)
                out.writeBoolean(product.isActive)
                out.writeLong(product.createdAtUtcMillis)
                out.writeLong(product.updatedAtUtcMillis)
            }
        }
        return bytes.toByteArray().also {
            require(it.size <= MAX_SNAPSHOT_BYTES) { "Snapshot exceeds the maximum supported size" }
        }
    }

    fun decode(encoded: ByteArray): Snapshot = decodeInternal(encoded, {})

    internal fun decodeWithFailureInjection(
        encoded: ByteArray,
        afterUsersDecoded: (List<UserRecord>) -> Unit
    ): Snapshot = decodeInternal(encoded, afterUsersDecoded)

    private fun decodeInternal(
        encoded: ByteArray,
        afterUsersDecoded: (List<UserRecord>) -> Unit
    ): Snapshot {
        require(encoded.size in (MAGIC.size + 4)..MAX_SNAPSHOT_BYTES) { "Invalid snapshot size" }
        val input = DataInputStream(ByteArrayInputStream(encoded))
        val users = mutableListOf<UserRecord>()
        var ownershipTransferred = false
        try {
            val magic = ByteArray(MAGIC.size)
            input.readFully(magic)
            require(magic.contentEquals(MAGIC)) { "Invalid snapshot magic" }
            val version = input.readInt()
            require(version == CURRENT_VERSION) { "Unsupported snapshot version" }
            val backupId = input.readString()
            val createdAt = input.readLong()

            repeat(input.readCount()) {
                var passwordHash: ByteArray? = null
                var passwordSalt: ByteArray? = null
                try {
                    val id = input.readString()
                    val displayName = input.readString()
                    val loginNormalized = input.readString()
                    passwordHash = input.readBytesField(MAX_SECRET_BYTES)
                    passwordSalt = input.readBytesField(MAX_SECRET_BYTES)
                    val passwordScheme = input.readString()
                    val passwordCost = input.readInt()
                    val isActive = input.readStrictBoolean()
                    val isInitialAdmin = input.readStrictBoolean()
                    val createdAtUtcMillis = input.readLong()
                    val updatedAtUtcMillis = input.readLong()
                    users += UserRecord(
                        id = id,
                        displayName = displayName,
                        loginNormalized = loginNormalized,
                        passwordHash = passwordHash,
                        passwordSalt = passwordSalt,
                        passwordScheme = passwordScheme,
                        passwordCost = passwordCost,
                        isActive = isActive,
                        isInitialAdmin = isInitialAdmin,
                        createdAtUtcMillis = createdAtUtcMillis,
                        updatedAtUtcMillis = updatedAtUtcMillis
                    )
                    passwordHash = null
                    passwordSalt = null
                } finally {
                    passwordHash?.fill(0)
                    passwordSalt?.fill(0)
                }
            }
            afterUsersDecoded(users)

            val events = List(input.readCount()) {
                AuditRecord(
                    id = input.readLong(),
                    eventType = input.readString(),
                    userId = input.readNullableString(),
                    occurredAtUtcMillis = input.readLong(),
                    resultCode = input.readString()
                )
            }
            val categories = List(input.readCount()) {
                CategoryRecord(
                    id = input.readString(),
                    name = input.readString(),
                    nameNormalized = input.readString(),
                    isActive = input.readStrictBoolean(),
                    createdAtUtcMillis = input.readLong(),
                    updatedAtUtcMillis = input.readLong()
                )
            }
            val sectors = List(input.readCount()) {
                SectorRecord(
                    id = input.readString(),
                    name = input.readString(),
                    nameNormalized = input.readString(),
                    isActive = input.readStrictBoolean(),
                    createdAtUtcMillis = input.readLong(),
                    updatedAtUtcMillis = input.readLong()
                )
            }
            val products = List(input.readCount()) {
                ProductRecord(
                    id = input.readString(),
                    name = input.readString(),
                    nameNormalized = input.readString(),
                    code = input.readNullableString(),
                    codeNormalized = input.readNullableString(),
                    categoryId = input.readString(),
                    baseUnit = input.readString(),
                    quantityType = input.readString(),
                    isActive = input.readStrictBoolean(),
                    createdAtUtcMillis = input.readLong(),
                    updatedAtUtcMillis = input.readLong()
                )
            }
            require(input.available() == 0) { "Unexpected trailing snapshot data" }
            val decoded = Snapshot(backupId, createdAt, users.toList(), events, categories, sectors, products)
            validate(decoded)
            ownershipTransferred = true
            return decoded
        } catch (e: EOFException) {
            throw IllegalArgumentException("Truncated snapshot", e)
        } finally {
            if (!ownershipTransferred) {
                users.forEach {
                    it.passwordHash.fill(0)
                    it.passwordSalt.fill(0)
                }
            }
        }
    }

    fun validate(snapshot: Snapshot) {
        require(snapshot.backupId.isNotBlank()) { "Backup ID is required" }
        require(snapshot.createdAtUtcMillis >= 0) { "Invalid snapshot timestamp" }
        require(snapshot.users.size <= MAX_COLLECTION_ITEMS)
        require(snapshot.auditEvents.size <= MAX_COLLECTION_ITEMS)
        require(snapshot.categories.size <= MAX_COLLECTION_ITEMS)
        require(snapshot.sectors.size <= MAX_COLLECTION_ITEMS)
        require(snapshot.products.size <= MAX_COLLECTION_ITEMS)

        requireUnique(snapshot.users.map { it.id }, "user ID")
        requireUnique(snapshot.users.map { it.loginNormalized }, "normalized login")
        requireUnique(snapshot.categories.map { it.id }, "category ID")
        requireUnique(snapshot.categories.map { it.nameNormalized }, "normalized category name")
        requireUnique(snapshot.sectors.map { it.id }, "sector ID")
        requireUnique(snapshot.sectors.map { it.nameNormalized }, "normalized sector name")
        requireUnique(snapshot.auditEvents.map { it.id }, "audit event ID")
        requireUnique(snapshot.products.map { it.id }, "product ID")
        requireUnique(snapshot.products.mapNotNull { it.codeNormalized }, "normalized product code")
        val categoryIds = snapshot.categories.map { it.id }.toSet()
         snapshot.users.forEach {
            require(it.id.isNotBlank())
            require(it.displayName == it.displayName.trim() && it.displayName.length in 2..80)
            require(it.loginNormalized == it.loginNormalized.trim().lowercase(Locale.ROOT))
            require(it.loginNormalized.length in 3..32)
            require(it.loginNormalized.all { char -> char.isLetterOrDigit() || char == '.' || char == '_' || char == '-' })
            require(it.passwordHash.size == PasswordHasher.KEY_BITS / 8)
            require(it.passwordSalt.size == PasswordHasher.SALT_BYTES)
            require(it.passwordScheme == PasswordHasher.SCHEME)
            require(it.passwordCost in 10_000..1_000_000)
            require(it.createdAtUtcMillis >= 0 && it.updatedAtUtcMillis >= 0)
        }
        snapshot.auditEvents.forEach {
            require(it.id > 0 && it.eventType.isNotBlank() && it.resultCode.isNotBlank())
            require(it.occurredAtUtcMillis >= 0)
        }
        snapshot.categories.forEach {
            require(it.id.isNotBlank() && it.name.isNotBlank() && it.nameNormalized.isNotBlank())
            require(CategoryNamePolicy.validate(it.name) == null)
            require(CategoryNamePolicy.displayName(it.name) == it.name)
            require(CategoryNamePolicy.normalizedName(it.name) == it.nameNormalized)
            require(it.createdAtUtcMillis >= 0 && it.updatedAtUtcMillis >= 0)
        }
        snapshot.sectors.forEach {
            require(it.id.isNotBlank() && it.name.isNotBlank() && it.nameNormalized.isNotBlank())
            require(SectorNamePolicy.validate(it.name) == null)
            require(SectorNamePolicy.displayName(it.name) == it.name)
            require(SectorNamePolicy.normalizedName(it.name) == it.nameNormalized)
            require(it.createdAtUtcMillis >= 0 && it.updatedAtUtcMillis >= 0)
        }
        snapshot.products.forEach {
            require(it.id.isNotBlank())
            require(it.name.isNotBlank() && it.name == ProductNamePolicy.displayName(it.name))
            require(ProductNamePolicy.validateName(it.name) == null)
            require(ProductNamePolicy.normalized(it.name) == it.nameNormalized)
            require(it.categoryId in categoryIds)
            require(it.baseUnit in setOf("un", "kg", "g", "L", "mL", "m"))
            require(it.quantityType in setOf("CONTAVEL", "MENSURAVEL"))
            require(
                (it.quantityType == "CONTAVEL" && it.baseUnit == "un") ||
                    (it.quantityType == "MENSURAVEL" && it.baseUnit != "un")
            )
            if (it.code == null) {
                require(it.codeNormalized == null)
            } else {
                require(it.code.isNotBlank() && it.code == it.code.trim())
                require(ProductNamePolicy.validateCode(it.code) == null)
                require(it.codeNormalized == ProductNamePolicy.normalized(it.code))
            }
            require(it.createdAtUtcMillis >= 0 && it.updatedAtUtcMillis >= 0)
        }
    }

    private fun requireUnique(values: List<Any>, label: String) {
        require(values.toSet().size == values.size) { "Duplicate $label" }
    }

    private fun DataOutputStream.writeString(value: String) {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_STRING_BYTES) { "String exceeds maximum size" }
        writeInt(bytes.size)
        write(bytes)
    }

    private fun DataInputStream.readString(): String {
        val size = readInt()
        require(size in 0..MAX_STRING_BYTES) { "Invalid string length" }
        val bytes = ByteArray(size)
        readFully(bytes)
        return try {
            StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid UTF-8 string", e)
        }
    }

    private fun DataOutputStream.writeNullableString(value: String?) {
        writeBoolean(value != null)
        if (value != null) writeString(value)
    }

    private fun DataInputStream.readNullableString(): String? =
        if (readStrictBoolean()) readString() else null

    private fun DataOutputStream.writeBytesField(value: ByteArray, max: Int) {
        require(value.size in 1..max) { "Invalid byte field length" }
        writeInt(value.size)
        write(value)
    }

    private fun DataInputStream.readBytesField(max: Int): ByteArray {
        val size = readInt()
        require(size in 1..max) { "Invalid byte field length" }
        return ByteArray(size).also { readFully(it) }
    }

    private fun DataInputStream.readStrictBoolean(): Boolean = when (readUnsignedByte()) {
        0 -> false
        1 -> true
        else -> throw IllegalArgumentException("Invalid boolean encoding")
    }

    private fun DataInputStream.readCount(): Int {
        val count = readInt()
        require(count in 0..MAX_COLLECTION_ITEMS) { "Invalid collection count" }
        return count
    }

    private class BoundedByteArrayOutputStream(private val limit: Int) : ByteArrayOutputStream() {
        override fun write(value: Int) {
            check(size() < limit) { "Snapshot exceeds the maximum supported size" }
            super.write(value)
        }

        override fun write(buffer: ByteArray, offset: Int, length: Int) {
            check(length >= 0 && size().toLong() + length <= limit) {
                "Snapshot exceeds the maximum supported size"
            }
            super.write(buffer, offset, length)
        }
    }
}
