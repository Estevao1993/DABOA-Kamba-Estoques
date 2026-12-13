package com.daboa.kamba.roomv5prototype

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "prototype_products")
data class PrototypeProductEntity(
    @PrimaryKey val id: String
)

@Entity(tableName = "prototype_locations")
data class PrototypeLocationEntity(
    @PrimaryKey val id: String
)

@Entity(
    tableName = "prototype_lots",
    foreignKeys = [
        ForeignKey(
            entity = PrototypeProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["product_id"])]
)
data class PrototypeLotEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "product_id") val productId: String
)

/**
 * Room creates the named unique indexes. The database callback replaces their
 * definitions with partial indexes, preserving the exact names/columns/uniqueness
 * Room expects while adding the required NULL/non-NULL predicates.
 */
@Entity(
    tableName = "prototype_local_balance_projection",
    foreignKeys = [
        ForeignKey(
            entity = PrototypeProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PrototypeLocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["location_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PrototypeLotEntity::class,
            parentColumns = ["id"],
            childColumns = ["lot_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(
            name = "ux_local_balance_without_lot",
            value = ["product_id", "location_id", "bucket_type"],
            unique = true
        ),
        Index(
            name = "ux_local_balance_with_lot",
            value = ["product_id", "location_id", "bucket_type", "lot_id"],
            unique = true
        )
    ]
)
data class PrototypeLocalBalanceEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "location_id") val locationId: String,
    @ColumnInfo(name = "bucket_type") val bucketType: String,
    @ColumnInfo(name = "lot_id") val lotId: String?,
    @ColumnInfo(name = "quantity_atoms") val quantityAtoms: Long,
    @ColumnInfo(name = "quantity_scale") val quantityScale: Int
)

@Entity(
    tableName = "prototype_transit_accounts",
    foreignKeys = [
        ForeignKey(
            entity = PrototypeProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PrototypeLotEntity::class,
            parentColumns = ["id"],
            childColumns = ["lot_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["product_id"]), Index(value = ["lot_id"])]
)
data class PrototypeTransitAccountEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "lot_id") val lotId: String?,
    @ColumnInfo(name = "opened_atoms") val openedAtoms: Long
)

@Entity(
    tableName = "prototype_transit_balance_projection",
    foreignKeys = [
        ForeignKey(
            entity = PrototypeTransitAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["transit_account_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["transit_account_id"], unique = true)]
)
data class PrototypeTransitBalanceEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "transit_account_id") val transitAccountId: String,
    @ColumnInfo(name = "quantity_atoms") val quantityAtoms: Long
)

@Entity(
    tableName = "prototype_movements",
    indices = [Index(value = ["ledger_sequence"], unique = true)]
)
data class PrototypeMovementEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "movement_status") val movementStatus: String,
    @ColumnInfo(name = "ledger_sequence") val ledgerSequence: Long?
)
