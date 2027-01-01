package com.kazemieh.common.model

import kotlinx.serialization.Serializable

/**
 * مدل داده‌ای برای آیتم‌های لیست خرید.
 */
@Serializable
data class ShoppingItem(
    val id: Long = 0,
    val name: String,
    val isChecked: Boolean = false,
    val priority: Int = 0, // 0: Normal, 1: High
    val estimatedPrice: Double = 0.0,
    val currencyCode: String = "IRT",
    val reminderTime: Long? = null,
    val categoryId: Long? = null,
    val note: String? = null,
    val tags: List<Tag> = emptyList(),
    val position: Int = 0,
    override val updatedAt: Long = 0,
    override val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val quantity: Double? = null,
    val unit: String? = null,
    val unitPrice: Double? = null
) : SyncableEntity
