package com.kazemieh.common.model

/** Selected occurrence and record version. Storage revalidates the complete snapshot atomically. */
data class InstallmentPaymentRequest(
    val installment: Installment,
    val nextDueDate: Long
)
