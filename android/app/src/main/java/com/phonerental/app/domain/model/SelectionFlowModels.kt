package com.phonerental.app.domain.model

import androidx.annotation.DrawableRes
import com.phonerental.app.R

data class PhoneCompany(
    val id: String,
    val name: String,
    val origin: String,
    val tagline: String,
    val totalModelsAvailable: Int,
    val primaryColorHex: Long,
    @param:DrawableRes val iconDrawableRes: Int = R.drawable.phone_apple
)

data class PhoneSeries(
    val id: String,
    val companyId: String,
    val name: String,
    val generation: String,
    val releaseYear: Int,
    val startingMonthlyRent: Double,
    val badge: String? = null,
    @param:DrawableRes val imageDrawableRes: Int
)

data class PhoneModelOption(
    val id: String,
    val seriesId: String,
    val companyId: String,
    val name: String,
    val displayName: String,
    val screenSpec: String,
    val processorSpec: String,
    val cameraSpec: String,
    val baseDailyRent: Double,
    val baseMonthlyRent: Double,
    val baseDeposit: Double,
    val conditionGrade: String = "Like New (A+)",
    @param:DrawableRes val imageDrawableRes: Int
)

data class PhoneSpecVariant(
    val id: String,
    val modelId: String,
    val storageGb: Int,
    val ramGb: Int,
    val colorName: String,
    val colorHex: Long,
    val monthlyRent: Double,
    val dailyRent: Double,
    val securityDeposit: Double,
    val inStockCount: Int = 5
)

object PhoneCatalogRepository {

    val companies = listOf(
        PhoneCompany(
            id = "apple",
            name = "Apple",
            origin = "California, USA",
            tagline = "A18 Pro • Titanium • iOS 18",
            totalModelsAvailable = 12,
            primaryColorHex = 0xFF1C1C1E,
            iconDrawableRes = R.drawable.phone_apple
        ),
        PhoneCompany(
            id = "samsung",
            name = "Samsung",
            origin = "Seoul, South Korea",
            tagline = "Galaxy AI • 200MP • AMOLED 2X",
            totalModelsAvailable = 14,
            primaryColorHex = 0xFF1428A0,
            iconDrawableRes = R.drawable.phone_samsung
        ),
        PhoneCompany(
            id = "google",
            name = "Google Pixel",
            origin = "Mountain View, USA",
            tagline = "Tensor G4 • Gemini Live AI",
            totalModelsAvailable = 8,
            primaryColorHex = 0xFF4285F4,
            iconDrawableRes = R.drawable.phone_pixel
        ),
        PhoneCompany(
            id = "oneplus",
            name = "OnePlus",
            origin = "Shenzhen",
            tagline = "Hasselblad • 120W Flash Charge",
            totalModelsAvailable = 9,
            primaryColorHex = 0xFFEB0028,
            iconDrawableRes = R.drawable.phone_oneplus
        )
    )

    fun getSeriesForCompany(companyId: String): List<PhoneSeries> = when (companyId) {
        "apple" -> listOf(
            PhoneSeries("apple_ip16", "apple", "iPhone 16 Series", "2024-2025 Flagship", 2025, 3499.0, "LATEST", R.drawable.phone_apple),
            PhoneSeries("apple_ip15", "apple", "iPhone 15 Series", "Dynamic Island & Titanium", 2024, 2799.0, "POPULAR", R.drawable.phone_apple),
            PhoneSeries("apple_ip14", "apple", "iPhone 14 Series", "Value Flagship", 2023, 2199.0, "VALUE", R.drawable.phone_apple),
            PhoneSeries("apple_ipse", "apple", "iPhone SE Series", "Compact Power", 2024, 1499.0, null, R.drawable.phone_apple)
        )
        "samsung" -> listOf(
            PhoneSeries("samsung_s25", "samsung", "Galaxy S25 Series", "Snapdragon 8 Elite", 2025, 3899.0, "NEW", R.drawable.phone_samsung),
            PhoneSeries("samsung_s24", "samsung", "Galaxy S24 Series", "Galaxy AI Flagship", 2024, 2999.0, "TOP RATED", R.drawable.phone_samsung),
            PhoneSeries("samsung_zfold", "samsung", "Galaxy Z Fold Series", "Book-Style Foldable", 2025, 4999.0, "FOLDABLE", R.drawable.phone_foldable),
            PhoneSeries("samsung_zflip", "samsung", "Galaxy Z Flip Series", "Compact Clamshell", 2025, 3299.0, "FLIP", R.drawable.phone_flip)
        )
        "google" -> listOf(
            PhoneSeries("google_px9", "google", "Pixel 9 Series", "Gemini AI Built-in", 2025, 3299.0, "AI HERO", R.drawable.phone_pixel),
            PhoneSeries("google_px8", "google", "Pixel 8 Series", "7 Years OS Updates", 2024, 2399.0, "VALUE", R.drawable.phone_pixel),
            PhoneSeries("google_pxfold", "google", "Pixel 9 Pro Fold", "Thinnest Foldable", 2025, 5299.0, "FOLD", R.drawable.phone_foldable)
        )
        "oneplus" -> listOf(
            PhoneSeries("oneplus_13", "oneplus", "OnePlus 13 Series", "Snapdragon 8 Elite", 2025, 2799.0, "FLAGSHIP KILLER", R.drawable.phone_oneplus),
            PhoneSeries("oneplus_12", "oneplus", "OnePlus 12 Series", "Ultra Fast Smooth", 2024, 2199.0, "BEST SELLER", R.drawable.phone_oneplus),
            PhoneSeries("oneplus_open", "oneplus", "OnePlus Open Series", "Apex Edition Foldable", 2025, 4699.0, "PREMIUM", R.drawable.phone_foldable)
        )
        else -> emptyList()
    }

    fun getModelsForSeries(seriesId: String): List<PhoneModelOption> = when (seriesId) {
        "apple_ip16" -> listOf(
            PhoneModelOption("m_ip16pm", seriesId, "apple", "iPhone 16 Pro Max", "Apple iPhone 16 Pro Max", "6.9\" Super Retina XDR 120Hz", "A18 Pro (3nm)", "48MP Fusion + 5x Telephoto", 149.0, 4470.0, 15000.0, "Brand New Sealed", R.drawable.phone_iphone16_promax),
            PhoneModelOption("m_ip16p", seriesId, "apple", "iPhone 16 Pro", "Apple iPhone 16 Pro", "6.3\" Super Retina XDR 120Hz", "A18 Pro (3nm)", "48MP Fusion + 5x Telephoto", 129.0, 3870.0, 13000.0, "Like New (A+)", R.drawable.phone_iphone16_pro),
            PhoneModelOption("m_ip16", seriesId, "apple", "iPhone 16", "Apple iPhone 16", "6.1\" Super Retina XDR", "A18 Bionic", "48MP Dual Fusion", 99.0, 2970.0, 10000.0, "Like New (A+)", R.drawable.phone_iphone16)
        )
        "apple_ip15" -> listOf(
            PhoneModelOption("m_ip15pm", seriesId, "apple", "iPhone 15 Pro Max", "Apple iPhone 15 Pro Max", "6.7\" ProMotion Titanium", "A17 Pro", "48MP + 5x Optical", 125.0, 3750.0, 12000.0, "Like New (A+)", R.drawable.phone_iphone15_pro),
            PhoneModelOption("m_ip15", seriesId, "apple", "iPhone 15", "Apple iPhone 15", "6.1\" Dynamic Island", "A16 Bionic", "48MP Main", 89.0, 2670.0, 9000.0, "Good Condition", R.drawable.phone_iphone15)
        )
        "apple_ip14" -> listOf(
            PhoneModelOption("m_ip14pm", seriesId, "apple", "iPhone 14 Pro Max", "Apple iPhone 14 Pro Max", "6.7\" Dynamic Island 120Hz", "A16 Bionic", "48MP Main Camera", 109.0, 3270.0, 10000.0, "Like New (A+)", R.drawable.phone_iphone15_pro),
            PhoneModelOption("m_ip14", seriesId, "apple", "iPhone 14", "Apple iPhone 14", "6.1\" Super Retina XDR", "A15 Bionic", "12MP Dual Camera", 79.0, 2370.0, 7500.0, "Good Condition", R.drawable.phone_iphone15)
        )
        "apple_ipse" -> listOf(
            PhoneModelOption("m_ipse", seriesId, "apple", "iPhone SE (3rd Gen)", "Apple iPhone SE 5G Compact", "4.7\" Retina HD", "A15 Bionic", "12MP Wide Camera", 49.0, 1470.0, 5000.0, "Excellent Condition", R.drawable.phone_iphone_se4)
        )
        "samsung_s25" -> listOf(
            PhoneModelOption("m_s25u", seriesId, "samsung", "Galaxy S25 Ultra", "Samsung Galaxy S25 Ultra", "6.8\" Dynamic AMOLED 2X Flat", "Snapdragon 8 Elite Galaxy", "200MP Quad Telephoto", 139.0, 4170.0, 14000.0, "Brand New Sealed", R.drawable.phone_samsung),
            PhoneModelOption("m_s25p", seriesId, "samsung", "Galaxy S25+", "Samsung Galaxy S25+", "6.7\" Dynamic AMOLED 2X", "Snapdragon 8 Elite", "50MP Triple Camera", 109.0, 3270.0, 11000.0, "Like New (A+)", R.drawable.phone_samsung),
            PhoneModelOption("m_s25", seriesId, "samsung", "Galaxy S25", "Samsung Galaxy S25", "6.2\" Compact 120Hz", "Snapdragon 8 Elite", "50MP AI Camera", 89.0, 2670.0, 9000.0, "Like New (A+)", R.drawable.phone_samsung)
        )
        "samsung_zfold" -> listOf(
            PhoneModelOption("m_zfold6", seriesId, "samsung", "Galaxy Z Fold6", "Samsung Galaxy Z Fold6 5G", "7.6\" Foldable AMOLED + 6.3\" Cover", "Snapdragon 8 Gen 3", "50MP ProVisual Engine", 169.0, 5070.0, 18000.0, "Like New (A+)", R.drawable.phone_foldable)
        )
        "samsung_zflip" -> listOf(
            PhoneModelOption("m_zflip6", seriesId, "samsung", "Galaxy Z Flip6", "Samsung Galaxy Z Flip6 5G", "6.7\" AMOLED Flex + 3.4\" FlexWindow", "Snapdragon 8 Gen 3", "50MP Dual FlexCam", 109.0, 3270.0, 11000.0, "Like New (A+)", R.drawable.phone_flip)
        )
        "google_px9" -> listOf(
            PhoneModelOption("m_px9pxl", seriesId, "google", "Pixel 9 Pro XL", "Google Pixel 9 Pro XL", "6.8\" Super Actua 120Hz", "Google Tensor G4", "50MP Triple Pro Camera", 129.0, 3870.0, 12000.0, "Brand New Sealed", R.drawable.phone_pixel),
            PhoneModelOption("m_px9p", seriesId, "google", "Pixel 9 Pro", "Google Pixel 9 Pro", "6.3\" Super Actua 120Hz", "Google Tensor G4", "50MP Triple Pro Camera", 119.0, 3570.0, 11000.0, "Like New (A+)", R.drawable.phone_pixel),
            PhoneModelOption("m_px9", seriesId, "google", "Pixel 9", "Google Pixel 9", "6.3\" Actua Display", "Google Tensor G4", "50MP Dual Camera", 89.0, 2670.0, 8000.0, "Like New (A+)", R.drawable.phone_pixel)
        )
        "oneplus_13" -> listOf(
            PhoneModelOption("m_op13", seriesId, "oneplus", "OnePlus 13", "OnePlus 13 5G", "6.82\" 2K Oriental Screen 120Hz", "Snapdragon 8 Elite", "50MP Triple Hasselblad", 95.0, 2850.0, 9000.0, "Brand New Sealed", R.drawable.phone_oneplus),
            PhoneModelOption("m_op13r", seriesId, "oneplus", "OnePlus 13R", "OnePlus 13R 5G", "6.78\" 1.5K 120Hz AMOLED", "Snapdragon 8 Gen 3", "50MP Sony LYT-700", 69.0, 2070.0, 6000.0, "Like New (A+)", R.drawable.phone_oneplus13r)
        )
        else -> listOf(
            PhoneModelOption("m_gen_${seriesId}", seriesId, "generic", "Flagship Edition", "Flagship Smartphone", "6.7\" 120Hz AMOLED", "Octa-Core Flagship", "50MP Triple OIS", 89.0, 2670.0, 8000.0, "Like New (A+)", R.drawable.phone_apple)
        )
    }

    fun getVariantsForModel(model: PhoneModelOption): List<PhoneSpecVariant> {
        val baseRent = model.baseMonthlyRent
        val baseDep = model.baseDeposit
        val isCompactOrEntry = model.name.contains("SE", ignoreCase = true) || model.name.contains("14", ignoreCase = true)

        val list = mutableListOf<PhoneSpecVariant>()
        if (isCompactOrEntry) {
            list.add(
                PhoneSpecVariant("${model.id}_64_starlight", model.id, 64, 4, "Starlight Silver", 0xFFE2E8F0, baseRent - 300.0, model.baseDailyRent - 10.0, baseDep - 1500.0)
            )
        }
        list.add(PhoneSpecVariant("${model.id}_128_black", model.id, 128, 8, "Midnight Black", 0xFF1A1A1A, baseRent, model.baseDailyRent, baseDep))
        list.add(PhoneSpecVariant("${model.id}_256_titanium", model.id, 256, 12, "Natural Titanium", 0xFF9E9E9E, baseRent + 400.0, model.baseDailyRent + 15.0, baseDep + 1500.0))
        list.add(PhoneSpecVariant("${model.id}_256_desert", model.id, 256, 12, "Desert Sand", 0xFFC2B280, baseRent + 400.0, model.baseDailyRent + 15.0, baseDep + 1500.0))
        list.add(PhoneSpecVariant("${model.id}_512_blue", model.id, 512, 16, "Deep Ocean Blue", 0xFF1E3A8A, baseRent + 850.0, model.baseDailyRent + 30.0, baseDep + 3000.0))
        return list
    }
}

