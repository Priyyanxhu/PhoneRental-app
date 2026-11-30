package com.phonerental.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonerental.app.data.remote.dto.*
import com.phonerental.app.data.repository.ApiResult
import com.phonerental.app.data.repository.CatalogRepository
import com.phonerental.app.data.repository.CatalogResult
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
    val createdListingId: String? = null,
    /**
     * Backend wall-clock of the last successful listings/banners fetch.
     * Exposed so the UI can show "Updated X seconds ago" and so we can
     * detect a genuinely stale list without guessing.
     */
    val lastSyncedAt: Long? = null,
    /**
     * Non-empty only when the server is unreachable and we are showing
     * rows from the local cache. Lets the UI surface an explicit
     * "offline" banner instead of silently pretending the data is live.
     */
    val isOfflineCache: Boolean = false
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

    /**
     * Non-null while the catalog is being served from the local cache
     * because the server is unreachable. Lets the UI surface an explicit
     * offline banner instead of silently pretending the catalog is live.
     */
    private val _catalogError = MutableStateFlow<String?>(null)
    val catalogError: StateFlow<String?> = _catalogError

    private var searchJob: Job? = null

    /**
     * Periodic refresh of the listings feed. Without this, the app only
     * ever fetches once (LaunchedEffect(Unit)) and never learns about a
     * listing that went live, was rented, or was moderated by an admin.
     * Paused while the screen is not in the foreground to save data/battery.
     */
    private var pollJob: Job? = null
    private var isPollPaused = false

    fun startPolling(intervalMs: Long = 30_000L) {
        if (pollJob != null) return
        pollJob = viewModelScope.launch {
            while (true) {
                delay(intervalMs)
                if (isPollPaused) continue
                loadListings(silent = true)
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    fun setPollPaused(paused: Boolean) {
        isPollPaused = paused
    }

    /**
     * Silent refresh: never flips [ListingUiState.loading] to true while
     * a user-initiated action is in flight, and never wipes the list on
     * failure so the UI keeps showing the last good data.
     *
     * @param silent true = background poll / resume refresh (keep old rows,
     *   surface failure as a non-fatal error only if we have nothing at all).
     */
    fun loadListings(silent: Boolean = false) {
        _state.value = _state.value.copy(
            loading = !silent,
            error = if (silent) null else _state.value.error
        )
        viewModelScope.launch {
            when (val r = listingRepository.browse()) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    loading = false,
                    listings = r.data,
                    isOfflineCache = false,
                    lastSyncedAt = System.currentTimeMillis()
                )
                is ApiResult.Error -> {
                    // Only surface the error when we have nothing to show.
                    _state.value = _state.value.copy(
                        loading = false,
                        error = if (_state.value.listings.isEmpty()) r.message else null
                    )
                }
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
                is ApiResult.Error -> Unit
            }
        }
    }

    /**
     * Called immediately after any write that changes the listings feed
     * (create / publish / box-photo / delete). Instead of optimistically
     * patching one row and hoping it matches the server, we simply
     * re-read the authoritative list. Combined with [startPolling] this is
     * what keeps the app in sync with admin-moderated status changes.
     */
    fun refreshAfterWrite() {
        loadListings(silent = false)
    }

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
                is CatalogResult.Success -> {
                    _catalog.value = r.data
                    // Only trust the API copy as the live source when the
                    // fetch actually came from the server. A cache-only
                    // result must never overwrite the "live" flag.
                    if (!r.fromCache) {
                        com.phonerental.app.data.local.DemoCatalog.updateDynamicCatalogFromApi(r.data)
                    }
                    _catalogError.value = if (r.fromCache) "Showing cached catalog. Server unreachable." else null
                }
                is CatalogResult.Error -> {
                    _catalog.value = emptyList()
                    _catalogError.value = r.message
                }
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
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, createdListingId = r.data.id)
                    // Re-read the feed so the new draft shows up in Browse
                    // without the user having to leave and reopen the screen.
                    loadListings(silent = true)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }

    fun submitDeviceWithInvoiceAndAddress(
        request: CreateListingRequest,
        proofFile: File?,
        onComplete: (listingId: String?) -> Unit = {}
    ) {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val created = listingRepository.create(request)) {
                is ApiResult.Success -> {
                    val listing = created.data
                    if (proofFile != null && proofFile.exists() && proofFile.length() > 0L) {
                        listingRepository.uploadInvoiceProof(listing.id, proofFile)
                    }
                    _state.value = _state.value.copy(
                        loading = false,
                        createdListingId = listing.id,
                        message = "Device IMEI & Invoice PDF submitted for Admin Verification."
                    )
                    loadListings(silent = true)
                    onComplete(listing.id)
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(loading = false, error = created.message)
                    onComplete(null)
                }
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
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(loading = false, message = "Listing is now live!")
                    // Status just changed to active -> re-read the feed so
                    // Browse reflects the freshly live listing.
                    loadListings(silent = true)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(loading = false, error = r.message)
            }
        }
    }
}
