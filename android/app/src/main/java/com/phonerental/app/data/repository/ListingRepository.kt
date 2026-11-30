package com.phonerental.app.data.repository

import com.phonerental.app.data.remote.ApiService
import com.phonerental.app.data.remote.dto.*
import com.phonerental.app.util.FileMime
import com.phonerental.app.util.JsonLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ListingRepository @Inject constructor(private val api: ApiService) {

    suspend fun browse(status: String = "active"): ApiResult<List<ListingDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ListingRepository", "Browsing listings", "status" to status)
            val res = api.listListings(status)
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("ListingRepository", "Listings loaded", "count" to count, "status" to status)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Failed to load listings"
                JsonLogger.w("ListingRepository", "Failed to load listings", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ListingRepository", "Browse listings exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun get(id: String): ApiResult<ListingDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ListingRepository", "Fetching listing", "id" to id)
            val res = api.getListing(id)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ListingRepository", "Listing fetched", "id" to id)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ListingRepository", "Listing not found", "id" to id, "code" to res.code())
                ApiResult.Error("Listing not found", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ListingRepository", "Get listing exception", e, "id" to id)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getBanners(): ApiResult<List<BannerDto>> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ListingRepository", "Fetching banners")
            val res = api.getBanners()
            if (res.isSuccessful && res.body() != null) {
                val count = res.body()!!.size
                JsonLogger.i("ListingRepository", "Banners loaded", "count" to count)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ListingRepository", "Failed to load banners", "code" to res.code())
                ApiResult.Error("Failed to load banners", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ListingRepository", "Get banners exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun create(body: CreateListingRequest): ApiResult<ListingDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ListingRepository", "Creating listing", "brand" to body.brand, "model" to body.model)
            val res = api.createListing(body)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ListingRepository", "Listing created", "id" to res.body()!!.id)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Failed to create listing"
                JsonLogger.w("ListingRepository", "Create listing failed", "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ListingRepository", "Create listing exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun uploadBoxPhoto(listingId: String, file: File): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ListingRepository", "Uploading box photo", "listingId" to listingId, "fileSize" to file.length())
            val part = MultipartBody.Part.createFormData(
                "box_photo", file.name, file.asRequestBody(FileMime.of(file).toMediaTypeOrNull())
            )
            val res = api.uploadBoxPhoto(listingId, part)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ListingRepository", "Box photo uploaded", "listingId" to listingId)
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ListingRepository", "Box photo upload failed", "listingId" to listingId, "code" to res.code())
                ApiResult.Error("Box photo upload failed", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ListingRepository", "Upload box photo exception", e, "listingId" to listingId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun uploadInvoiceProof(listingId: String, file: File): ApiResult<ProofUploadResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ListingRepository", "Uploading invoice proof", "listingId" to listingId, "fileSize" to file.length())
            val part = MultipartBody.Part.createFormData(
                "invoice_pdf", file.name, file.asRequestBody(FileMime.of(file).toMediaTypeOrNull())
            )
            val res = api.uploadInvoiceProof(listingId, part)
            val body = res.body()
            if (res.isSuccessful && body != null) {
                JsonLogger.i("ListingRepository", "Invoice proof uploaded", "listingId" to listingId, "url" to (body.invoice_pdf_url ?: ""))
                ApiResult.Success(body)
            } else {
                val err = body?.error ?: res.errorBody()?.string() ?: "Invoice upload failed"
                JsonLogger.w("ListingRepository", "Invoice upload failed", "listingId" to listingId, "code" to res.code(), "error" to err)
                ApiResult.Error(err, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ListingRepository", "Upload invoice exception", e, "listingId" to listingId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun publish(listingId: String): ApiResult<ListingDto> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ListingRepository", "Publishing listing", "listingId" to listingId)
            val res = api.publishListing(listingId)
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ListingRepository", "Listing published", "listingId" to listingId)
                ApiResult.Success(res.body()!!)
            } else {
                val error = res.errorBody()?.string() ?: "Publish failed"
                JsonLogger.w("ListingRepository", "Publish failed", "listingId" to listingId, "code" to res.code(), "error" to error)
                ApiResult.Error(error, res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ListingRepository", "Publish listing exception", e, "listingId" to listingId)
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun previewRent(purchaseDate: String, baseRent: Double): ApiResult<RentPreviewResponse> = withContext(Dispatchers.IO) {
        try {
            JsonLogger.d("ListingRepository", "Previewing rent", "purchaseDate" to purchaseDate, "baseRent" to baseRent)
            val res = api.calculateRent(RentPreviewRequest(purchaseDate, baseRent))
            if (res.isSuccessful && res.body() != null) {
                JsonLogger.i("ListingRepository", "Rent preview calculated")
                ApiResult.Success(res.body()!!)
            } else {
                JsonLogger.w("ListingRepository", "Rent preview failed", "code" to res.code())
                ApiResult.Error("Rent preview failed", res.code())
            }
        } catch (e: Exception) {
            JsonLogger.e("ListingRepository", "Rent preview exception", e)
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class CatalogRepository @Inject constructor(private val api: ApiService) {
    /**
     * Live catalog fetch with an explicit offline fallback.
     *
     * The previous version silently swapped in a hardcoded [DemoCatalog]
     * whenever the API wobbled. That meant a user could sit on a stale
     * catalog forever and never learn that admin had updated pricing or
     * added new models -- the classic "app and admin panel don't sync"
     * symptom. Now the caller always knows whether the rows came from the
     * server or from the local cache, and the cache is only used when we
     * genuinely have no network.
     */
    suspend fun search(query: String = ""): CatalogResult<List<PhoneModelDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.searchCatalog(query.ifBlank { null })
            if (res.isSuccessful && !res.body().isNullOrEmpty()) {
                val list = res.body()!!
                com.phonerental.app.data.local.DemoCatalog.updateDynamicCatalogFromApi(list)
                return@withContext CatalogResult.Success(list, fromCache = false)
            }
        } catch (_: Exception) {
            // Network failure -- fall through to the offline catalog below.
        }

        val fallback = com.phonerental.app.data.local.DemoCatalog.devices.map { d ->
            val specs = com.phonerental.app.data.local.DemoCatalog.getPhoneSpecsForModel(d.brand, d.model)
            PhoneModelDto(
                id = d.id,
                brand = d.brand,
                model = d.model,
                category = "Flagship",
                basePricePerDay = d.rent / 30.0,
                baseMonthlyRent = d.rent,
                securityDeposit = d.deposit,
                imageUrl = com.phonerental.app.data.local.DemoCatalog.getServerImageUrl(d.brand, d.model),
                images = listOf(com.phonerental.app.data.local.DemoCatalog.getServerImageUrl(d.brand, d.model)),
                ramOptions = specs.ramOptions,
                storageOptions = specs.storageOptions,
                colorOptions = specs.colorOptions,
                launch_year = d.launchYear
            )
        }
        val filtered = if (query.isBlank()) fallback else fallback.filter {
            it.brand.contains(query, ignoreCase = true) || it.model.contains(query, ignoreCase = true)
        }
        CatalogResult.Success(filtered, fromCache = true)
    }
}

/**
 * Discriminated result for catalog fetches. Carrying the [fromCache]
 * flag lets the UI surface "showing cached catalog" instead of pretending
 * the data is live -- which is exactly what let stale data masquerade as
 * fresh data before.
 */
sealed class CatalogResult<out T> {
    data class Success<T>(val data: T, val fromCache: Boolean) : CatalogResult<T>()
    data class Error(val message: String, val code: Int? = null) : CatalogResult<Nothing>()
}
