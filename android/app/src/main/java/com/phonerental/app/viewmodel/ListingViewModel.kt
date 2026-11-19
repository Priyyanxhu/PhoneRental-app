package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.*
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.CatalogRepository
import com.phonerental.app.data.repository.ListingRepository
import com.phonerental.app.data.session.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ListingUiState(
    val listings: List<ListingDto> = emptyList(),
    val banners: List<BannerDto> = emptyList(),
    val selectedListing: ListingDto? = null,
    val rentPreview: RentPreviewResponse? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val createdListingId: String? = null
)

@HiltViewModel
class ListingViewModel @Inject constructor(
    private val listingRepository: ListingRepository,
    private val catalogRepository: CatalogRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(ListingUiState())
    val state: StateFlow<ListingUiState> = _state

    // Signed-in user, used to tell an owner's own listing apart from one they
    // are renting: the owner confirms a handover (reverse pickup), everyone
    // else requests a rental that is delivered to them (forward).
    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUserId: StateFlow<String?> = _currentUserId

    private val _catalog = MutableStateFlow<List<PhoneModelDto>>(emptyList())
    val catalog: StateFlow<List<PhoneModelDto>> = _catalog

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            _currentUserId.value = sessionManager.current().userId
        }
        searchCatalog("")
    }

    fun loadListings() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = listingRepository.browse()) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, listings = r.data)
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
        viewModelScope.launch {
            when (val r = listingRepository.getBanners()) {
                is ApiResult.Success -> {
                    val activeBanners = r.data.filter { it.is_active }
                    if (activeBanners.isNotEmpty()) {
                        _state.value = _state.value.copy(banners = activeBanners)
                    }
                }
                is ApiResult.Error -> {}
            }
        }
    }

    fun loadListing(id: String) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = listingRepository.get(id)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, selectedListing = r.data)
                    r.data.let { previewRent(it.purchase_date, it.base_monthly_rent) }
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun searchCatalog(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            when (val r = catalogRepository.search(query)) {
                is ApiResult.Success -> _catalog.value = r.data
                is ApiResult.Error -> _catalog.value = emptyList()
            }
        }
    }

    fun previewRent(purchaseDate: String, baseRent: Double) {
        viewModelScope.launch {
            when (val r = listingRepository.previewRent(purchaseDate, baseRent)) {
                is ApiResult.Success -> _state.value = _state.value.copy(rentPreview = r.data)
                is ApiResult.Error -> Unit
            }
        }
    }

    fun createListing(request: CreateListingRequest) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = listingRepository.create(request)) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, createdListingId = r.data.id)
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun uploadBoxPhoto(listingId: String, file: File) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = listingRepository.uploadBoxPhoto(listingId, file)) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    loading = false,
                    message = "Box photo submitted. Awaiting admin verification."
                )
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun publish(listingId: String) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val r = listingRepository.publish(listingId)) {
                is ApiResult.Success -> _state.value = _state.value.copy(loading = false, message = "Listing is now live!")
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }
}
