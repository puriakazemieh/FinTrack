package com.kazemieh.person.di

import com.kazemieh.person.ui.add.AddPersonViewModel
import com.kazemieh.person.ui.delete.DeletePersonViewModel
import com.kazemieh.person.ui.detail.PersonDetailViewModel
import com.kazemieh.person.ui.list.PersonViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val transactionPersonModule = module {
    viewModel {
        PersonViewModel(
            debts = get(),
            checks = get(),
            analytics = get(),
            observePersonsUseCase = get(),
            updatePersonPositionsUseCase = get()
        )
    }
    viewModel { (personId: Long) ->
        PersonDetailViewModel(
            analytics = get(),
            personId = personId,
            observePersonsUseCase = get(),
            debtUseCases = get(),
            observeTransactionsUseCase = get(),
            installmentRepository = get(),
            checkRepository = get(),
            fixedExpenseRepository = get(),
            budgetRepository = get()
        )
    }
}
val transactionDeletePersonModule = module {
    viewModel {
        DeletePersonViewModel(
            analytics = get(),
            deletePersonUseCase = get()
        )
    }
}
val transactionAddPersonModule = module {
    viewModel {
        AddPersonViewModel(
            analytics = get(),
            addPersonUseCase = get(),
            updatePersonUseCase = get()
        )
    }
}
