package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.ArrayDeque
import javax.inject.Inject

sealed interface RentalFlowUiState {
    data object PhoneCard : RentalFlowUiState

    data class CompanyList(
        val companies: List<PhoneCompany>,
        val selectedCategory: String = "All Brands"
    ) : RentalFlowUiState

    data class SeriesList(
        val company: PhoneCompany,
        val series: List<PhoneSeries>
    ) : RentalFlowUiState

    data class VariantSelection(
        val company: PhoneCompany,
        val series: PhoneSeries,
        val model: PhoneModelOption,
        val availableModels: List<PhoneModelOption>,
        val variants: List<PhoneSpecVariant>,
        val selectedVariant: PhoneSpecVariant,
        val selectedDurationMonths: Int = 3,
        val calculatedMonthlyRent: Double,
        val calculatedSecurityDeposit: Double,
        val discountPercent: Int = 10
    ) : RentalFlowUiState
}

sealed interface RentalFlowIntent {
    data object OpenPhoneSelection : RentalFlowIntent
    data class SelectCompany(val company: PhoneCompany) : RentalFlowIntent
    data class SelectSeries(val series: PhoneSeries) : RentalFlowIntent
    data class SelectModel(val model: PhoneModelOption) : RentalFlowIntent
    data class SelectStorage(val storageGb: Int) : RentalFlowIntent
    data class SelectColor(val colorName: String) : RentalFlowIntent
    data class SelectDuration(val months: Int) : RentalFlowIntent
    data object NavigateBack : RentalFlowIntent
    data object ResetFlow : RentalFlowIntent
}

@HiltViewModel
class PhoneSelectionViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow<RentalFlowUiState>(RentalFlowUiState.PhoneCard)
    val uiState: StateFlow<RentalFlowUiState> = _uiState.asStateFlow()

    private val backStack = ArrayDeque<RentalFlowUiState>()

    fun onIntent(intent: RentalFlowIntent) {
        viewModelScope.launch {
            when (intent) {
                is RentalFlowIntent.OpenPhoneSelection -> openCompanySelection()
                is RentalFlowIntent.SelectCompany -> selectCompany(intent.company)
                is RentalFlowIntent.SelectSeries -> selectSeries(intent.series)
                is RentalFlowIntent.SelectModel -> selectModel(intent.model)
                is RentalFlowIntent.SelectStorage -> selectStorage(intent.storageGb)
                is RentalFlowIntent.SelectColor -> selectColor(intent.colorName)
                is RentalFlowIntent.SelectDuration -> selectDuration(intent.months)
                is RentalFlowIntent.NavigateBack -> handleBackNavigation()
                is RentalFlowIntent.ResetFlow -> resetFlow()
            }
        }
    }

    private fun pushState(newState: RentalFlowUiState) {
        backStack.push(_uiState.value)
        _uiState.value = newState
    }

    private fun openCompanySelection() {
        val companies = PhoneCatalogRepository.companies
        pushState(RentalFlowUiState.CompanyList(companies = companies))
    }

    private fun selectCompany(company: PhoneCompany) {
        val series = PhoneCatalogRepository.getSeriesForCompany(company.id)
        pushState(RentalFlowUiState.SeriesList(company = company, series = series))
    }

    private fun selectSeries(series: PhoneSeries) {
        val current = _uiState.value
        val company = if (current is RentalFlowUiState.SeriesList) {
            current.company
        } else {
            PhoneCatalogRepository.companies.find { it.id == series.companyId } ?: PhoneCatalogRepository.companies.first()
        }

        val models = PhoneCatalogRepository.getModelsForSeries(series.id)
        val defaultModel = models.firstOrNull() ?: return
        val variants = PhoneCatalogRepository.getVariantsForModel(defaultModel)
        val defaultVariant = variants.first()

        val monthlyRent = calculateMonthlyWithDiscount(defaultVariant.monthlyRent, 3)

        pushState(
            RentalFlowUiState.VariantSelection(
                company = company,
                series = series,
                model = defaultModel,
                availableModels = models,
                variants = variants,
                selectedVariant = defaultVariant,
                selectedDurationMonths = 3,
                calculatedMonthlyRent = monthlyRent,
                calculatedSecurityDeposit = defaultVariant.securityDeposit,
                discountPercent = 10
            )
        )
    }

    private fun selectModel(model: PhoneModelOption) {
        val current = _uiState.value as? RentalFlowUiState.VariantSelection ?: return
        val variants = PhoneCatalogRepository.getVariantsForModel(model)
        val defaultVariant = variants.first()
        val monthlyRent = calculateMonthlyWithDiscount(defaultVariant.monthlyRent, current.selectedDurationMonths)

        _uiState.value = current.copy(
            model = model,
            variants = variants,
            selectedVariant = defaultVariant,
            calculatedMonthlyRent = monthlyRent,
            calculatedSecurityDeposit = defaultVariant.securityDeposit
        )
    }

    private fun selectStorage(storageGb: Int) {
        val current = _uiState.value as? RentalFlowUiState.VariantSelection ?: return
        val matching = current.variants.find { it.storageGb == storageGb && it.colorName == current.selectedVariant.colorName }
            ?: current.variants.find { it.storageGb == storageGb }
            ?: return

        val monthlyRent = calculateMonthlyWithDiscount(matching.monthlyRent, current.selectedDurationMonths)

        _uiState.value = current.copy(
            selectedVariant = matching,
            calculatedMonthlyRent = monthlyRent,
            calculatedSecurityDeposit = matching.securityDeposit
        )
    }

    private fun selectColor(colorName: String) {
        val current = _uiState.value as? RentalFlowUiState.VariantSelection ?: return
        val matching = current.variants.find { it.colorName == colorName && it.storageGb == current.selectedVariant.storageGb }
            ?: current.variants.find { it.colorName == colorName }
            ?: return

        _uiState.value = current.copy(selectedVariant = matching)
    }

    private fun selectDuration(months: Int) {
        val current = _uiState.value as? RentalFlowUiState.VariantSelection ?: return
        val discount = when (months) {
            12 -> 20
            6 -> 15
            else -> 10
        }
        val monthlyRent = calculateMonthlyWithDiscount(current.selectedVariant.monthlyRent, months)

        _uiState.value = current.copy(
            selectedDurationMonths = months,
            discountPercent = discount,
            calculatedMonthlyRent = monthlyRent
        )
    }

    private fun calculateMonthlyWithDiscount(baseMonthly: Double, months: Int): Double {
        val discount = when (months) {
            12 -> 0.80 // 20% off
            6 -> 0.85  // 15% off
            else -> 0.90 // 10% off
        }
        return kotlin.math.round(baseMonthly * discount)
    }

    fun handleBackNavigation(): Boolean {
        if (!backStack.isEmpty()) {
            _uiState.value = backStack.pop()
            return true
        }
        return false
    }

    private fun resetFlow() {
        backStack.clear()
        _uiState.value = RentalFlowUiState.PhoneCard
    }
}

