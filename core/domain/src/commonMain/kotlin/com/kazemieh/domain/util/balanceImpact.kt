package com.kazemieh.domain.util

import com.kazemieh.common.model.Transaction
import com.kazemieh.common.model.balanceImpact as persistedBalanceImpact

fun Transaction.balanceImpact(): Map<Long, Long> = persistedBalanceImpact()
