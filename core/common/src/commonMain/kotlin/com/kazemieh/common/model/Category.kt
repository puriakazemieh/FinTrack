package com.kazemieh.common.model

import kotlinx.serialization.Serializable

@OptIn(kotlinx.serialization.InternalSerializationApi::class)
@Serializable
data class Category(
    val id: Long? = null,
    val name: String,
    val description: String? = null,
    val type: TransactionType = TransactionType.INCOME,
    val colorId: Int,
    val iconId: Int,
    val position: Int = 0,
    val parentId: Long? = null,
    val isDefault: Boolean = false,
    override val updatedAt: Long = 0,
    override val syncStatus: SyncStatus = SyncStatus.SYNCED
) : SyncableEntity


@OptIn(kotlinx.serialization.InternalSerializationApi::class)
@Serializable
data class CategorySum(
    val categoryId: Long,
    val name: String,
    val totalAmount: Long,
    val type: TransactionType,
    val colorId: Int,
    val iconId: Int
)

/** A category total kept in the currency recorded on its transactions. */
data class ExpenseCategoryTotal(
    val categoryId: Long,
    val name: String,
    val iconId: Int,
    val colorId: Int,
    val currencyCode: String,
    val amount: Long
)
