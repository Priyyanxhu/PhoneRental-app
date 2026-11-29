package com.phonerental.app.domain.model

import androidx.annotation.DrawableRes
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog

data class PhoneCompany(
    val id: String,
    val name: String,
    val origin: String,
    val tagline: String,
    val totalModelsAvailable: Int,
    val primaryColorHex: Long,
    val iconUrl: String = "",
    @param:DrawableRes val iconDrawableRes: Int = R.drawable.phone_placeholder
)

data class PhoneSeries(
    val id: String,
    val companyId: String,
    val name: String,
    val generation: String,
    val releaseYear: Int,
    val startingMonthlyRent: Double,
    val badge: String? = null,
    val imageUrl: String = "",
    @param:DrawableRes val imageDrawableRes: Int = R.drawable.phone_placeholder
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
    val imageUrl: String = "",
    @param:DrawableRes val imageDrawableRes: Int = R.drawable.phone_placeholder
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
            iconUrl = DemoCatalog.getServerImageUrl("apple", "iPhone"),
            iconDrawableRes = R.drawable.phone_placeholder
        ),
        PhoneCompany(
            id = "samsung",
            name = "Samsung",
            origin = "Seoul, South Korea",
            tagline = "Galaxy S26, Z Fold/Flip 8 & A Series",
            totalModelsAvailable = 9,
            primaryColorHex = 0xFF1428A0,
            iconUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10",
            iconDrawableRes = R.drawable.phone_placeholder
        ),
        PhoneCompany(
            id = "google",
            name = "Google Pixel",
            origin = "Mountain View, USA",
            tagline = "Tensor • Pixel 10a, 11 & Pro Fold",
            totalModelsAvailable = 5,
            primaryColorHex = 0xFF4285F4,
            iconUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10",
            iconDrawableRes = R.drawable.phone_placeholder
        ),
        PhoneCompany(
            id = "oneplus",
            name = "OnePlus",
            origin = "Shenzhen",
            tagline = "Nord 6 & Nord CE 6 5G",
            totalModelsAvailable = 2,
            primaryColorHex = 0xFFEB0028,
            iconUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10",
            iconDrawableRes = R.drawable.phone_placeholder
        )
    )

    fun getSeriesForCompany(companyId: String): List<PhoneSeries> = when (companyId) {
        "apple" -> listOf(
            PhoneSeries("apple_ip16", "apple", "iPhone 16 Series", "2024-2025 Flagship", 2025, 3499.0, "LATEST", DemoCatalog.getServerImageUrl("apple", "16 Pro Max")),
            PhoneSeries("apple_ip15", "apple", "iPhone 15 Series", "Dynamic Island & Titanium", 2024, 2799.0, "POPULAR", DemoCatalog.getServerImageUrl("apple", "15 Pro")),
            PhoneSeries("apple_ip14", "apple", "iPhone 14 Series", "Value Flagship", 2023, 2199.0, "VALUE", DemoCatalog.getServerImageUrl("apple", "15")),
            PhoneSeries("apple_ipse", "apple", "iPhone SE Series", "Compact Power", 2024, 1499.0, null, DemoCatalog.getServerImageUrl("apple", "SE 4"))
        )
        "samsung" -> listOf(
            PhoneSeries("samsung_s26", "samsung", "Galaxy S26 Series", "S26 Ultra, S26+, S26 & FE", 2026, 3360.0, "NEW", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10"),
            PhoneSeries("samsung_zfold", "samsung", "Galaxy Z Fold 8 Series", "Z Fold 8 & Z Fold 8 Ultra 5G", 2026, 7560.0, "FOLDABLE", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTJ6iD6aiGK07o8HJcU05nC_QYEX7x1quRYzghK_cmYrA&s=10"),
            PhoneSeries("samsung_zflip", "samsung", "Galaxy Z Flip 8 5G", "Compact Clamshell", 2026, 5250.0, "FLIP", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTnV1jlNFu20vOKrjT42J5gi2LflIX_UnYFwBycM5KuBA&s=10"),
            PhoneSeries("samsung_a", "samsung", "Galaxy A Series", "Galaxy A57 5G & A55 5G", 2026, 1899.0, "POPULAR", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRUStk81uOXkeI0SsXwrjibfQ5bJoMtGqsHKjSW_j-Few&s=10")
        )
        "google" -> listOf(
            PhoneSeries("google_px11", "google", "Pixel 11 Series", "Pixel 11, Pro & Pro XL 5G", 2026, 3750.0, "AI HERO", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10"),
            PhoneSeries("google_px10a", "google", "Pixel 10a 5G", "Everyday AI Value", 2026, 2100.0, "VALUE", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQCfVaHLG0Ggi2RQXvjZDKtctnLCzCkZ5p5kAzbr3qumw&s=10"),
            PhoneSeries("google_pxfold", "google", "Pixel 11 Pro Fold", "Thinnest Foldable", 2026, 7860.0, "FOLD", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0RrQvV_R_t1vKGLMqEgdD0-ppr72O-RXqXSGvO3bNwA&s")
        )
        "oneplus" -> listOf(
            PhoneSeries("oneplus_nord6", "oneplus", "OnePlus Nord 6 Series", "Nord 6 5G & Nord CE 6 5G", 2026, 1260.0, "BEST SELLER", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10")
        )
        else -> emptyList()
    }

    fun getModelsForSeries(seriesId: String): List<PhoneModelOption> = when (seriesId) {
        "apple_ip16" -> listOf(
            PhoneModelOption("m_ip16pm", seriesId, "apple", "iPhone 16 Pro Max", "Apple iPhone 16 Pro Max", "6.9\" Super Retina XDR 120Hz", "A18 Pro (3nm)", "48MP Fusion + 5x Telephoto", 149.0, 4470.0, 15000.0, "Brand New Sealed", DemoCatalog.getServerImageUrl("apple", "16 Pro Max")),
            PhoneModelOption("m_ip16p", seriesId, "apple", "iPhone 16 Pro", "Apple iPhone 16 Pro", "6.3\" Super Retina XDR 120Hz", "A18 Pro (3nm)", "48MP Fusion + 5x Telephoto", 129.0, 3870.0, 13000.0, "Like New (A+)", DemoCatalog.getServerImageUrl("apple", "16 Pro")),
            PhoneModelOption("m_ip16", seriesId, "apple", "iPhone 16", "Apple iPhone 16", "6.1\" Super Retina XDR", "A18 Bionic", "48MP Dual Fusion", 99.0, 2970.0, 10000.0, "Like New (A+)", DemoCatalog.getServerImageUrl("apple", "16"))
        )
        "apple_ip15" -> listOf(
            PhoneModelOption("m_ip15pm", seriesId, "apple", "iPhone 15 Pro Max", "Apple iPhone 15 Pro Max", "6.7\" ProMotion Titanium", "A17 Pro", "48MP + 5x Optical", 125.0, 3750.0, 12000.0, "Like New (A+)", DemoCatalog.getServerImageUrl("apple", "15 Pro")),
            PhoneModelOption("m_ip15", seriesId, "apple", "iPhone 15", "Apple iPhone 15", "6.1\" Dynamic Island", "A16 Bionic", "48MP Main", 89.0, 2670.0, 9000.0, "Good Condition", DemoCatalog.getServerImageUrl("apple", "15"))
        )
        "apple_ip14" -> listOf(
            PhoneModelOption("m_ip14pm", seriesId, "apple", "iPhone 14 Pro Max", "Apple iPhone 14 Pro Max", "6.7\" Dynamic Island 120Hz", "A16 Bionic", "48MP Main Camera", 109.0, 3270.0, 10000.0, "Like New (A+)", DemoCatalog.getServerImageUrl("apple", "15 Pro")),
            PhoneModelOption("m_ip14", seriesId, "apple", "iPhone 14", "Apple iPhone 14", "6.1\" Super Retina XDR", "A15 Bionic", "12MP Dual Camera", 79.0, 2370.0, 7500.0, "Good Condition", DemoCatalog.getServerImageUrl("apple", "15"))
        )
        "apple_ipse" -> listOf(
            PhoneModelOption("m_ipse", seriesId, "apple", "iPhone SE (3rd Gen)", "Apple iPhone SE 5G Compact", "4.7\" Retina HD", "A15 Bionic", "12MP Wide Camera", 49.0, 1470.0, 5000.0, "Excellent Condition", DemoCatalog.getServerImageUrl("apple", "SE 4"))
        )
        "samsung_s26" -> listOf(
            PhoneModelOption("m_s26u", seriesId, "samsung", "Galaxy S26 Ultra 5G", "Samsung Galaxy S26 Ultra 5G", "6.8\" Dynamic AMOLED 2X Flat", "Snapdragon 8 Elite", "200MP Quad Telephoto", 149.0, 3999.0, 7999.0, "Brand New Sealed", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10"),
            PhoneModelOption("m_s26p", seriesId, "samsung", "Galaxy S26+", "Samsung Galaxy S26+", "6.7\" Dynamic AMOLED 2X", "Snapdragon 8 Elite", "50MP Triple Camera", 119.0, 3570.0, 7140.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcS9Vt9gxzF1X6mPCP5LyqkNZbDQjdmGyj7Ma5RXcaB8zA&s=10"),
            PhoneModelOption("m_s26", seriesId, "samsung", "Galaxy S26", "Samsung Galaxy S26", "6.2\" Compact 120Hz", "Snapdragon 8 Elite", "50MP AI Camera", 99.0, 2970.0, 5940.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTrJls9T5vjdLUQ3QYH5JLZfHNRQuluQ9_I7cPBm6020g&s=10"),
            PhoneModelOption("m_s26fe", seriesId, "samsung", "Galaxy S26 FE", "Samsung Galaxy S26 FE", "6.7\" AMOLED 120Hz", "Exynos / Snapdragon Flagship", "50MP AI Camera", 89.0, 2670.0, 5340.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQIfadiMHZEPpV5abDkltCyCLkC9BnFGjD4GNAJ5Wr25A&s")
        )
        "samsung_zfold" -> listOf(
            PhoneModelOption("m_zfold8u", seriesId, "samsung", "Galaxy Z Fold 8 Ultra 5G", "Samsung Galaxy Z Fold 8 Ultra 5G", "8.0\" Foldable AMOLED", "Snapdragon 8 Elite", "200MP ProVisual Engine", 199.0, 5970.0, 12000.0, "Brand New Sealed", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTJ6iD6aiGK07o8HJcU05nC_QYEX7x1quRYzghK_cmYrA&s=10"),
            PhoneModelOption("m_zfold8", seriesId, "samsung", "Galaxy Z Fold 8 5G", "Samsung Galaxy Z Fold 8 5G", "7.6\" Foldable AMOLED", "Snapdragon 8 Elite", "50MP ProVisual Engine", 179.0, 5370.0, 11000.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSskAZXMiwLx6p5-ODXPjhJEbMipBg9I_W6VqlYVv2o5g&s")
        )
        "samsung_zflip" -> listOf(
            PhoneModelOption("m_zflip8", seriesId, "samsung", "Galaxy Z Flip 8 5G", "Samsung Galaxy Z Flip 8 5G", "6.7\" AMOLED Flex + Cover", "Snapdragon 8 Elite", "50MP Dual FlexCam", 139.0, 4170.0, 8500.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTnV1jlNFu20vOKrjT42J5gi2LflIX_UnYFwBycM5KuBA&s=10")
        )
        "samsung_a" -> listOf(
            PhoneModelOption("m_a57", seriesId, "samsung", "Galaxy A57 5G", "Samsung Galaxy A57 5G", "6.6\" Super AMOLED 120Hz", "Exynos 5G", "50MP OIS", 79.0, 2370.0, 4740.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRUStk81uOXkeI0SsXwrjibfQ5bJoMtGqsHKjSW_j-Few&s=10"),
            PhoneModelOption("m_a55", seriesId, "samsung", "Galaxy A55 5G", "Samsung Galaxy A55 5G", "6.6\" Super AMOLED 120Hz", "Exynos 1480", "50MP OIS", 69.0, 2070.0, 4140.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQPd_8A2pKk1TQmureKV9YnN8OLOYkXS0cmZVeVI58GtA&s=10")
        )
        "google_px11" -> listOf(
            PhoneModelOption("m_px11pxl", seriesId, "google", "Pixel 11 Pro XL 5G", "Google Pixel 11 Pro XL 5G", "6.8\" Super Actua 120Hz", "Google Tensor G5", "50MP Triple Pro Camera", 149.0, 4470.0, 9000.0, "Brand New Sealed", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10"),
            PhoneModelOption("m_px11p", seriesId, "google", "Pixel 11 Pro 5G", "Google Pixel 11 Pro 5G", "6.3\" Super Actua 120Hz", "Google Tensor G5", "50MP Triple Pro Camera", 129.0, 3870.0, 7740.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQS94ss5ZmNEBMUMEAEu4kjGI3z4l6V7ZjmdvCSpT257w&s"),
            PhoneModelOption("m_px11", seriesId, "google", "Pixel 11 5G", "Google Pixel 11 5G", "6.3\" Actua Display", "Google Tensor G5", "50MP Dual Camera", 99.0, 2970.0, 5940.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTlcaaYqBPgwD8fzvI33exZjVq3fdkXg097WZ393SO9ig&s")
        )
        "google_px10a" -> listOf(
            PhoneModelOption("m_px10a", seriesId, "google", "Pixel 10a 5G", "Google Pixel 10a 5G", "6.1\" Actua OLED", "Google Tensor", "64MP AI Camera", 69.0, 2070.0, 4140.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQCfVaHLG0Ggi2RQXvjZDKtctnLCzCkZ5p5kAzbr3qumw&s=10")
        )
        "google_pxfold" -> listOf(
            PhoneModelOption("m_px11fold", seriesId, "google", "Pixel 11 Pro Fold", "Google Pixel 11 Pro Fold", "8.0\" Foldable OLED", "Google Tensor G5", "Pro Triple Camera", 189.0, 5670.0, 12000.0, "Brand New Sealed", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0RrQvV_R_t1vKGLMqEgdD0-ppr72O-RXqXSGvO3bNwA&s")
        )
        "oneplus_nord6" -> listOf(
            PhoneModelOption("m_opnord6", seriesId, "oneplus", "OnePlus Nord 6 5G", "OnePlus Nord 6 5G", "6.74\" 120Hz AMOLED", "Snapdragon 7+ Gen", "50MP OIS Camera", 69.0, 2070.0, 4140.0, "Brand New Sealed", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10"),
            PhoneModelOption("m_opnordce6", seriesId, "oneplus", "OnePlus Nord CE 6 5G", "OnePlus Nord CE 6 5G", "6.7\" 120Hz AMOLED", "Snapdragon 5G", "50MP Sony LYT", 59.0, 1770.0, 3540.0, "Like New (A+)", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoFHU_RXnnp1LSV4PcZDYesckpx0xCaehb1Tb2iXYM4Q&s")
        )
        else -> listOf(
            PhoneModelOption("m_gen_${seriesId}", seriesId, "generic", "Flagship Edition", "Flagship Smartphone", "6.7\" 120Hz AMOLED", "Octa-Core Flagship", "50MP Triple OIS", 89.0, 2670.0, 8000.0, "Like New (A+)", DemoCatalog.getServerImageUrl("apple", "iPhone"))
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

