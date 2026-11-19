package com.phonerental.app.data.repository

import com.phonerental.app.data.remote.ApiService
import com.phonerental.app.data.remote.dto.*
import com.phonerental.app.util.FileMime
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
            val res = api.listListings(status)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load listings", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun get(id: String): ApiResult<ListingDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.getListing(id)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Listing not found", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getBanners(): ApiResult<List<BannerDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getBanners()
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Failed to load banners", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun create(body: CreateListingRequest): ApiResult<ListingDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.createListing(body)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Failed to create listing", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun uploadBoxPhoto(listingId: String, file: File): ApiResult<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            val part = MultipartBody.Part.createFormData(
                "box_photo", file.name, file.asRequestBody(FileMime.of(file).toMediaTypeOrNull())
            )
            val res = api.uploadBoxPhoto(listingId, part)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Box photo upload failed", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun publish(listingId: String): ApiResult<ListingDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.publishListing(listingId)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error(res.errorBody()?.string() ?: "Publish failed", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun previewRent(purchaseDate: String, baseRent: Double): ApiResult<RentPreviewResponse> = withContext(Dispatchers.IO) {
        try {
            val res = api.calculateRent(RentPreviewRequest(purchaseDate, baseRent))
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else ApiResult.Error("Rent preview failed", res.code())
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "Network error")
        }
    }
}

@Singleton
class CatalogRepository @Inject constructor(private val api: ApiService) {
    suspend fun search(query: String = ""): ApiResult<List<PhoneModelDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.searchCatalog(query.ifBlank { null })
            if (res.isSuccessful && !res.body().isNullOrEmpty()) {
                return@withContext ApiResult.Success(res.body()!!)
            }
        } catch (_: Exception) {
            // Fallback to offline catalog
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
        ApiResult.Success(filtered)
    }
}
