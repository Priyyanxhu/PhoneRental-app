package com.phonerental.app.data.local

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.data.remote.dto.PhoneModelDto
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean


data class DemoDevice(
    val id: String,
    val title: String,
    val brand: String,
    val model: String,
    val color: String,
    val condition: String,
    val lender: String,
    val rating: String,
    val rentalsCount: String,
    val distance: String,
    val rent: Double,
    val originalRent: Double,
    val discount: String,
    val deposit: Double,
    val audit: String,
    val imageUrl: String,
    val galleryPhotos: List<String> = emptyList(),
    val retailPrice: Double = 0.0,
    val launchYear: Int = 2026,
    val processor: String = "",
    val camera: String = ""
)

object DemoCatalog {
    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var catalogHttpClient: OkHttpClient? = null
    @Volatile
    private var lastSuccessfulFetchMs: Long = 0L
    private const val PREFS_NAME = "phonerent_catalog_cache"
    private const val KEY_CATALOG_JSON = "catalog_phones_json_v2"
    private val drawableIdCache = ConcurrentHashMap<String, Int>()
    private val prefetchedUrls = ConcurrentHashMap.newKeySet<String>()
    private val fetchingLock = AtomicBoolean(false)

    fun init(context: Context, okHttpClient: OkHttpClient? = null) {
        val app = context.applicationContext
        appContext = app
        if (okHttpClient != null) {
            catalogHttpClient = okHttpClient
        }
        try {
            val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cachedJson = prefs.getString(KEY_CATALOG_JSON, null)
            if (!cachedJson.isNullOrBlank()) {
                parseAndApplyCatalogJson(cachedJson, persistCache = false)
            }
        } catch (_: Throwable) {}
        prefetchCatalogImages(app)
        loadCatalogInBackground(force = false)
    }
    private fun makeDemoDevice(
        id: String,
        title: String,
        brand: String,
        model: String,
        color: String,
        condition: String,
        rent: Double,
        deposit: Double,
        retailPrice: Double,
        imageFileName: String
    ): DemoDevice = DemoDevice(
        id = id,
        title = title,
        brand = brand,
        model = model,
        color = color,
        condition = condition,
        lender = "Official Partner",
        rating = "4.9",
        rentalsCount = "25 rentals",
        distance = "Mumbai Central (2.0 km)",
        rent = rent,
        originalRent = rent * 1.4,
        discount = "30% Auto-Discount",
        deposit = deposit,
        audit = "AUDIT #${id.uppercase()}",
        imageUrl = com.phonerental.app.util.ImageUrlResolver.resolve("/images/phones/$imageFileName"),
        galleryPhotos = listOf(com.phonerental.app.util.ImageUrlResolver.resolve("/images/phones/$imageFileName")),
        retailPrice = retailPrice,
        launchYear = 2026,
        processor = "Flagship Octa-Core",
        camera = "Ultra-Clear Multi-Lens"
    )

    private fun makeRemoteDemoDevice(
        id: String,
        title: String,
        brand: String,
        model: String,
        color: String,
        condition: String,
        rent: Double,
        deposit: Double,
        retailPrice: Double,
        imageUrl: String
    ): DemoDevice = DemoDevice(
        id = id,
        title = title,
        brand = brand,
        model = model,
        color = color,
        condition = condition,
        lender = "Official Partner",
        rating = "4.9",
        rentalsCount = "25 rentals",
        distance = "Mumbai Central (2.0 km)",
        rent = rent,
        originalRent = rent * 1.4,
        discount = "30% Auto-Discount",
        deposit = deposit,
        audit = "AUDIT #${id.uppercase()}",
        imageUrl = imageUrl,
        galleryPhotos = listOf(imageUrl),
        retailPrice = retailPrice,
        launchYear = 2026,
        processor = "Flagship Octa-Core",
        camera = "Ultra-Clear Multi-Lens"
    )

    private val baseDevices = listOf(
        // 2. Apple iPhone 16 Pro Max (2026 Flagship)
        DemoDevice(
            id = "demo-2026-ip16pm",
            title = "iPhone 16 Pro Max • 256 GB",
            brand = "Apple",
            model = "iPhone 16 Pro Max",
            color = "Desert Titanium • ₹1,44,900 Retail",
            condition = "2026 Flagship • Apple A18 Pro",
            lender = "Pooja M.",
            rating = "4.9",
            rentalsCount = "38 rentals",
            distance = "Juhu (2.2 km)",
            rent = 3850.0,
            originalRent = 5500.0,
            discount = "30% Auto-Discount",
            deposit = 7700.0,
            audit = "AUDIT #16PM",
            imageUrl = "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1510557880182-3d4d3cba35a5?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1573148195900-7845dcb9b127?w=800&auto=format&fit=crop"
            ),
            retailPrice = 144900.0,
            launchYear = 2026,
            processor = "Apple A18 Pro (3nm)",
            camera = "48MP Fusion + 5x Telephoto + Camera Control"
        ),

        // 5. Apple iPhone 16 Pro (2026 Flagship)
        DemoDevice(
            id = "demo-2026-ip16p",
            title = "iPhone 16 Pro • 128 GB",
            brand = "Apple",
            model = "iPhone 16 Pro",
            color = "Natural Titanium • ₹1,19,900 Retail",
            condition = "2026 Flagship • 120Hz ProMotion",
            lender = "Karan V.",
            rating = "4.9",
            rentalsCount = "33 rentals",
            distance = "Powai (4.1 km)",
            rent = 3150.0,
            originalRent = 4500.0,
            discount = "30% Auto-Discount",
            deposit = 6300.0,
            audit = "AUDIT #16PRO",
            imageUrl = "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1510557880182-3d4d3cba35a5?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop"
            ),
            retailPrice = 119900.0,
            launchYear = 2026,
            processor = "Apple A18 Pro",
            camera = "48MP Fusion + 48MP Ultra Wide"
        ),

        // 6. Apple iPhone 16 (2026 Flagship)
        DemoDevice(
            id = "demo-2026-ip16",
            title = "iPhone 16 • 128 GB",
            brand = "Apple",
            model = "iPhone 16",
            color = "Ultramarine • ₹79,900 Retail",
            condition = "2026 Launch • Apple A18",
            lender = "Ishaan D.",
            rating = "4.8",
            rentalsCount = "29 rentals",
            distance = "Dadar (2.4 km)",
            rent = 2350.0,
            originalRent = 3400.0,
            discount = "30% Auto-Discount",
            deposit = 4700.0,
            audit = "AUDIT #IP16",
            imageUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1573148195900-7845dcb9b127?w=800&auto=format&fit=crop"
            ),
            retailPrice = 79900.0,
            launchYear = 2026,
            processor = "Apple A18",
            camera = "48MP Fusion + Camera Control"
        ),

        // 21. Apple iPhone 16 Plus (2026 Flagship)
        DemoDevice(
            id = "demo-2026-ip16plus",
            title = "iPhone 16 Plus • 256 GB",
            brand = "Apple",
            model = "iPhone 16 Plus",
            color = "Ultramarine • ₹89,900 Retail",
            condition = "2026 Launch • Apple A18",
            lender = "Meera J.",
            rating = "4.8",
            rentalsCount = "31 rentals",
            distance = "Bandra (1.8 km)",
            rent = 2450.0,
            originalRent = 3500.0,
            discount = "30% Auto-Discount",
            deposit = 4900.0,
            audit = "AUDIT #16PLS",
            imageUrl = "https://images.unsplash.com/photo-1589492477829-5e65395b66cc?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop",
                "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=800&auto=format&fit=crop"
            ),
            retailPrice = 89900.0,
            launchYear = 2026,
            processor = "Apple A18 (3nm) • 6-Core CPU",
            camera = "48MP Fusion 2x Telephoto + 6.7\" Super Retina"
        ),

        // Apple iPhone 15 Pro
        DemoDevice(
            id = "demo-apple-15p",
            title = "iPhone 15 Pro • 128 GB",
            brand = "Apple",
            model = "iPhone 15 Pro",
            color = "Blue Titanium • ₹1,09,900 Retail",
            condition = "A17 Pro • ProMotion 120Hz",
            lender = "Vikram S.",
            rating = "4.9",
            rentalsCount = "52 rentals",
            distance = "Andheri (2.8 km)",
            rent = 2850.0,
            originalRent = 3900.0,
            discount = "27% Auto-Discount",
            deposit = 5700.0,
            audit = "AUDIT #15PRO",
            imageUrl = "https://images.unsplash.com/photo-1563203369-26f2e4a5ccf7?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=800&auto=format&fit=crop"
            ),
            retailPrice = 109900.0,
            launchYear = 2025,
            processor = "Apple A17 Pro (3nm)",
            camera = "48MP Main + 3x Telephoto"
        ),

        // Apple iPhone 15
        DemoDevice(
            id = "demo-apple-15",
            title = "iPhone 15 • 128 GB",
            brand = "Apple",
            model = "iPhone 15",
            color = "Black • ₹69,900 Retail",
            condition = "Dynamic Island • 48MP Main",
            lender = "Sneha K.",
            rating = "4.8",
            rentalsCount = "40 rentals",
            distance = "Powai (3.5 km)",
            rent = 2150.0,
            originalRent = 3000.0,
            discount = "28% Auto-Discount",
            deposit = 4300.0,
            audit = "AUDIT #IP15B",
            imageUrl = "https://images.unsplash.com/photo-1556656793-08538906a9f8?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop"
            ),
            retailPrice = 69900.0,
            launchYear = 2025,
            processor = "Apple A16 Bionic",
            camera = "48MP Main + 2x Telephoto"
        ),

        // Apple iPhone SE 4 (2026 Launch)
        DemoDevice(
            id = "demo-apple-se4",
            title = "iPhone SE 4 • 128 GB",
            brand = "Apple",
            model = "iPhone SE 4",
            color = "Midnight • ₹49,900 Retail",
            condition = "2026 Launch • Apple A18 & OLED",
            lender = "Rohan P.",
            rating = "5.0",
            rentalsCount = "19 rentals",
            distance = "Dadar (1.2 km)",
            rent = 1650.0,
            originalRent = 2400.0,
            discount = "31% Auto-Discount",
            deposit = 3300.0,
            audit = "AUDIT #SE4N",
            imageUrl = "https://images.unsplash.com/photo-1523206489230-c012c64b2b48?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1510557880182-3d4d3cba35a5?w=800&auto=format&fit=crop"
            ),
            retailPrice = 49900.0,
            launchYear = 2026,
            processor = "Apple A18 • Apple Intelligence",
            camera = "48MP Single Fusion Camera"
        ),

        // 33. Asus ROG Phone 9 Pro (2026 Ultimate Gaming Flagship)
        DemoDevice(
            id = "demo-2026-rog9p",
            title = "Asus ROG Phone 9 Pro • 512 GB",
            brand = "Asus",
            model = "Asus ROG 9 Pro",
            color = "Phantom Black • ₹94,999 Retail",
            condition = "2026 Flagship • 185Hz AniMe Vision",
            lender = "Kunal N.",
            rating = "5.0",
            rentalsCount = "18 rentals",
            distance = "Bandra (1.2 km)",
            rent = 2950.0,
            originalRent = 4200.0,
            discount = "30% Auto-Discount",
            deposit = 5900.0,
            audit = "AUDIT #ROG9P",
            imageUrl = "https://images.unsplash.com/photo-1542751110-97427bbecf20?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop"
            ),
            retailPrice = 94999.0,
            launchYear = 2026,
            processor = "Snapdragon 8 Elite • GameCool 9 Thermal System",
            camera = "50MP Gimbal OIS Camera • AirTrigger Ultrasonic Buttons"
        ),

    )

    private val batch1Devices = listOf(
        // Oppo (11)
        makeRemoteDemoDevice("device-oppo-oppo-find-x10-pro-max-5g", "Oppo Find X10 pro max 5G • 512 GB", "Oppo", "Oppo Find X10 pro max 5G", "Obsidian Black", "Ultra Flagship • 120Hz LTPO AMOLED", 4299.0, 8599.0, 119999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRa57Vs8V4m2Lc6wu7zW--YEyTkxs6tQpFHu_PVhdrtWA&s=10"),
        makeRemoteDemoDevice("device-oppo-oppo-find-x9-ultra", "Oppo Find X9 Ultra • 256 GB", "Oppo", "Oppo Find X9 Ultra", "Canyon Orange", "Ultra Flagship • Dual Periscope", 3999.0, 7999.0, 109999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTAaEL3mCKYHeMMCZq4Z6LjXbhZ2kNU8vpWUmDDK5YH1g&s=10"),
        makeRemoteDemoDevice("device-oppo-oppo-find-x10-5g", "Oppo Find X10 5G • 256 GB", "Oppo", "Oppo Find X10 5G", "Glacier Silver", "Flagship Standard • LTPO AMOLED", 3199.0, 6399.0, 79999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSIe9psX67QNbY6m1WB1GIKRcjh9KTBKNWIHlLRQmN2JQ&s=10"),
        makeRemoteDemoDevice("device-oppo-oppo-find-x9s", "Oppo Find X9s • 256 GB", "Oppo", "Oppo Find X9s", "Lavender Sky", "Flagship Standard • Hasselblad Camera", 2899.0, 5799.0, 69999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRkAqqJVq0xlDqMz49WeZxo_DAJu09nIwgsI5mXkCf-4g&s=10"),
        makeRemoteDemoDevice("device-oppo-oppo-reno-15-pro-5g", "Oppo Reno 15 pro 5G • 256 GB", "Oppo", "Oppo Reno 15 pro 5G", "Cocoa Brown", "Upper Mid-Range • AI Portrait Studio", 2199.0, 4399.0, 49999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTqa073_q4KvKdFxw087qgRyuul8jLCD-nTmsOd9DS1Gw&s=10"),
        makeRemoteDemoDevice("device-oppo-oppo-reno-16-5g", "Oppo Reno 16 5G • 128 GB", "Oppo", "Oppo Reno 16 5G", "Stellar Purple", "Upper Mid-Range • Quad Curved AMOLED", 1899.0, 3799.0, 42999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR_X77NIuotAY63Obwqc1JGUCIk3DGpfxD9SR0elqoXcA&s=10"),
        makeRemoteDemoDevice("device-oppo-oppo-reno-16-c-5g", "Oppo Reno 16 C 5G • 128 GB", "Oppo", "Oppo Reno 16 C 5G", "Starry White", "Mid-Range • Ultra Slim 120Hz AMOLED", 1599.0, 3199.0, 34999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUt6LDIhhqxON7klqynfP-g55sQ4RXliqzWOmC5Gvq_w&s=10"),
        makeRemoteDemoDevice("device-oppo-oppo-reno-15-5g", "Oppo Reno 15 5G • 128 GB", "Oppo", "Oppo Reno 15 5G", "Aurora Blue", "Mid-Range • 80W SUPERVOOC", 1699.0, 3399.0, 38999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR3H2PbSoagR7q0WdzODT67AhaWle4F9ZztVBErgdUwbQ&s=10"),
        makeRemoteDemoDevice("device-oppo-oppo-f35-pro-5g", "Oppo F35 pro 5G • 128 GB", "Oppo", "Oppo F35 pro 5G", "Misty Forest", "Mid-Range • Armour-Body 5G", 1449.0, 2899.0, 31999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQgkX56ALlnB-TYbTwrvXCa8X5J7hfFt4TnJFO3uWAtWQ&s"),
        makeRemoteDemoDevice("device-oppo-oppo-f35-5g", "Oppo F35 5G • 128 GB", "Oppo", "Oppo F35 5G", "Forest Green", "Everyday Value • 120Hz AMOLED", 1299.0, 2599.0, 26999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSE-zry0ozAdkLNMDYQEk9258w63KFakH75UBDHxTepQA&s"),
        makeRemoteDemoDevice("device-oppo-oppo-k14-plus-5g", "Oppo K14 plus 5G • 128 GB", "Oppo", "Oppo K14 plus 5G", "Glacier Blue", "Everyday Value • Long-Battery 5G", 1199.0, 2399.0, 24999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0CZBKrbqdySZ6a4jtViaAZ1OcSDk86H9OLD3TOiXDrQ&s=10"),

        // Vivo (7)
        makeRemoteDemoDevice("device-vivo-vivo-x300-ultra-5g", "Vivo X300 ultra 5G • 512 GB", "Vivo", "Vivo X300 ultra 5G", "Victory Green", "Ultra Flagship • ZEISS 200MP Periscope", 3999.0, 7999.0, 114999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQWau1p1Gx15fk89z91l8a_lqhsZTpvNNrWTIGtiX8p7Q&s=10"),
        makeRemoteDemoDevice("device-vivo-vivo-x300-fe-5g", "Vivo X300 FE 5G • 256 GB", "Vivo", "Vivo X300 FE 5G", "Urban Olive", "Flagship Standard • ZEISS Telephoto", 2599.0, 5199.0, 59999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUgU3N0g6LUjXpH4nAWZiyL6KG3BI1jiglv2f88Y7WbA&s=10"),
        makeRemoteDemoDevice("device-vivo-vivo-v80-5g", "Vivo V80 5G • 256 GB", "Vivo", "Vivo V80 5G", "Sunrise Anthem", "Upper Mid-Range • Aura Portrait AMOLED", 1999.0, 3999.0, 44999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ8Ai0j_Q4Q_m1R24wblKl56jX8ktk_gsLUpTSQxpgVew&s=10"),
        makeRemoteDemoDevice("device-vivo-vivo-v70-elite-5g", "Vivo v70 elite 5G • 256 GB", "Vivo", "Vivo v70 elite 5G", "Sand Beige", "Upper Mid-Range • Studio Portrait", 1899.0, 3799.0, 41999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR-KBw8PCzkCrQAefocbVFNm7o3hkfSEKsWuTfitGRVyQ&s"),
        makeRemoteDemoDevice("device-vivo-vivo-v70-fe-5g", "Vivo V70 FE 5G • 128 GB", "Vivo", "Vivo V70 FE 5G", "Northern Lights Purple", "Mid-Range • 50MP OIS Portrait", 1499.0, 2999.0, 32999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTd_9k1eazK0GD63EYO_DZJcmVYZ-UQG5VemiiP_n-FaQ&s=10"),
        makeRemoteDemoDevice("device-vivo-vivo-t5-pro-5g", "Vivo T5 pro 5G • 128 GB", "Vivo", "Vivo T5 pro 5G", "Glacier Blue", "Mid-Range • 3D Curved 120Hz", 1299.0, 2599.0, 27999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSEst15yBAgQqeQwq_MHdnSgmpreFUsS0rwgaaEdD8dzw&s=10"),
        makeRemoteDemoDevice("device-vivo-vivo-t5-5g", "Vivo T5 5G • 128 GB", "Vivo", "Vivo T5 5G", "Silver Green", "Everyday Value • 6000mAh Turbo", 1099.0, 2199.0, 21999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTGigbASbQQDtrizOUGP9-8joyOZbbmreEL4vPenNxUlQ&s=10"),

        // Realme (5)
        makeRemoteDemoDevice("device-realme-realme-16-pro-5g", "Realme 16 pro 5G • 128 GB", "Realme", "Realme 16 pro 5G", "Monet Gold", "Upper Mid-Range • Periscope AMOLED", 1799.0, 3599.0, 39999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR_50o-cB8_ZTTPu1UbMAqQCKSaEpvsyUgataZnzr1JUA&s=10"),
        makeRemoteDemoDevice("device-realme-realme-16-pro-plus", "Realme 16 pro plus • 256 GB", "Realme", "Realme 16 pro plus", "Suede Grey", "Flagship Standard • Curved OLED", 2099.0, 4199.0, 46999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRp2RGdcKpUGXs6afD7he5FvLwqUGLW6xdblGQdnvBFww&s=10"),
        makeRemoteDemoDevice("device-realme-realme-16-5g", "Realme 16 5G • 128 GB", "Realme", "Realme 16 5G", "Navigator Beige", "Mid-Range • 120Hz Display", 1399.0, 2799.0, 28999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTTssNAfk5-bdWaK7urqQMxXTA9Hnj1YBeRyWk3PpwlOA&s=10"),
        makeRemoteDemoDevice("device-realme-realme-p4s-5g", "Realme P4s 5G • 128 GB", "Realme", "Realme P4s 5G", "Peacock Green", "Everyday Value • Power 5G", 1149.0, 2299.0, 22999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSJWtMUgp9_3RAIF_dxYtT1QkmC3nNnL4COH2Rz5AiaTg&s=10"),
        makeRemoteDemoDevice("device-realme-realme-p4-power-5g", "realme P4 power 5G • 128 GB", "Realme", "realme P4 power 5G", "Hyper Silver", "Everyday Value • Titan Battery", 1199.0, 2399.0, 24999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcT7VplYf-LvD2ukGCLB1AlniJQR9YI4dNvPGZ7mSFBtfg&s=10")
    )

    private val batch2Devices = listOf(
        // Samsung (9)
        makeRemoteDemoDevice("device-samsung-galaxy-a55-5g", "Galaxy A55 5G • 128 GB", "Samsung", "Galaxy A55 5G", "Awesome Iceblue", "Super AMOLED 120Hz • 50MP OIS", 1899.0, 3799.0, 44999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQPd_8A2pKk1TQmureKV9YnN8OLOYkXS0cmZVeVI58GtA&s=10"),
        makeRemoteDemoDevice("device-samsung-galaxy-a57-5g", "Galaxy A57 5G • 256 GB", "Samsung", "Galaxy A57 5G", "Awesome Navy", "Awesome AMOLED • IP68 Water Resistance", 2400.0, 4800.0, 56999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRUStk81uOXkeI0SsXwrjibfQ5bJoMtGqsHKjSW_j-Few&s=10"),
        makeRemoteDemoDevice("device-samsung-galaxy-s26-ultra-5g", "Galaxy S26 Ultra 5G • 512 GB", "Samsung", "Galaxy S26 Ultra 5G", "Cobalt Violet", "200MP Quad ProVisual • Built-in S-Pen", 3999.0, 7999.0, 139999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10"),
        makeRemoteDemoDevice("device-samsung-galaxy-s26-plus", "Galaxy S26+ • 256 GB", "Samsung", "Galaxy S26+", "Black", "QHD+ Dynamic AMOLED 2X 120Hz", 3570.0, 7140.0, 119999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcS9Vt9gxzF1X6mPCP5LyqkNZbDQjdmGyj7Ma5RXcaB8zA&s=10"),
        makeRemoteDemoDevice("device-samsung-galaxy-s26", "Galaxy S26 • 256 GB", "Samsung", "Galaxy S26", "Cobalt Violet", "Next-Gen Galaxy AI Flagship", 2970.0, 5940.0, 87999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTrJls9T5vjdLUQ3QYH5JLZfHNRQuluQ9_I7cPBm6020g&s=10"),
        makeRemoteDemoDevice("device-samsung-galaxy-s26-fe", "Galaxy S26 FE • 256 GB", "Samsung", "Galaxy S26 FE", "Pistachio", "Fan Edition Flagship Power", 2670.0, 5340.0, 79999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQIfadiMHZEPpV5abDkltCyCLkC9BnFGjD4GNAJ5Wr25A&s"),
        makeRemoteDemoDevice("device-samsung-galaxy-z-flip-8-5g", "Galaxy Z Flip 8 5G • 256 GB", "Samsung", "Galaxy Z Flip 8 5G", "Pink", "Pocket Flip • Full FlexWindow", 4170.0, 8500.0, 124999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTnV1jlNFu20vOKrjT42J5gi2LflIX_UnYFwBycM5KuBA&s=10"),
        makeRemoteDemoDevice("device-samsung-galaxy-z-fold-8-5g", "Galaxy Z Fold 8 5G • 512 GB", "Samsung", "Galaxy Z Fold 8 5G", "Cream", "Immersive Multitasking Foldable", 5370.0, 11000.0, 179999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSskAZXMiwLx6p5-ODXPjhJEbMipBg9I_W6VqlYVv2o5g&s"),
        makeRemoteDemoDevice("device-samsung-galaxy-z-fold-8-ultra-5g", "Galaxy Z Fold 8 Ultra 5G • 512 GB", "Samsung", "Galaxy Z Fold 8 Ultra 5G", "Graphite", "Ultimate Foldable • Dual Titanium Hinge", 5970.0, 12000.0, 199999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTJ6iD6aiGK07o8HJcU05nC_QYEX7x1quRYzghK_cmYrA&s=10"),

        // Google (5)
        makeRemoteDemoDevice("device-google-pixel-10a-5g", "Pixel 10a 5G • 256 GB", "Google", "Pixel 10a 5G", "Berry", "Tensor AI • Magic Camera", 2070.0, 4140.0, 49999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQCfVaHLG0Ggi2RQXvjZDKtctnLCzCkZ5p5kAzbr3qumw&s=10"),
        makeRemoteDemoDevice("device-google-pixel-11-5g", "Pixel 11 5G • 256 GB", "Google", "Pixel 11 5G", "Pistachio", "Google Tensor G5 Flagship", 2970.0, 5940.0, 89999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTlcaaYqBPgwD8fzvI33exZjVq3fdkXg097WZ393SO9ig&s"),
        makeRemoteDemoDevice("device-google-pixel-11-pro-5g", "Pixel 11 Pro 5G • 256 GB", "Google", "Pixel 11 Pro 5G", "Canyon", "Pro Triple Telephoto • Super Actua", 3870.0, 7740.0, 119999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQS94ss5ZmNEBMUMEAEu4kjGI3z4l6V7ZjmdvCSpT257w&s"),
        makeRemoteDemoDevice("device-google-pixel-11-pro-xl-5g", "Pixel 11 Pro XL 5G • 256 GB", "Google", "Pixel 11 Pro XL 5G", "Olive", "Ultimate Pro Screen • 30x Super Res Zoom", 4470.0, 9000.0, 134999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10"),
        makeRemoteDemoDevice("device-google-pixel-11-pro-fold", "Pixel 11 Pro Fold • 512 GB", "Google", "Pixel 11 Pro Fold", "Olive", "Thinnest Foldable • Google Gemini Nano", 5670.0, 12000.0, 186999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0RrQvV_R_t1vKGLMqEgdD0-ppr72O-RXqXSGvO3bNwA&s"),

        // OnePlus (2)
        makeRemoteDemoDevice("57c9ff0a-a7b1-450c-bcbe-9d99e8201a68", "OnePlus Nord 6 5G • 256 GB", "OnePlus", "OnePlus Nord 6 5G", "Fresh Mint", "Nord Power • 100W SUPERVOOC", 2070.0, 4140.0, 38999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10"),
        makeRemoteDemoDevice("66229d59-463a-46fb-afa1-9db9123d0ce5", "OnePlus Nord CE 6 5G • 128 GB", "OnePlus", "OnePlus Nord CE 6 5G", "Lunar Pearl", "Core Edition • Smooth 120Hz", 1770.0, 3540.0, 29999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoFHU_RXnnp1LSV4PcZDYesckpx0xCaehb1Tb2iXYM4Q&s"),

        // Xiaomi (6)
        makeRemoteDemoDevice("10c851c4-fd8e-4c88-b8d1-ddfac67cba54", "Xiaomi 17 Ultra 5G • 512 GB", "Xiaomi", "Xiaomi 17 Ultra 5G", "White", "Ultimate Leica Summilux • 1-inch Sensor", 3870.0, 7740.0, 139999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcToVo3xMA4X0KSrN3-ZeJQ7aJrUNds-CQO-xA8VBFLU4Q&s=10"),
        makeRemoteDemoDevice("abe980f7-762e-4b1b-b213-4ccac71b1ee7", "Xiaomi 17 AI 5G • 256 GB", "Xiaomi", "Xiaomi 17 AI 5G", "Black", "Leica Flagship • 2K 120Hz", 2970.0, 5940.0, 89999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTFhLiauPZ84ioSzZM5Ayy1oHMhFNSlmSXL7D86eUU76g&s"),
        makeRemoteDemoDevice("0c27388a-2913-4fc2-887c-3a69f7449287", "Xiaomi 17T 5G • 256 GB", "Xiaomi", "Xiaomi 17T 5G", "Violet", "144Hz CrystalRes • Leica Triple Camera", 2550.0, 5100.0, 59999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTiRaDF2tVeo4rNCVqHvpSMaJbl08sgygCzSvoEwyerow&s=10"),
        makeRemoteDemoDevice("47eda19d-1b4a-4016-a7f4-8b0abca9a01c", "Redmi Turbo 5 • 256 GB", "Xiaomi", "Redmi Turbo 5", "Turbo White", "LiquidCool Flagship Killer", 1770.0, 3540.0, 41999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRXv9IK4GzWGIZXP-5wmSGVvorhercHXuBSWNo2cctOYA&s=10"),
        makeRemoteDemoDevice("f673cb6f-677b-495b-8c5b-7c6c15f1c510", "Redmi Note 15 Pro+ 5G • 256 GB", "Xiaomi", "Redmi Note 15 Pro+ 5G", "Coffee Mocha", "200MP OIS • IP68 Gorilla Glass", 1680.0, 3360.0, 39999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRorZj3LsITM7kxxl9Mz8kg1hA7U84IlOIYaBie6hz9aQ&s"),
        makeRemoteDemoDevice("a21b7509-30d5-477d-b0cd-e1c3de6433de", "Redmi Note 17 Pro 5G • 128 GB", "Xiaomi", "Redmi Note 17 Pro 5G", "Cloud Blue", "5G Performance • Triple Camera", 1560.0, 3120.0, 36999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSrvDi8zhwQO0WlsAgVfSUIo8rYxcTV4qaj-wv-WzBFRg&s=10"),

        // Nothing (3)
        makeRemoteDemoDevice("device-nothing-nothing-phone-4a-pro", "Nothing phone 4a pro • 256 GB", "Nothing", "Nothing phone 4a pro", "Silver", "Upper Mid-Range • Glyph Interface 2.0", 1599.0, 3199.0, 34999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSHf6kaOygAuj3IxT8f4bbOSuyerYql2XwgbJqo5plSDw&s=10"),
        makeRemoteDemoDevice("device-nothing-nothing-phone-4a", "Nothing phone 4a • 128 GB", "Nothing", "Nothing phone 4a", "Blue", "Mid-Range • Transparent Aesthetic", 1299.0, 2599.0, 27999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcT4UwZkHOWfRS7A196nrTSKENRzv4fVMjU_WNJ-x01Q3w&s=10"),
        makeRemoteDemoDevice("device-nothing-nothing-phone-4b", "Nothing phone 4b • 128 GB", "Nothing", "Nothing phone 4b", "Dark Slate", "Mid-Range • Minimalist Glyph Glow", 1399.0, 2799.0, 29999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQj5kPMFHoVzv9wKwUV8DcjZM1hdFydl3l9egjdT8MdTg&s=10"),

        // iQOO (2)
        makeRemoteDemoDevice("device-iqoo-iqoo-15r-5g", "IQOO 15R 5G • 256 GB", "iQOO", "IQOO 15R 5G", "Triumph Silver", "Flagship Performance • 144Hz AMOLED", 2499.0, 4999.0, 49999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQT8ZxdAQMjMYMW32ThlHJFTkXNm3hzWAgnLVvNO9ZNiw&s=10"),
        makeRemoteDemoDevice("device-iqoo-iqoo-z11-5g", "IQOO Z11 5G • 128 GB", "iQOO", "IQOO Z11 5G", "Aurora Green", "Mid-Range • Speed Champ Battery", 1199.0, 2399.0, 23999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRS2FvObnxcmu0UWQ_53_ZheXMUYORlO5eLi8Wc0OpDGQ&s=10"),

        // Infinix (3)
        makeDemoDevice("demo-infinix-gt-50-pro-5g", "Infinix GT 50 Pro 5G • 256 GB", "Infinix", "Infinix GT 50 Pro 5G", "Red Blaze", "Cyber Mecha Design • Cyberpunk LED", 2940.0, 9800.0, 69999.0, "phone_infinix_gt_50_pro_5g.png"),
        makeDemoDevice("demo-infinix-note-60-pro-pininfarina", "Infinix Note 60 Pro Pininfarina • 256 GB", "Infinix", "Infinix Note 60 Pro Pininfarina Edition", "Torino Black", "Italian Supercar Heritage Design", 1710.0, 5700.0, 40999.0, "phone_infinix_note_60_pro_pininfarina.png"),
        makeDemoDevice("demo-infinix-note-60-pro-5g", "Infinix Note 60 Pro 5G • 128 GB", "Infinix", "Infinix Note 60 Pro 5G", "Solar Orange", "108MP Camera • 5G Speed", 1350.0, 4500.0, 31999.0, "phone_infinix_note_60_pro_5g.png"),

        // Motorola (6)
        makeRemoteDemoDevice("device-motorola-motorola-edge-70-max", "Motorola edge 70 max • 256 GB", "Motorola", "Motorola edge 70 max", "Ice Melt", "Flagship Standard • Max Screen & Power", 2799.0, 5599.0, 64999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRuJJAtdV7d9V5fNvcfwHgRHFKfcdCQ3S1vCjtNMLt58A&s"),
        makeRemoteDemoDevice("device-motorola-motorola-signature", "Motorola signature • 256 GB", "Motorola", "Motorola signature", "Pantone Martini Olive", "Flagship Standard • 165Hz pOLED", 2899.0, 5799.0, 69999.0, "https://fdn2.gsmarena.com/vv/bigpic/motorola-signature.jpg"),
        makeRemoteDemoDevice("device-motorola-motorola-razr-fold", "Motorola razr fold • 256 GB", "Motorola", "Motorola razr fold", "Pantone Blackened Blue", "Foldable Flagship • Iconic Razr Fold", 3899.0, 7799.0, 99999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTBZzPTPalRZt6NfWSndll8b7h6vcsDGBLQKVxNs7M09Q&s=10"),
        makeRemoteDemoDevice("device-motorola-motorola-edge-70-pro-plus", "Motorola edge 70 pro plus • 256 GB", "Motorola", "Motorola edge 70 pro plus", "Pecan Beige", "Flagship Standard • Quad Curved OLED", 2499.0, 4999.0, 56999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSHN3_cWsfwZ8erlkc9O98D6B8bwrd6bf4dlHxdvdR3ow&s=10"),
        makeRemoteDemoDevice("device-motorola-motorola-edge-70-pro-5g", "Motorola edge 70 pro 5G • 256 GB", "Motorola", "Motorola edge 70 pro 5G", "Pantone Bronze Green", "Upper Mid-Range • 125W TurboPower", 1899.0, 3799.0, 42999.0, "https://fdn2.gsmarena.com/vv/bigpic/motorola-edge-70-pro-.jpg"),
        makeRemoteDemoDevice("device-motorola-motorola-edge-70-fusion", "Motorola edge 70 fusion • 128 GB", "Motorola", "Motorola edge 70 fusion", "Pantone Country Air", "Mid-Range • 50MP Sony LYT", 1299.0, 2599.0, 26999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSqGBUltiHsCzK42m9BIPkoseQIQ0l4Zus_p5MBW6JamQ&s=10"),

        // POCO (3)
        makeRemoteDemoDevice("device-poco-poco-x8-pro-max", "POCO X8 pro max • 256 GB", "POCO", "POCO X8 pro max", "Glacier White", "Flagship Performance • 120Hz AMOLED", 1799.0, 3599.0, 38999.0, "https://cdn.etoren.com/upload/images/0.16552400_1773799331_xiaomi-poco-x8-pro-5g-dual-sim-256gb-white-8gb-ram-global-version.png"),
        makeRemoteDemoDevice("device-poco-poco-x8-pro-5g", "POCO X8 pro 5G • 256 GB", "POCO", "POCO X8 pro 5G", "POCO Yellow", "Upper Mid-Range • 1.5K Flow AMOLED", 1449.0, 2899.0, 31999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSA-g_rSERVjI6PLwoFjP5NiDRfFiK_0WG0WwC6m9RfAA&s=10"),
        makeRemoteDemoDevice("device-poco-poco-x8-power-5g", "POCO X8 Power 5G • 128 GB", "POCO", "POCO X8 Power 5G", "Cyber Blue", "Mid-Range • High-Capacity Battery 5G", 1199.0, 2399.0, 24999.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTm3la8KsNKUrEHondoayq0mwB0JVMySS3mW9ZNv6kyCQ&s")
    )

    val tabletDevices = listOf(
        DemoDevice(
            id = "demo-tablet-apple-ipad-pro-13-m4",
            title = "iPad Pro 13\" (M4) • 256 GB",
            brand = "Apple",
            model = "iPad Pro 13\" (M4)",
            color = "Space Black • ₹1,29,900 Retail",
            condition = "13.0\" Ultra Retina XDR Tandem OLED • Apple M4",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "34 rentals",
            distance = "Bandra (1.2 km)",
            rent = 3999.0,
            originalRent = 5699.0,
            discount = "30% Auto-Discount",
            deposit = 7999.0,
            audit = "AUDIT #IPADPRO13M4",
            imageUrl = "https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?w=800&auto=format&fit=crop"
            ),
            retailPrice = 129900.0,
            launchYear = 2024,
            processor = "Apple M4 Chip (9-core CPU, 10-core GPU)",
            camera = "12MP Wide + LiDAR Scanner • 12MP Center Stage"
        ),
        DemoDevice(
            id = "demo-tablet-apple-ipad-air-11-m2",
            title = "iPad Air 11\" (M2) • 128 GB",
            brand = "Apple",
            model = "iPad Air 11\" (M2)",
            color = "Space Grey • ₹59,900 Retail",
            condition = "11.0\" Liquid Retina • Apple M2",
            lender = "Official Partner",
            rating = "4.8",
            rentalsCount = "29 rentals",
            distance = "Andheri (2.0 km)",
            rent = 2499.0,
            originalRent = 3599.0,
            discount = "30% Auto-Discount",
            deposit = 5000.0,
            audit = "AUDIT #IPADAIR11M2",
            imageUrl = "https://images.unsplash.com/photo-1561154464-82e9adf32764?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1561154464-82e9adf32764?w=800&auto=format&fit=crop"
            ),
            retailPrice = 59900.0,
            launchYear = 2024,
            processor = "Apple M2 Chip (8-core CPU, 10-core GPU)",
            camera = "12MP Wide Camera • 12MP Landscape Ultra Wide"
        ),
        DemoDevice(
            id = "demo-tablet-apple-ipad-mini-7",
            title = "iPad mini 7 • 128 GB",
            brand = "Apple",
            model = "iPad mini 7",
            color = "Starlight • ₹49,900 Retail",
            condition = "8.3\" Liquid Retina • Apple A17 Pro",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "22 rentals",
            distance = "Powai (3.1 km)",
            rent = 1999.0,
            originalRent = 2899.0,
            discount = "30% Auto-Discount",
            deposit = 4000.0,
            audit = "AUDIT #IPADMINI7",
            imageUrl = "https://images.unsplash.com/photo-1585790050230-5dd28404ccb9?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1585790050230-5dd28404ccb9?w=800&auto=format&fit=crop"
            ),
            retailPrice = 49900.0,
            launchYear = 2024,
            processor = "Apple A17 Pro (Apple Intelligence)",
            camera = "12MP Wide with Smart HDR 4"
        ),
        DemoDevice(
            id = "demo-tablet-samsung-tab-s10-ultra",
            title = "Galaxy Tab S10 Ultra • 256 GB",
            brand = "Samsung",
            model = "Galaxy Tab S10 Ultra",
            color = "Moonstone Gray • ₹1,08,999 Retail",
            condition = "14.6\" Dynamic AMOLED 2X 120Hz • Dimensity 9300+",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "31 rentals",
            distance = "Bandra (1.5 km)",
            rent = 3799.0,
            originalRent = 5399.0,
            discount = "30% Auto-Discount",
            deposit = 7500.0,
            audit = "AUDIT #TABS10ULTRA",
            imageUrl = "https://images.unsplash.com/photo-1527698266440-12104e498b76?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1527698266440-12104e498b76?w=800&auto=format&fit=crop"
            ),
            retailPrice = 108999.0,
            launchYear = 2024,
            processor = "MediaTek Dimensity 9300+ (4nm)",
            camera = "13MP + 8MP Ultra-Wide • Dual 12MP Front"
        ),
        DemoDevice(
            id = "demo-tablet-samsung-tab-s10-plus",
            title = "Galaxy Tab S10+ • 256 GB",
            brand = "Samsung",
            model = "Galaxy Tab S10+",
            color = "Platinum Silver • ₹90,999 Retail",
            condition = "12.4\" Dynamic AMOLED 2X 120Hz • S-Pen Included",
            lender = "Official Partner",
            rating = "4.8",
            rentalsCount = "26 rentals",
            distance = "Juhu (2.2 km)",
            rent = 2999.0,
            originalRent = 4299.0,
            discount = "30% Auto-Discount",
            deposit = 6000.0,
            audit = "AUDIT #TABS10PLUS",
            imageUrl = "https://images.unsplash.com/photo-1546054454-aa26e2b734c7?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1546054454-aa26e2b734c7?w=800&auto=format&fit=crop"
            ),
            retailPrice = 90999.0,
            launchYear = 2024,
            processor = "MediaTek Dimensity 9300+ (4nm)",
            camera = "13MP + 8MP Ultra-Wide • 12MP Ultra-Wide Front"
        ),
        DemoDevice(
            id = "demo-tablet-samsung-tab-s9-fe",
            title = "Galaxy Tab S9 FE • 128 GB",
            brand = "Samsung",
            model = "Galaxy Tab S9 FE",
            color = "Mint • ₹36,999 Retail",
            condition = "10.9\" 90Hz WQXGA • IP68 Water Resistant",
            lender = "Official Partner",
            rating = "4.7",
            rentalsCount = "38 rentals",
            distance = "Dadar (2.8 km)",
            rent = 1499.0,
            originalRent = 2199.0,
            discount = "30% Auto-Discount",
            deposit = 3000.0,
            audit = "AUDIT #TABS9FE",
            imageUrl = "https://images.unsplash.com/photo-1589739900243-4b52cd9b104e?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1589739900243-4b52cd9b104e?w=800&auto=format&fit=crop"
            ),
            retailPrice = 36999.0,
            launchYear = 2023,
            processor = "Exynos 1380 Octa-Core",
            camera = "8MP Rear Camera • 12MP Ultra-Wide Front"
        ),
        DemoDevice(
            id = "demo-tablet-xiaomi-pad-7-pro",
            title = "Xiaomi Pad 7 Pro • 128 GB",
            brand = "Xiaomi",
            model = "Xiaomi Pad 7 Pro",
            color = "Cyan • ₹39,999 Retail",
            condition = "11.2\" 3.2K 144Hz 3:2 • Snapdragon 8s Gen 3",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "24 rentals",
            distance = "Thane (4.0 km)",
            rent = 1899.0,
            originalRent = 2699.0,
            discount = "30% Auto-Discount",
            deposit = 3800.0,
            audit = "AUDIT #PAD7PRO",
            imageUrl = "https://images.unsplash.com/photo-1569683795645-b62e50fbf103?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1569683795645-b62e50fbf103?w=800&auto=format&fit=crop"
            ),
            retailPrice = 39999.0,
            launchYear = 2024,
            processor = "Snapdragon 8s Gen 3",
            camera = "50MP Main Camera • 32MP Front Camera"
        ),
        DemoDevice(
            id = "demo-tablet-xiaomi-pad-6",
            title = "Xiaomi Pad 6 • 128 GB",
            brand = "Xiaomi",
            model = "Xiaomi Pad 6",
            color = "Mist Blue • ₹26,999 Retail",
            condition = "11.0\" 2.8K 144Hz Dolby Vision • Snapdragon 870",
            lender = "Official Partner",
            rating = "4.8",
            rentalsCount = "45 rentals",
            distance = "Kurla (1.8 km)",
            rent = 1299.0,
            originalRent = 1899.0,
            discount = "30% Auto-Discount",
            deposit = 2600.0,
            audit = "AUDIT #PAD6",
            imageUrl = "https://images.unsplash.com/photo-1587033411391-5d9e51cce126?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1587033411391-5d9e51cce126?w=800&auto=format&fit=crop"
            ),
            retailPrice = 26999.0,
            launchYear = 2023,
            processor = "Qualcomm Snapdragon 870",
            camera = "13MP Rear Camera • 8MP Front Camera"
        ),
        DemoDevice(
            id = "demo-tablet-xiaomi-redmi-pad-pro",
            title = "Redmi Pad Pro 5G • 128 GB",
            brand = "Xiaomi",
            model = "Redmi Pad Pro 5G",
            color = "Quick Silver • ₹24,999 Retail",
            condition = "12.1\" 2.5K 120Hz Quad Speakers • Snapdragon 7s Gen 2",
            lender = "Official Partner",
            rating = "4.7",
            rentalsCount = "33 rentals",
            distance = "Ghatkopar (2.5 km)",
            rent = 1199.0,
            originalRent = 1699.0,
            discount = "30% Auto-Discount",
            deposit = 2400.0,
            audit = "AUDIT #REDMIPADPRO",
            imageUrl = "https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=800&auto=format&fit=crop"
            ),
            retailPrice = 24999.0,
            launchYear = 2024,
            processor = "Snapdragon 7s Gen 2 5G",
            camera = "8MP Rear Camera • 8MP Front Camera"
        ),
        DemoDevice(
            id = "demo-tablet-oneplus-pad-2",
            title = "OnePlus Pad 2 • 128 GB",
            brand = "OnePlus",
            model = "OnePlus Pad 2",
            color = "Nimbus Gray • ₹42,999 Retail",
            condition = "12.1\" 3K 144Hz 7:5 ReadFit • Snapdragon 8 Gen 3",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "28 rentals",
            distance = "Andheri (1.9 km)",
            rent = 2199.0,
            originalRent = 3199.0,
            discount = "30% Auto-Discount",
            deposit = 4400.0,
            audit = "AUDIT #OPPAD2",
            imageUrl = "https://images.unsplash.com/photo-1542744094-3a31f272c490?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1542744094-3a31f272c490?w=800&auto=format&fit=crop"
            ),
            retailPrice = 42999.0,
            launchYear = 2024,
            processor = "Qualcomm Snapdragon 8 Gen 3",
            camera = "13MP Clear Rear • 8MP Selfie"
        ),
        DemoDevice(
            id = "demo-tablet-oneplus-pad-go",
            title = "OnePlus Pad Go • 128 GB",
            brand = "OnePlus",
            model = "OnePlus Pad Go",
            color = "Twin Mint • ₹19,999 Retail",
            condition = "11.35\" 2.4K 90Hz Eye-Care • 4G LTE Supported",
            lender = "Official Partner",
            rating = "4.7",
            rentalsCount = "40 rentals",
            distance = "Malad (3.5 km)",
            rent = 999.0,
            originalRent = 1499.0,
            discount = "30% Auto-Discount",
            deposit = 2000.0,
            audit = "AUDIT #OPPADGO",
            imageUrl = "https://images.unsplash.com/photo-1542744173-8e7e53415bb0?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1542744173-8e7e53415bb0?w=800&auto=format&fit=crop"
            ),
            retailPrice = 19999.0,
            launchYear = 2023,
            processor = "MediaTek Helio G99 Octa-Core",
            camera = "8MP Rear Camera • 8MP Front Camera"
        ),
        DemoDevice(
            id = "demo-tablet-oneplus-pad-pro",
            title = "OnePlus Pad Pro • 256 GB",
            brand = "OnePlus",
            model = "OnePlus Pad Pro",
            color = "Khaki Green • ₹54,999 Retail",
            condition = "12.1\" 3K 144Hz 900 nits • 67W SUPERVOOC",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "21 rentals",
            distance = "Bandra (2.1 km)",
            rent = 2799.0,
            originalRent = 3999.0,
            discount = "30% Auto-Discount",
            deposit = 5500.0,
            audit = "AUDIT #OPPADPRO",
            imageUrl = "https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=800&auto=format&fit=crop"
            ),
            retailPrice = 54999.0,
            launchYear = 2024,
            processor = "Snapdragon 8 Gen 3 Leading Version",
            camera = "13MP Ultra-HD • 8MP Front"
        ),
        DemoDevice(
            id = "demo-tablet-lenovo-tab-p12-pro",
            title = "Lenovo Tab P12 Pro • 128 GB",
            brand = "Lenovo",
            model = "Lenovo Tab P12 Pro",
            color = "Storm Grey • ₹49,999 Retail",
            condition = "12.6\" 2K AMOLED 120Hz Dolby Vision • JBL Quad Audio",
            lender = "Official Partner",
            rating = "4.8",
            rentalsCount = "27 rentals",
            distance = "Vashi (5.2 km)",
            rent = 2399.0,
            originalRent = 3399.0,
            discount = "30% Auto-Discount",
            deposit = 4800.0,
            audit = "AUDIT #TABP12PRO",
            imageUrl = "https://images.unsplash.com/photo-1588872657578-7efd1f1555ed?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1588872657578-7efd1f1555ed?w=800&auto=format&fit=crop"
            ),
            retailPrice = 49999.0,
            launchYear = 2023,
            processor = "Snapdragon 870 Octa-Core",
            camera = "13MP + 5MP Wide • 8MP Front + ToF"
        ),
        DemoDevice(
            id = "demo-tablet-lenovo-legion-tab",
            title = "Lenovo Legion Tab • 256 GB",
            brand = "Lenovo",
            model = "Lenovo Legion Tab",
            color = "Storm Grey • ₹39,999 Retail",
            condition = "8.8\" QHD+ 144Hz PureSight Gaming • Dual USB-C",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "36 rentals",
            distance = "Chembur (3.0 km)",
            rent = 1999.0,
            originalRent = 2899.0,
            discount = "30% Auto-Discount",
            deposit = 4000.0,
            audit = "AUDIT #LEGIONTAB",
            imageUrl = "https://images.unsplash.com/photo-1544717305-2782549b5136?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1544717305-2782549b5136?w=800&auto=format&fit=crop"
            ),
            retailPrice = 39999.0,
            launchYear = 2024,
            processor = "Snapdragon 8+ Gen 1 Gaming",
            camera = "13MP Main + 2MP Macro • 8MP Front"
        ),
        DemoDevice(
            id = "demo-tablet-lenovo-tab-m11",
            title = "Lenovo Tab M11 • 64 GB",
            brand = "Lenovo",
            model = "Lenovo Tab M11",
            color = "Seafoam Green • ₹14,999 Retail",
            condition = "11.0\" 90Hz WUXGA • Lenovo Tab Pen Included",
            lender = "Official Partner",
            rating = "4.6",
            rentalsCount = "52 rentals",
            distance = "Borivali (4.5 km)",
            rent = 899.0,
            originalRent = 1299.0,
            discount = "30% Auto-Discount",
            deposit = 1800.0,
            audit = "AUDIT #TABM11",
            imageUrl = "https://images.unsplash.com/photo-1507238691740-187a5b1d37b8?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1507238691740-187a5b1d37b8?w=800&auto=format&fit=crop"
            ),
            retailPrice = 14999.0,
            launchYear = 2024,
            processor = "MediaTek Helio G88",
            camera = "8MP Rear Camera • 8MP Front Camera"
        )
    )

    val laptopDevices = listOf(
        DemoDevice(
            id = "demo-laptop-apple-macbook-pro-16-m3",
            title = "MacBook Pro 16\" (M3 Max) • 1 TB",
            brand = "Apple",
            model = "MacBook Pro 16\" (M3 Max)",
            color = "Space Black • ₹3,49,900 Retail",
            condition = "16.2\" Liquid Retina XDR 120Hz • M3 Max (16C CPU, 40C GPU)",
            lender = "Official Partner",
            rating = "5.0",
            rentalsCount = "19 rentals",
            distance = "Bandra (1.0 km)",
            rent = 5999.0,
            originalRent = 8499.0,
            discount = "30% Auto-Discount",
            deposit = 12000.0,
            audit = "AUDIT #MBP16M3MAX",
            imageUrl = "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=800&auto=format&fit=crop"
            ),
            retailPrice = 349900.0,
            launchYear = 2024,
            processor = "Apple M3 Max (16-core CPU, 40-core GPU, 16-core Neural Engine)",
            camera = "1080p FaceTime HD Camera • Studio-quality 3-mic array"
        ),
        DemoDevice(
            id = "demo-laptop-apple-macbook-air-15-m3",
            title = "MacBook Air 15\" (M3) • 512 GB",
            brand = "Apple",
            model = "MacBook Air 15\" (M3)",
            color = "Midnight • ₹1,54,900 Retail",
            condition = "15.3\" Liquid Retina 500 nits • Apple M3 (8C CPU, 10C GPU)",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "35 rentals",
            distance = "Juhu (1.8 km)",
            rent = 3499.0,
            originalRent = 4999.0,
            discount = "30% Auto-Discount",
            deposit = 7000.0,
            audit = "AUDIT #MBA15M3",
            imageUrl = "https://images.unsplash.com/photo-1611186871348-b1ce696e52c9?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1611186871348-b1ce696e52c9?w=800&auto=format&fit=crop"
            ),
            retailPrice = 154900.0,
            launchYear = 2024,
            processor = "Apple M3 (8-core CPU, 10-core GPU)",
            camera = "1080p FaceTime HD Camera • MagSafe 3"
        ),
        DemoDevice(
            id = "demo-laptop-dell-xps-16",
            title = "Dell XPS 16 (9640) • 1 TB",
            brand = "Dell",
            model = "Dell XPS 16 (9640)",
            color = "Platinum Silver • ₹2,89,990 Retail",
            condition = "16.3\" 4K+ OLED Touch • Core Ultra 9 185H + RTX 4070",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "23 rentals",
            distance = "Andheri (2.4 km)",
            rent = 4999.0,
            originalRent = 6999.0,
            discount = "30% Auto-Discount",
            deposit = 10000.0,
            audit = "AUDIT #DELLXPS16",
            imageUrl = "https://images.unsplash.com/photo-1593642632823-8f785ba67e45?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1593642632823-8f785ba67e45?w=800&auto=format&fit=crop"
            ),
            retailPrice = 289990.0,
            launchYear = 2024,
            processor = "Intel Core Ultra 9 185H (16 cores, up to 5.1 GHz) + NVIDIA RTX 4070 (8GB)",
            camera = "FHD (1080p) Webcam with Windows Hello"
        ),
        DemoDevice(
            id = "demo-laptop-dell-alienware-m18-r2",
            title = "Alienware m18 R2 Gaming • 1 TB",
            brand = "Dell",
            model = "Alienware m18 R2 Gaming",
            color = "Dark Metallic Moon • ₹3,99,990 Retail",
            condition = "18.0\" QHD+ 165Hz ComfortView Plus • Core i9-14900HX + RTX 4090",
            lender = "Official Partner",
            rating = "5.0",
            rentalsCount = "15 rentals",
            distance = "Powai (3.3 km)",
            rent = 6499.0,
            originalRent = 8999.0,
            discount = "30% Auto-Discount",
            deposit = 13000.0,
            audit = "AUDIT #ALIENWAREM18",
            imageUrl = "https://images.unsplash.com/photo-1603302576837-37561b2e2302?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1603302576837-37561b2e2302?w=800&auto=format&fit=crop"
            ),
            retailPrice = 399990.0,
            launchYear = 2024,
            processor = "Intel Core i9-14900HX (24 cores) + NVIDIA RTX 4090 (16GB GDDR6)",
            camera = "FHD HDR IR Camera • CherryMX Mechanical Keyboard"
        ),
        DemoDevice(
            id = "demo-laptop-lenovo-thinkpad-x1-carbon-gen-12",
            title = "ThinkPad X1 Carbon Gen 12 • 512 GB",
            brand = "Lenovo",
            model = "ThinkPad X1 Carbon Gen 12",
            color = "Eclipse Black • ₹1,98,000 Retail",
            condition = "14.0\" 2.8K OLED 120Hz • Intel Core Ultra 7 155H",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "31 rentals",
            distance = "BKC (1.4 km)",
            rent = 3899.0,
            originalRent = 5499.0,
            discount = "30% Auto-Discount",
            deposit = 7800.0,
            audit = "AUDIT #THINKPADX1",
            imageUrl = "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=800&auto=format&fit=crop"
            ),
            retailPrice = 198000.0,
            launchYear = 2024,
            processor = "Intel Core Ultra 7 155H with Intel Arc Graphics",
            camera = "8MP MIPI Computer Vision Webcam"
        ),
        DemoDevice(
            id = "demo-laptop-lenovo-legion-pro-7i-gen-9",
            title = "Legion Pro 7i Gen 9 • 1 TB",
            brand = "Lenovo",
            model = "Legion Pro 7i Gen 9",
            color = "Onyx Grey • ₹2,69,990 Retail",
            condition = "16.0\" WQXGA 240Hz PureSight • i9-14900HX + RTX 4080",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "20 rentals",
            distance = "Vile Parle (2.1 km)",
            rent = 5299.0,
            originalRent = 7499.0,
            discount = "30% Auto-Discount",
            deposit = 10500.0,
            audit = "AUDIT #LEGIONPRO7I",
            imageUrl = "https://images.unsplash.com/photo-1602080858428-57174f9431cf?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1602080858428-57174f9431cf?w=800&auto=format&fit=crop"
            ),
            retailPrice = 269990.0,
            launchYear = 2024,
            processor = "Intel Core i9-14900HX + NVIDIA RTX 4080 (12GB GDDR6 175W)",
            camera = "1080p FHD with E-shutter • Coldfront Vapor Cooling"
        ),
        DemoDevice(
            id = "demo-laptop-hp-spectre-x360-16",
            title = "HP Spectre x360 16\" 2-in-1 • 1 TB",
            brand = "HP",
            model = "HP Spectre x360 16\" 2-in-1",
            color = "Nightfall Black • ₹1,89,999 Retail",
            condition = "16.0\" 2.8K OLED Touch 120Hz + Stylus • Core Ultra 7 + RTX 4050",
            lender = "Official Partner",
            rating = "4.8",
            rentalsCount = "25 rentals",
            distance = "Bandra (1.6 km)",
            rent = 4199.0,
            originalRent = 5999.0,
            discount = "30% Auto-Discount",
            deposit = 8400.0,
            audit = "AUDIT #HPSPECTRE16",
            imageUrl = "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=800&auto=format&fit=crop"
            ),
            retailPrice = 189999.0,
            launchYear = 2024,
            processor = "Intel Core Ultra 7 155H + NVIDIA RTX 4050 (6GB)",
            camera = "HP Wide Vision 9MP IR Camera with privacy shutter"
        ),
        DemoDevice(
            id = "demo-laptop-hp-omen-transcend-14",
            title = "HP OMEN Transcend 14 • 1 TB",
            brand = "HP",
            model = "HP OMEN Transcend 14",
            color = "Shadow Black • ₹1,74,999 Retail",
            condition = "14.0\" 2.8K 120Hz OLED 0.2ms • Core Ultra 9 + RTX 4060",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "28 rentals",
            distance = "Santa Cruz (2.0 km)",
            rent = 3799.0,
            originalRent = 5399.0,
            discount = "30% Auto-Discount",
            deposit = 7600.0,
            audit = "AUDIT #HPOMEN14",
            imageUrl = "https://images.unsplash.com/photo-1525547719571-a2d4ac8945e2?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1525547719571-a2d4ac8945e2?w=800&auto=format&fit=crop"
            ),
            retailPrice = 174999.0,
            launchYear = 2024,
            processor = "Intel Core Ultra 9 185H + NVIDIA RTX 4060 (8GB)",
            camera = "HP True Vision 1080p FHD IR Camera • HyperX Audio"
        ),
        DemoDevice(
            id = "demo-laptop-asus-rog-zephyrus-g16",
            title = "ROG Zephyrus G16 (2025) • 1 TB",
            brand = "ASUS",
            model = "ROG Zephyrus G16 (2025)",
            color = "Eclipse Gray • ₹2,19,990 Retail",
            condition = "16.0\" 2.5K 240Hz ROG Nebula OLED • Ryzen AI 9 + RTX 4070",
            lender = "Official Partner",
            rating = "4.9",
            rentalsCount = "33 rentals",
            distance = "Andheri (2.2 km)",
            rent = 4799.0,
            originalRent = 6799.0,
            discount = "30% Auto-Discount",
            deposit = 9600.0,
            audit = "AUDIT #ROGZEPHYRUSG16",
            imageUrl = "https://images.unsplash.com/photo-1587614382346-4ec70e388b28?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1587614382346-4ec70e388b28?w=800&auto=format&fit=crop"
            ),
            retailPrice = 219990.0,
            launchYear = 2025,
            processor = "AMD Ryzen AI 9 HX 370 + NVIDIA RTX 4070 (8GB)",
            camera = "1080p FHD IR Camera with Windows Hello"
        ),
        DemoDevice(
            id = "demo-laptop-asus-zenbook-duo",
            title = "Zenbook Duo Dual OLED • 1 TB",
            brand = "ASUS",
            model = "Zenbook Duo Dual OLED",
            color = "Inkwell Gray • ₹1,99,990 Retail",
            condition = "Dual 14.0\" 3K 120Hz Lumina OLEDs • Core Ultra 9 185H",
            lender = "Official Partner",
            rating = "4.8",
            rentalsCount = "18 rentals",
            distance = "Juhu (2.5 km)",
            rent = 3999.0,
            originalRent = 5699.0,
            discount = "30% Auto-Discount",
            deposit = 8000.0,
            audit = "AUDIT #ZENBOOKDUO",
            imageUrl = "https://images.unsplash.com/photo-1537498425277-c283d32ef9db?w=800&auto=format&fit=crop",
            galleryPhotos = listOf(
                "https://images.unsplash.com/photo-1537498425277-c283d32ef9db?w=800&auto=format&fit=crop"
            ),
            retailPrice = 199990.0,
            launchYear = 2024,
            processor = "Intel Core Ultra 9 185H (Intel Arc Graphics)",
            camera = "FHD IR camera with ambient light sensor"
        )
    )

    val brandCatalogDevices: List<DemoDevice> = listOf(
        // Infinix
        makeDemoDevice("demo-infinix-gt-20-pro", "Infinix GT 20 Pro 5G • 256 GB", "Infinix", "Infinix GT 20 Pro 5G", "Mecha Silver • ₹24,999 Retail", "Dimensity 8200 Ultimate • Pixelworks X5", 1199.0, 2500.0, 24999.0, "phone_infinix_gt_50_pro_5g.png"),
        makeDemoDevice("demo-infinix-gt-10-pro", "Infinix GT 10 Pro 5G • 256 GB", "Infinix", "Infinix GT 10 Pro 5G", "Cyber Black • ₹19,999 Retail", "Cyber Mecha Design • Dimensity 8050", 999.0, 2000.0, 19999.0, "phone_infinix_gt_50_pro_5g.png"),
        makeDemoDevice("demo-infinix-gt-50-pro-5g", "Infinix GT 50 Pro 5G • 512 GB", "Infinix", "Infinix GT 50 Pro 5G", "Cyber Blue • ₹32,999 Retail", "2026 Gaming Flagship • Active Cooling", 1599.0, 3200.0, 32999.0, "phone_infinix_gt_50_pro_5g.png"),
        makeDemoDevice("demo-infinix-zero-40", "Infinix Zero 40 5G • 256 GB", "Infinix", "Infinix Zero 40 5G", "Violet Garden • ₹27,999 Retail", "4K 60fps Front & Rear • GoPro Mode", 1399.0, 2800.0, 27999.0, "phone_infinix_note_60_pro_5g.png"),
        makeDemoDevice("demo-infinix-zero-30", "Infinix Zero 30 5G • 256 GB", "Infinix", "Infinix Zero 30 5G", "Golden Hour • ₹21,999 Retail", "Curved AMOLED • 50MP 4K Selfie", 1099.0, 2200.0, 21999.0, "phone_infinix_note_60_pro_5g.png"),
        makeDemoDevice("demo-infinix-zero-ultra", "Infinix Zero Ultra • 256 GB", "Infinix", "Infinix Zero Ultra", "Cosset White • ₹32,999 Retail", "180W Thunder Charge • 200MP OIS", 1499.0, 3000.0, 32999.0, "phone_infinix_note_60_pro_5g.png"),
        makeDemoDevice("demo-infinix-note-40-pro-plus", "Infinix Note 40 Pro+ 5G • 256 GB", "Infinix", "Infinix Note 40 Pro+ 5G", "Obsidian Black • ₹23,999 Retail", "100W All-Round FastCharge 2.0 • MagCharge", 1149.0, 2300.0, 23999.0, "phone_infinix_note_60_pro_5g.png"),
        makeDemoDevice("demo-infinix-note-40-pro", "Infinix Note 40 Pro 5G • 256 GB", "Infinix", "Infinix Note 40 Pro 5G", "Vintage Green • ₹19,999 Retail", "Curved 3D AMOLED • 108MP OIS", 999.0, 2000.0, 19999.0, "phone_infinix_note_60_pro_5g.png"),
        makeDemoDevice("demo-infinix-note-40", "Infinix Note 40 5G • 256 GB", "Infinix", "Infinix Note 40 5G", "Titan Gold • ₹16,999 Retail", "Halo AI Lighting • 120Hz AMOLED", 849.0, 1700.0, 16999.0, "phone_infinix_note_60_pro_5g.png"),
        makeDemoDevice("demo-infinix-note-60-pro-5g", "Infinix Note 60 Pro 5G • 256 GB", "Infinix", "Infinix Note 60 Pro 5G", "Slate Gray • ₹25,999 Retail", "2026 AI Imaging & MagPower Series", 1249.0, 2500.0, 25999.0, "phone_infinix_note_60_pro_5g.png"),
        makeDemoDevice("demo-infinix-note-60-pro-pininfarina", "Infinix Note 60 Pro Pininfarina • 512 GB", "Infinix", "Infinix Note 60 Pro Pininfarina", "Italian Racing Red • ₹34,999 Retail", "Pininfarina Aerodynamic Automotive Styling", 1699.0, 3500.0, 34999.0, "phone_infinix_note_60_pro_pininfarina.png"),
        makeDemoDevice("demo-infinix-hot-50-pro-plus", "Infinix Hot 50 Pro+ • 128 GB", "Infinix", "Infinix Hot 50 Pro+", "Titanium Grey • ₹13,999 Retail", "World's Slimmest 3D-Curved Slim Design", 699.0, 1400.0, 13999.0, "phone_infinix_gt_50_pro_5g.png"),
        makeDemoDevice("demo-infinix-hot-50", "Infinix Hot 50 5G • 128 GB", "Infinix", "Infinix Hot 50 5G", "Vibrant Blue • ₹10,999 Retail", "Dimensity 6300 5G • 120Hz Display", 549.0, 1100.0, 10999.0, "phone_infinix_gt_50_pro_5g.png"),
        makeDemoDevice("demo-infinix-hot-40-pro", "Infinix Hot 40 Pro • 128 GB", "Infinix", "Infinix Hot 40 Pro", "Palm Blue • ₹11,999 Retail", "Helio G99 • Magic Ring Display", 599.0, 1200.0, 11999.0, "phone_infinix_gt_50_pro_5g.png"),
        makeDemoDevice("demo-infinix-smart-8-hd", "Infinix Smart 8 HD • 64 GB", "Infinix", "Infinix Smart 8 HD", "Crystal Green • ₹6,999 Retail", "90Hz Punch-Hole Display", 349.0, 700.0, 6999.0, "phone_infinix_gt_50_pro_5g.png"),

        // Asus ROG
        makeDemoDevice("demo-2026-rog9p", "ROG Phone 9 Pro • 512 GB", "Asus ROG", "ROG Phone 9 Pro", "Phantom Black • ₹99,999 Retail", "Snapdragon 8 Elite • AniMe Matrix • 185Hz", 4499.0, 9000.0, 99999.0, "phone_rog_9pro.png"),
        makeDemoDevice("demo-asus-rog-9", "ROG Phone 9 • 256 GB", "Asus ROG", "ROG Phone 9", "Storm White • ₹79,999 Retail", "Snapdragon 8 Elite • GameCool 9", 3799.0, 7500.0, 79999.0, "phone_rog_9pro.png"),
        makeDemoDevice("demo-asus-rog-8-pro", "ROG Phone 8 Pro Edition • 512 GB", "Asus ROG", "ROG Phone 8 Pro Edition", "Phantom Black • ₹94,999 Retail", "Snapdragon 8 Gen 3 • AniMe Vision", 3999.0, 8000.0, 94999.0, "phone_rog_8pro.png"),
        makeDemoDevice("demo-asus-rog-8", "ROG Phone 8 • 256 GB", "Asus ROG", "ROG Phone 8", "Rebel Grey • ₹74,999 Retail", "Snapdragon 8 Gen 3 • IP68", 3299.0, 6500.0, 74999.0, "phone_rog_8.png"),
        makeDemoDevice("demo-asus-rog-7-ultimate", "ROG Phone 7 Ultimate • 512 GB", "Asus ROG", "ROG Phone 7 Ultimate", "Storm White • ₹89,999 Retail", "AeroActive Portal • Snapdragon 8 Gen 2", 3499.0, 7000.0, 89999.0, "phone_rog_7u.png"),
        makeDemoDevice("demo-asus-rog-7", "ROG Phone 7 • 256 GB", "Asus ROG", "ROG Phone 7", "Phantom Black • ₹69,999 Retail", "165Hz AMOLED • 6000mAh", 2899.0, 6000.0, 69999.0, "phone_rog_7u.png"),
        makeDemoDevice("demo-asus-rog-6d-ultimate", "ROG Phone 6D Ultimate • 512 GB", "Asus ROG", "ROG Phone 6D Ultimate", "Space Gray • ₹79,999 Retail", "Dimensity 9000+ • AeroActive Portal", 2799.0, 5500.0, 79999.0, "phone_rog.png"),
        makeDemoDevice("demo-asus-rog-6-pro", "ROG Phone 6 Pro • 512 GB", "Asus ROG", "ROG Phone 6 Pro", "Storm White • ₹74,999 Retail", "ROG Vision Rear Display", 2699.0, 5000.0, 74999.0, "phone_rog.png"),
        makeDemoDevice("demo-asus-rog-6", "ROG Phone 6 • 256 GB", "Asus ROG", "ROG Phone 6", "Phantom Black • ₹59,999 Retail", "Snapdragon 8+ Gen 1", 2299.0, 4500.0, 59999.0, "phone_rog.png"),
        makeDemoDevice("demo-asus-rog-5s-pro", "ROG Phone 5s Pro • 512 GB", "Asus ROG", "ROG Phone 5s Pro", "Glossy Black • ₹54,999 Retail", "Snapdragon 888+ • Rear Touch Sensors", 1999.0, 4000.0, 54999.0, "phone_rog.png"),

        // LAVA
        makeDemoDevice("demo-lava-agni-3", "LAVA Agni 3 5G • 256 GB", "LAVA", "LAVA Agni 3 5G", "Heather Glass • ₹22,999 Retail", "Dual AMOLED Display (1.74\" Rear + 1.5K 120Hz 3D Curved)", 1099.0, 2200.0, 22999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-agni-2", "LAVA Agni 2 5G • 256 GB", "LAVA", "LAVA Agni 2 5G", "Glass Viridian • ₹19,999 Retail", "Dimensity 7050 • 120Hz Curved AMOLED", 949.0, 1900.0, 19999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-agni", "LAVA Agni 5G • 128 GB", "LAVA", "LAVA Agni 5G", "Fiery Blue • ₹16,999 Retail", "Dimensity 810 5G • 90Hz Display", 799.0, 1600.0, 16999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-blaze-curve", "LAVA Blaze Curve 5G • 256 GB", "LAVA", "LAVA Blaze Curve 5G", "Iron Glass • ₹17,999 Retail", "Segment 1st 120Hz 3D Curved AMOLED • Stereo Speakers", 899.0, 1800.0, 17999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-blaze-3", "LAVA Blaze 3 5G • 128 GB", "LAVA", "LAVA Blaze 3 5G", "Glass Gold • ₹11,499 Retail", "Vibe Light • Dimensity 6300 5G", 599.0, 1200.0, 11499.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-blaze-duo", "LAVA Blaze Duo 5G • 128 GB", "LAVA", "LAVA Blaze Duo 5G", "Starlight Black • ₹12,999 Retail", "Dual Screen Display Innovation", 649.0, 1300.0, 12999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-blaze-2", "LAVA Blaze 2 5G • 128 GB", "LAVA", "LAVA Blaze 2 5G", "Glass Black • ₹9,999 Retail", "Dimensity 6020 • Ring Light Notification", 499.0, 1000.0, 9999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-blaze-5g", "LAVA Blaze 5G • 128 GB", "LAVA", "LAVA Blaze 5G", "Glass Green • ₹9,499 Retail", "Most Affordable Clean Android 5G", 479.0, 950.0, 9499.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-storm-5g", "LAVA Storm 5G • 128 GB", "LAVA", "LAVA Storm 5G", "Gale Green • ₹12,999 Retail", "Dimensity 6080 5G • 50MP Camera", 649.0, 1300.0, 12999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-storm-play", "LAVA Storm Play 5G • 128 GB", "LAVA", "LAVA Storm Play 5G", "Thunder Black • ₹13,499 Retail", "Gaming Tuned Performance Edition", 679.0, 1350.0, 13499.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-yuva-3-pro", "LAVA Yuva 3 Pro • 128 GB", "LAVA", "LAVA Yuva 3 Pro", "Desert Gold • ₹8,999 Retail", "Premium AG Glass Back • 50MP AI", 449.0, 900.0, 8999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-yuva-5g", "LAVA Yuva 5G • 128 GB", "LAVA", "LAVA Yuva 5G", "Mystic Green • ₹9,499 Retail", "Unisoc T750 5G • Matte Glass Finish", 479.0, 950.0, 9499.0, "phone_placeholder.png"),
        makeDemoDevice("demo-lava-o2", "LAVA O2 • 128 GB", "LAVA", "LAVA O2", "Imperial Green • ₹7,999 Retail", "Fastest in Segment Unisoc T616", 399.0, 800.0, 7999.0, "phone_placeholder.png"),

        // Tecno
        makeDemoDevice("demo-tecno-phantom-v-fold2", "Phantom V Fold2 5G • 512 GB", "Tecno", "Phantom V Fold2 5G", "Karst Green • ₹79,999 Retail", "7.85\" 120Hz Foldable LTPO AMOLED • Dimensity 9000+", 3699.0, 7500.0, 79999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-phantom-v-flip2", "Phantom V Flip2 5G • 256 GB", "Tecno", "Phantom V Flip2 5G", "Moondust Grey • ₹49,999 Retail", "3.64\" Cover AMOLED • Pocket Foldable Flagship", 2299.0, 4500.0, 49999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-phantom-v-fold", "Phantom V Fold 5G • 256 GB", "Tecno", "Phantom V Fold 5G", "Black • ₹69,999 Retail", "Flagship Foldable AMOLED 120Hz", 3199.0, 6500.0, 69999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-phantom-x2-pro", "Phantom X2 Pro 5G • 256 GB", "Tecno", "Phantom X2 Pro 5G", "Mars Orange • ₹44,999 Retail", "World's 1st Retractable Portrait Lens", 1999.0, 4000.0, 44999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-camon-30-premier", "Camon 30 Premier 5G • 512 GB", "Tecno", "Camon 30 Premier 5G", "Alps Snowy White • ₹39,999 Retail", "Sony IMX890 • PolarAce AI Imaging Chip", 1899.0, 3800.0, 39999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-camon-30-pro", "Camon 30 Pro 5G • 256 GB", "Tecno", "Camon 30 Pro 5G", "Icelandic Blue • ₹26,999 Retail", "Dimensity 8200 5G • 50MP Eye-AF Front", 1299.0, 2600.0, 26999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-camon-30", "Camon 30 5G • 256 GB", "Tecno", "Camon 30 5G", "Emerald Green • ₹22,999 Retail", "Dimensity 7020 5G • 70W FastCharge", 1099.0, 2200.0, 22999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-camon-20-pro", "Camon 20 Pro 5G • 128 GB", "Tecno", "Camon 20 Pro 5G", "Dark Welkin • ₹17,999 Retail", "Dimensity 8050 • 64MP RGBW OIS", 899.0, 1800.0, 17999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-pova-6-pro", "Pova 6 Pro 5G • 256 GB", "Tecno", "Pova 6 Pro 5G", "Comet Green • ₹19,999 Retail", "6000mAh Battery • Dynamic MiniLED Light", 999.0, 2000.0, 19999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-pova-6-neo", "Pova 6 Neo 5G • 128 GB", "Tecno", "Pova 6 Neo 5G", "Starry Silver • ₹12,999 Retail", "5000mAh • 108MP AI Clear Camera", 649.0, 1300.0, 12999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-pova-5-pro", "Pova 5 Pro 5G • 128 GB", "Tecno", "Pova 5 Pro 5G", "Silver Fantasy • ₹14,999 Retail", "Mecha Light Strip • 68W Ultra Charge", 749.0, 1500.0, 14999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-spark-20-pro-plus", "Spark 20 Pro+ • 256 GB", "Tecno", "Spark 20 Pro+", "Temporal Orbits • ₹14,999 Retail", "Curved 120Hz AMOLED • 108MP Camera", 749.0, 1500.0, 14999.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-spark-20", "Spark 20 5G • 128 GB", "Tecno", "Spark 20 5G", "Gravity Black • ₹10,499 Retail", "Stereo Dual Speakers • 50MP Main", 529.0, 1050.0, 10499.0, "phone_placeholder.png"),
        makeDemoDevice("demo-tecno-pop-8", "Tecno Pop 8 • 64 GB", "Tecno", "Tecno Pop 8", "Mystery White • ₹6,499 Retail", "90Hz Screen with Dynamic Port", 329.0, 650.0, 6499.0, "phone_placeholder.png")
    )

    @Volatile
    var devices: List<DemoDevice> = baseDevices + batch1Devices + batch2Devices + tabletDevices + laptopDevices + brandCatalogDevices

    fun getDeviceById(id: String): DemoDevice {
        devices.find { it.id.equals(id, ignoreCase = true) }?.let { return it }
        val cleanId = id.removePrefix("catalog-")
        dynamicBrandPhones.find { it.id.equals(cleanId, ignoreCase = true) || it.listingId.equals(id, ignoreCase = true) }?.let { item ->
            return DemoDevice(
                id = if (item.id.isNotBlank()) item.id else id,
                title = "${item.name} • ${item.storageOptions.firstOrNull() ?: "128 GB"}",
                brand = item.brand,
                model = item.name,
                color = item.colorOptions.firstOrNull() ?: "Default Color",
                condition = "Flagship Standard • Master Catalog",
                lender = "Official Partner",
                rating = "4.9",
                rentalsCount = "10 rentals",
                distance = "Available Online",
                rent = item.monthlyRent,
                originalRent = item.monthlyRent * 1.3,
                discount = "30% Auto-Discount",
                deposit = item.deposit,
                audit = "AUDIT #${item.id.take(8).uppercase()}",
                imageUrl = item.imageUrl.ifBlank { getServerImageUrl(item.brand, item.name) },
                galleryPhotos = listOf(item.imageUrl.ifBlank { getServerImageUrl(item.brand, item.name) }),
                launchYear = 2026
            )
        }
        return devices.first()
    }

    fun getPhonePhoto(brand: String, model: String): String {
        val dynamic = getDynamicImageUrl(brand, model)
        if (!dynamic.isNullOrBlank()) return dynamic

        val b = brand.lowercase().trim()
        val m = model.lowercase().trim()

        return when {
            // Apple iPhone
            m.contains("16 pro max") -> "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=800&auto=format&fit=crop"
            m.contains("16 pro") -> "https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop"
            m.contains("16 plus") -> "https://images.unsplash.com/photo-1589492477829-5e65395b66cc?w=800&auto=format&fit=crop"
            m.contains("16") && (b.contains("apple") || m.contains("iphone")) -> "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop"
            m.contains("15 pro") -> "https://images.unsplash.com/photo-1563203369-26f2e4a5ccf7?w=800&auto=format&fit=crop"
            m.contains("15") && (b.contains("apple") || m.contains("iphone")) -> "https://images.unsplash.com/photo-1556656793-08538906a9f8?w=800&auto=format&fit=crop"
            m.contains("se 4") || (m.contains("se") && b.contains("apple")) -> "https://images.unsplash.com/photo-1523206489230-c012c64b2b48?w=800&auto=format&fit=crop"

            // Vivo & iQOO
            m.contains("x300 ultra") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQWau1p1Gx15fk89z91l8a_lqhsZTpvNNrWTIGtiX8p7Q&s=10"
            m.contains("x300 fe") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUgU3N0g6LUjXpH4nAWZiyL6KG3BI1jiglv2f88Y7WbA&s=10"
            m.contains("v80") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ8Ai0j_Q4Q_m1R24wblKl56jX8ktk_gsLUpTSQxpgVew&s=10"
            m.contains("v70 elite") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR-KBw8PCzkCrQAefocbVFNm7o3hkfSEKsWuTfitGRVyQ&s"
            m.contains("v70 fe") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTd_9k1eazK0GD63EYO_DZJcmVYZ-UQG5VemiiP_n-FaQ&s=10"
            m.contains("t5 pro") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSEst15yBAgQqeQwq_MHdnSgmpreFUsS0rwgaaEdD8dzw&s=10"
            b.contains("vivo") && m.contains("t5") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTGigbASbQQDtrizOUGP9-8joyOZbbmreEL4vPenNxUlQ&s=10"
            m.contains("15r") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQT8ZxdAQMjMYMW32ThlHJFTkXNm3hzWAgnLVvNO9ZNiw&s=10"
            m.contains("z11") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRS2FvObnxcmu0UWQ_53_ZheXMUYORlO5eLi8Wc0OpDGQ&s=10"

            // Oppo & Realme
            m.contains("find x10 pro max") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRa57Vs8V4m2Lc6wu7zW--YEyTkxs6tQpFHu_PVhdrtWA&s=10"
            m.contains("find x9 ultra") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTAaEL3mCKYHeMMCZq4Z6LjXbhZ2kNU8vpWUmDDK5YH1g&s=10"
            m.contains("find x10") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSIe9psX67QNbY6m1WB1GIKRcjh9KTBKNWIHlLRQmN2JQ&s=10"
            m.contains("find x9s") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRkAqqJVq0xlDqMz49WeZxo_DAJu09nIwgsI5mXkCf-4g&s=10"
            m.contains("reno 15 pro") || m.contains("reno15 pro") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTqa073_q4KvKdFxw087qgRyuul8jLCD-nTmsOd9DS1Gw&s=10"
            m.contains("reno 16 c") || m.contains("reno 16c") || m.contains("reno16c") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUt6LDIhhqxON7klqynfP-g55sQ4RXliqzWOmC5Gvq_w&s=10"
            m.contains("reno 16") || m.contains("reno16") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR_X77NIuotAY63Obwqc1JGUCIk3DGpfxD9SR0elqoXcA&s=10"
            m.contains("reno 15") || m.contains("reno15") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR3H2PbSoagR7q0WdzODT67AhaWle4F9ZztVBErgdUwbQ&s=10"
            m.contains("f35 pro") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQgkX56ALlnB-TYbTwrvXCa8X5J7hfFt4TnJFO3uWAtWQ&s"
            m.contains("f35") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSE-zry0ozAdkLNMDYQEk9258w63KFakH75UBDHxTepQA&s"
            m.contains("k14 plus") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0CZBKrbqdySZ6a4jtViaAZ1OcSDk86H9OLD3TOiXDrQ&s=10"

            m.contains("16 pro plus") || m.contains("16 pro+") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRp2RGdcKpUGXs6afD7he5FvLwqUGLW6xdblGQdnvBFww&s=10"
            m.contains("16 pro") && b.contains("realme") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR_50o-cB8_ZTTPu1UbMAqQCKSaEpvsyUgataZnzr1JUA&s=10"
            b.contains("realme") && m.contains("16") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTTssNAfk5-bdWaK7urqQMxXTA9Hnj1YBeRyWk3PpwlOA&s=10"
            m.contains("p4s") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSJWtMUgp9_3RAIF_dxYtT1QkmC3nNnL4COH2Rz5AiaTg&s=10"
            m.contains("p4 power") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcT7VplYf-LvD2ukGCLB1AlniJQR9YI4dNvPGZ7mSFBtfg&s=10"

            // Motorola & POCO
            m.contains("edge 70 max") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRuJJAtdV7d9V5fNvcfwHgRHFKfcdCQ3S1vCjtNMLt58A&s"
            b.contains("motorola") && m.contains("signature") -> "https://fdn2.gsmarena.com/vv/bigpic/motorola-signature.jpg"
            m.contains("razr fold") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTBZzPTPalRZt6NfWSndll8b7h6vcsDGBLQKVxNs7M09Q&s=10"
            m.contains("edge 70 pro plus") || m.contains("edge 70 pro+") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSHN3_cWsfwZ8erlkc9O98D6B8bwrd6bf4dlHxdvdR3ow&s=10"
            m.contains("edge 70 pro") -> "https://fdn2.gsmarena.com/vv/bigpic/motorola-edge-70-pro-.jpg"
            m.contains("edge 70 fusion") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSqGBUltiHsCzK42m9BIPkoseQIQ0l4Zus_p5MBW6JamQ&s=10"
            m.contains("x8 pro max") -> "https://cdn.etoren.com/upload/images/0.16552400_1773799331_xiaomi-poco-x8-pro-5g-dual-sim-256gb-white-8gb-ram-global-version.png"
            m.contains("x8 pro") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSA-g_rSERVjI6PLwoFjP5NiDRfFiK_0WG0WwC6m9RfAA&s=10"
            m.contains("x8 power") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTm3la8KsNKUrEHondoayq0mwB0JVMySS3mW9ZNv6kyCQ&s"

            // Nothing & Asus
            m.contains("4a pro") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSHf6kaOygAuj3IxT8f4bbOSuyerYql2XwgbJqo5plSDw&s=10"
            m.contains("4a") && b.contains("nothing") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcT4UwZkHOWfRS7A196nrTSKENRzv4fVMjU_WNJ-x01Q3w&s=10"
            m.contains("4b") && b.contains("nothing") -> "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQj5kPMFHoVzv9wKwUV8DcjZM1hdFydl3l9egjdT8MdTg&s=10"
            m.contains("rog 9") || m.contains("rog") -> "https://images.unsplash.com/photo-1542751110-97427bbecf20?w=800&auto=format&fit=crop"

            // Tablets
            m.contains("ipad pro 13") -> "https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?w=800&auto=format&fit=crop"
            m.contains("ipad air 11") -> "https://images.unsplash.com/photo-1561154464-82e9adf32764?w=800&auto=format&fit=crop"
            m.contains("ipad mini 7") -> "https://images.unsplash.com/photo-1585790050230-5dd28404ccb9?w=800&auto=format&fit=crop"
            m.contains("tab s10 ultra") -> "https://images.unsplash.com/photo-1527698266440-12104e498b76?w=800&auto=format&fit=crop"
            m.contains("tab s10+") || m.contains("tab s10 plus") -> "https://images.unsplash.com/photo-1546054454-aa26e2b734c7?w=800&auto=format&fit=crop"
            m.contains("tab s9 fe") -> "https://images.unsplash.com/photo-1589739900243-4b52cd9b104e?w=800&auto=format&fit=crop"
            m.contains("pad 7 pro") -> "https://images.unsplash.com/photo-1569683795645-b62e50fbf103?w=800&auto=format&fit=crop"
            m.contains("pad 6") -> "https://images.unsplash.com/photo-1587033411391-5d9e51cce126?w=800&auto=format&fit=crop"
            m.contains("redmi pad pro") -> "https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=800&auto=format&fit=crop"
            m.contains("oneplus pad 2") -> "https://images.unsplash.com/photo-1542744094-3a31f272c490?w=800&auto=format&fit=crop"
            m.contains("oneplus pad go") -> "https://images.unsplash.com/photo-1542744173-8e7e53415bb0?w=800&auto=format&fit=crop"
            m.contains("oneplus pad pro") -> "https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=800&auto=format&fit=crop"
            m.contains("tab p12 pro") -> "https://images.unsplash.com/photo-1588872657578-7efd1f1555ed?w=800&auto=format&fit=crop"
            m.contains("legion tab") -> "https://images.unsplash.com/photo-1544717305-2782549b5136?w=800&auto=format&fit=crop"
            m.contains("tab m11") -> "https://images.unsplash.com/photo-1507238691740-187a5b1d37b8?w=800&auto=format&fit=crop"

            // Laptops
            m.contains("macbook pro 16") -> "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=800&auto=format&fit=crop"
            m.contains("macbook air 15") -> "https://images.unsplash.com/photo-1611186871348-b1ce696e52c9?w=800&auto=format&fit=crop"
            m.contains("xps 16") -> "https://images.unsplash.com/photo-1593642632823-8f785ba67e45?w=800&auto=format&fit=crop"
            m.contains("alienware m18") -> "https://images.unsplash.com/photo-1603302576837-37561b2e2302?w=800&auto=format&fit=crop"
            m.contains("thinkpad x1") -> "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=800&auto=format&fit=crop"
            m.contains("legion pro 7i") -> "https://images.unsplash.com/photo-1602080858428-57174f9431cf?w=800&auto=format&fit=crop"
            m.contains("spectre x360") -> "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=800&auto=format&fit=crop"
            m.contains("omen transcend") -> "https://images.unsplash.com/photo-1525547719571-a2d4ac8945e2?w=800&auto=format&fit=crop"
            m.contains("zephyrus g16") -> "https://images.unsplash.com/photo-1587614382346-4ec70e388b28?w=800&auto=format&fit=crop"
            m.contains("zenbook duo") -> "https://images.unsplash.com/photo-1537498425277-c283d32ef9db?w=800&auto=format&fit=crop"

            else -> getServerImageUrl(brand, model)
        }
    }

    fun getServerImageFileName(brand: String, model: String = ""): String {
        val s = (brand + " " + model).lowercase()
        return when {
            // --- SMARTPHONES FILENAME MAPPINGS ---
            // Realme
            s.contains("16 pro+") || s.contains("16 pro plus") -> "phone_realme_16_pro_plus_5g.png"
            s.contains("16 pro") -> "phone_realme_16_pro_5g.png"
            s.contains("16t") -> "phone_realme_16t_5g.png"
            s.contains("16x") -> "phone_realme_16x_5g.png"
            s.contains("realme 16") -> "phone_realme_16_5g.png"
            s.contains("p4s") -> "phone_realme_p4s_5g.png"

            // Nothing Phone
            s.contains("4a pro") -> "phone_nothing_4a_pro.png"
            s.contains("4a") -> "phone_nothing_4a.png"
            s.contains("4b") -> "phone_nothing_4b.png"

            // iQOO 15 / Z11
            s.contains("iqoo 15r") || s.contains("15r") -> "phone_iqoo_15r.png"
            s.contains("iqoo 15") -> "phone_iqoo_15.png"
            s.contains("z11") -> "phone_iqoo_z11_5g.png"

            // Infinix
            s.contains("gt 50") -> "phone_infinix_gt_50_pro_5g.png"
            s.contains("pininfarina") -> "phone_infinix_note_60_pro_pininfarina.png"
            s.contains("note 60") -> "phone_infinix_note_60_pro_5g.png"

            // Motorola 70 & Razr Fold
            (s.contains("motorola") || s.contains("moto")) && s.contains("signature") -> "phone_motorola_signature.png"
            s.contains("edge 70 fusion") -> "phone_motorola_edge_70_fusion.png"
            s.contains("edge 70 pro+") || s.contains("edge 70 pro plus") -> "phone_motorola_edge_70_pro_plus.png"
            s.contains("edge 70 pro") -> "phone_motorola_edge_70_pro.png"
            s.contains("edge 70 max") -> "phone_motorola_edge_70_max.png"
            s.contains("razr fold") -> "phone_motorola_razr_fold.png"

            // Specific Apple iPhone models
            s.contains("16 pro max") -> "phone_iphone16_promax.png"
            s.contains("16 pro") -> "phone_iphone16_pro.png"
            s.contains("16 plus") -> "phone_iphone16_plus.png"
            s.contains("16") && (s.contains("iphone") || s.contains("apple")) -> "phone_iphone16.png"
            s.contains("15 pro") -> "phone_iphone15_pro.png"
            s.contains("15") && (s.contains("iphone") || s.contains("apple")) -> "phone_iphone15.png"
            s.contains("se 4") || s.contains("se") -> "phone_iphone_se4.png"
            s.contains("iphone") || s.contains("apple") -> "phone_apple.png"

            // Foldable & Flip form factors
            s.contains("fold") || s.contains("open") || s.contains("apex") -> "phone_foldable.png"
            s.contains("razr 50 ultra") -> "phone_moto_razr50u.png"
            s.contains("razr 50") || s.contains("razr") -> "phone_moto_razr50.png"

            // POCO Lineup
            s.contains("f6 pro") || s.contains("poco f6 pro") -> "phone_poco_f6pro.png"
            s.contains("f6") || s.contains("poco f6") -> "phone_poco_f6.png"
            s.contains("x6 pro") || s.contains("poco x6 pro") -> "phone_poco_x6pro.png"
            s.contains("m6 pro") || s.contains("poco m6 pro") -> "phone_poco_m6pro.png"
            s.contains("poco") -> "phone_poco_f6pro.png"

            // Vivo & iQOO Lineup
            s.contains("x200t") -> "phone_vivo_x200t.png"
            s.contains("x300 ultra") -> "phone_vivo_x300_ultra.png"
            s.contains("x300 fe") || s.contains("x300") -> "phone_vivo_x300_fe.png"
            s.contains("x fold6") || s.contains("fold6") -> "phone_vivo_x_fold6.png"
            s.contains("v70 elite") -> "phone_vivo_v70_elite.png"
            s.contains("v70 fe") -> "phone_vivo_v70_fe.png"
            s.contains("v70") -> "phone_vivo_v70.png"
            s.contains("v80") -> "phone_vivo_v80.png"
            s.contains("s2 fe") -> "phone_vivo_s2_fe.png"
            s.contains("s2") -> "phone_vivo_s2.png"
            s.contains("t5 pro") -> "phone_vivo_t5_pro_5g.png"
            s.contains("t5") -> "phone_vivo_t5.png"
            s.contains("x200 pro") -> "phone_vivo_x200pro.png"
            s.contains("x200") -> "phone_vivo_x200.png"
            s.contains("v40 pro") -> "phone_vivo_v40pro.png"
            s.contains("v40") -> "phone_vivo_v40.png"
            s.contains("x100 pro") || s.contains("x100") -> "phone_vivo_x100pro.png"
            s.contains("t3 ultra") || s.contains("t3") -> "phone_vivo_t3ultra.png"
            s.contains("v30 pro") || s.contains("v30") -> "phone_vivo_v30pro.png"
            s.contains("y200") -> "phone_vivo_y200.png"
            s.contains("vivo") -> "phone_vivo_x200pro.png"
            s.contains("iqoo 13") || (s.contains("13") && s.contains("iqoo")) -> "phone_iqoo_13.png"
            s.contains("iqoo 15r") || s.contains("15r") -> "phone_iqoo_15r.png"
            s.contains("iqoo 15") -> "phone_iqoo_15.png"
            s.contains("neo 10") || s.contains("neo10") -> "phone_iqoo_neo10.png"
            s.contains("neo 9") || s.contains("neo9") -> "phone_iqoo_neo9pro.png"
            s.contains("z9 turbo") -> "phone_iqoo_z9turbo.png"
            s.contains("z11") -> "phone_iqoo_z11_5g.png"
            s.contains("iqoo") || s.contains("neo") -> "phone_iqoo.png"

            // Oppo Lineup
            s.contains("reno15 pro mini") || s.contains("reno 15 pro mini") -> "phone_oppo_reno15_pro_mini_5g.png"
            s.contains("reno15 pro") || s.contains("reno 15 pro") -> "phone_oppo_reno15_pro_5g.png"
            s.contains("reno15c") || s.contains("reno 15c") -> "phone_oppo_reno15c_5g.png"
            s.contains("reno15") || s.contains("reno 15") -> "phone_oppo_reno15_5g.png"
            s.contains("find x9 ultra") || s.contains("find x9u") -> "phone_oppo_find_x9_ultra.png"
            s.contains("find x9s") || s.contains("find x9") -> "phone_oppo_find_x9s.png"
            s.contains("reno16c") || s.contains("reno 16c") -> "phone_oppo_reno16c_5g.png"
            s.contains("reno16") || s.contains("reno 16") -> "phone_oppo_reno16_5g.png"
            s.contains("f33 pro") -> "phone_oppo_f33_pro_5g.png"
            s.contains("f33") -> "phone_oppo_f33_5g.png"
            s.contains("a6 pro") -> "phone_oppo_a6_pro_5g.png"
            s.contains("reno 13") -> "phone_oppo_reno13pro.png"
            s.contains("reno 12") -> "phone_oppo_reno12pro.png"
            s.contains("find x8 pro") -> "phone_oppo_findx8_pro.png"
            s.contains("find x8") -> "phone_oppo_findx8.png"
            s.contains("n3 flip") || s.contains("find n3") || (s.contains("oppo") && s.contains("flip")) -> "phone_oppo_findn3flip.png"
            s.contains("oppo") || s.contains("reno") || s.contains("find") -> "phone_oppo_findx8_pro.png"

            // Realme Lineup
            s.contains("gt 7 pro") || s.contains("gt7") -> "phone_realme_gt7p.png"
            s.contains("gt 6t") -> "phone_realme_gt6t.png"
            s.contains("gt 6") -> "phone_realme_gt6.png"
            (s.contains("realme") && (s.contains("14 pro+") || s.contains("14 pro plus"))) -> "phone_realme_14proplus.png"
            s.contains("realme") || s.contains("gt") -> "phone_realme_gt7p.png"

            // Motorola Edge & Razr
            s.contains("edge 50 ultra") -> "phone_moto_edge50u.png"
            s.contains("edge 50 pro") -> "phone_moto_edge50p.png"
            s.contains("edge 50") || s.contains("edge") -> "phone_moto_edge50u.png"
            s.contains("moto") || s.contains("motorola") -> "phone_moto_edge50u.png"

            // Nothing Lineup
            s.contains("phone (2)") || (s.contains("phone 2") && s.contains("nothing")) -> "phone_nothing_2.png"
            s.contains("phone (1)") || (s.contains("phone 1") && s.contains("nothing")) -> "phone_nothing_1.png"
            s.contains("2a plus") || s.contains("(2a) plus") -> "phone_nothing_2a_plus.png"
            s.contains("2a") || s.contains("(2a)") -> "phone_nothing_2a.png"
            s.contains("4a pro") -> "phone_nothing_4a_pro.png"
            s.contains("4a") -> "phone_nothing_4a.png"
            s.contains("4b") -> "phone_nothing_4b.png"
            s.contains("nothing") || s.contains("cmf") -> "phone_nothing.png"

            // Asus ROG Lineup
            s.contains("rog 9 pro") || s.contains("rog phone 9 pro") -> "phone_rog_9pro.png"
            s.contains("rog 8 pro") || s.contains("rog phone 8 pro") -> "phone_rog_8pro.png"
            s.contains("rog 8") || s.contains("rog phone 8") -> "phone_rog_8.png"
            s.contains("rog 7") || s.contains("rog phone 7") -> "phone_rog_7u.png"
            s.contains("rog") || s.contains("asus") -> "phone_rog.png"

            // Infinix Lineup
            s.contains("gt 50") -> "phone_infinix_gt_50_pro_5g.png"
            s.contains("pininfarina") -> "phone_infinix_note_60_pro_pininfarina.png"
            s.contains("note 60") -> "phone_infinix_note_60_pro_5g.png"
            s.contains("infinix") -> "phone_infinix_gt_50_pro_5g.png"

            // Tecno Lineup
            s.contains("phantom v fold2") || s.contains("v fold2") -> "phone_tecno_phantom_v_fold2.png"
            s.contains("phantom v flip2") || s.contains("v flip2") -> "phone_tecno_phantom_v_flip2.png"
            s.contains("phantom v fold") -> "phone_tecno_phantom_v_fold.png"
            s.contains("phantom x2 pro") || s.contains("x2 pro") -> "phone_tecno_phantom_x2_pro.png"
            s.contains("camon 30 premier") -> "phone_tecno_camon_30_premier.png"
            s.contains("camon 30 pro") -> "phone_tecno_camon_30_pro.png"
            s.contains("camon 30") -> "phone_tecno_camon_30.png"
            s.contains("camon 20 pro") || s.contains("camon 20") -> "phone_tecno_camon_20_pro.png"
            s.contains("pova 6 pro") -> "phone_tecno_pova_6_pro.png"
            s.contains("pova 6 neo") -> "phone_tecno_pova_6_neo.png"
            s.contains("pova 5 pro") || s.contains("pova 5") -> "phone_tecno_pova_5_pro.png"
            s.contains("spark 20 pro+") || s.contains("spark 20 pro plus") -> "phone_tecno_spark_20_pro_plus.png"
            s.contains("spark 20") -> "phone_tecno_spark_20.png"
            s.contains("pop 8") -> "phone_tecno_pop_8.png"
            s.contains("tecno") -> "phone_tecno.png"

            // Lava Lineup
            s.contains("agni 3") -> "phone_lava_agni_3.png"
            s.contains("agni 2") -> "phone_lava_agni_2.png"
            s.contains("blaze curve") -> "phone_lava_blaze_curve.png"
            s.contains("storm") -> "phone_lava_storm_5g.png"
            s.contains("yuva") -> "phone_lava_yuva_5g.png"
            s.contains("lava") -> "phone_lava.png"

            else -> "phone_placeholder.png"
        }
    }

    private val directBrandUrlRules: List<Pair<(String) -> Boolean, String>> = listOf(
        { s: String -> s.contains("z fold 8 ultra") || s.contains("z fold8 ultra") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTJ6iD6aiGK07o8HJcU05nC_QYEX7x1quRYzghK_cmYrA&s=10",
        { s: String -> s.contains("z fold 8") || s.contains("z fold8") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSskAZXMiwLx6p5-ODXPjhJEbMipBg9I_W6VqlYVv2o5g&s",
        { s: String -> s.contains("z flip 8") || s.contains("z flip8") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTnV1jlNFu20vOKrjT42J5gi2LflIX_UnYFwBycM5KuBA&s=10",
        { s: String -> s.contains("s26 ultra") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10",
        { s: String -> s.contains("s26+") || s.contains("s26 plus") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcS9Vt9gxzF1X6mPCP5LyqkNZbDQjdmGyj7Ma5RXcaB8zA&s=10",
        { s: String -> s.contains("s26 fe") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQIfadiMHZEPpV5abDkltCyCLkC9BnFGjD4GNAJ5Wr25A&s",
        { s: String -> s.contains("s26") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTrJls9T5vjdLUQ3QYH5JLZfHNRQuluQ9_I7cPBm6020g&s=10",
        { s: String -> s.contains("a57") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRUStk81uOXkeI0SsXwrjibfQ5bJoMtGqsHKjSW_j-Few&s=10",
        { s: String -> s.contains("a55") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQPd_8A2pKk1TQmureKV9YnN8OLOYkXS0cmZVeVI58GtA&s=10",
        { s: String -> s.contains("samsung") || s.contains("galaxy") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10",

        { s: String -> s.contains("11 pro fold") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0RrQvV_R_t1vKGLMqEgdD0-ppr72O-RXqXSGvO3bNwA&s",
        { s: String -> s.contains("11 pro xl") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10",
        { s: String -> s.contains("11 pro") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQS94ss5ZmNEBMUMEAEu4kjGI3z4l6V7ZjmdvCSpT257w&s",
        { s: String -> s.contains("pixel 11") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTlcaaYqBPgwD8fzvI33exZjVq3fdkXg097WZ393SO9ig&s",
        { s: String -> s.contains("pixel 10a") || s.contains("10a") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQCfVaHLG0Ggi2RQXvjZDKtctnLCzCkZ5p5kAzbr3qumw&s=10",
        { s: String -> s.contains("pixel") || s.contains("google") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10",

        { s: String -> s.contains("nord ce 6") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoFHU_RXnnp1LSV4PcZDYesckpx0xCaehb1Tb2iXYM4Q&s",
        { s: String -> s.contains("nord 6") || s.contains("oneplus") || s.contains("one plus") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10",

        { s: String -> s.contains("17 ultra") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcToVo3xMA4X0KSrN3-ZeJQ7aJrUNds-CQO-xA8VBFLU4Q&s=10",
        { s: String -> s.contains("17 ai") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTFhLiauPZ84ioSzZM5Ayy1oHMhFNSlmSXL7D86eUU76g&s",
        { s: String -> s.contains("17t") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTiRaDF2tVeo4rNCVqHvpSMaJbl08sgygCzSvoEwyerow&s=10",
        { s: String -> s.contains("turbo 5") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRXv9IK4GzWGIZXP-5wmSGVvorhercHXuBSWNo2cctOYA&s=10",
        { s: String -> s.contains("note 15 pro") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRorZj3LsITM7kxxl9Mz8kg1hA7U84IlOIYaBie6hz9aQ&s",
        { s: String -> s.contains("note 17 pro") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSrvDi8zhwQO0WlsAgVfSUIo8rYxcTV4qaj-wv-WzBFRg&s=10",
        { s: String -> s.contains("xiaomi") || s.contains("xiomi") || s.contains("redmi") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcToVo3xMA4X0KSrN3-ZeJQ7aJrUNds-CQO-xA8VBFLU4Q&s=10",

        // Oppo (11)
        { s: String -> s.contains("find x10 pro max") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRa57Vs8V4m2Lc6wu7zW--YEyTkxs6tQpFHu_PVhdrtWA&s=10",
        { s: String -> s.contains("find x9 ultra") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTAaEL3mCKYHeMMCZq4Z6LjXbhZ2kNU8vpWUmDDK5YH1g&s=10",
        { s: String -> s.contains("find x10") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSIe9psX67QNbY6m1WB1GIKRcjh9KTBKNWIHlLRQmN2JQ&s=10",
        { s: String -> s.contains("find x9s") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRkAqqJVq0xlDqMz49WeZxo_DAJu09nIwgsI5mXkCf-4g&s=10",
        { s: String -> s.contains("reno 15 pro") || s.contains("reno15 pro") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTqa073_q4KvKdFxw087qgRyuul8jLCD-nTmsOd9DS1Gw&s=10",
        { s: String -> s.contains("reno 16 c") || s.contains("reno 16c") || s.contains("reno16c") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUt6LDIhhqxON7klqynfP-g55sQ4RXliqzWOmC5Gvq_w&s=10",
        { s: String -> s.contains("reno 16") || s.contains("reno16") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR_X77NIuotAY63Obwqc1JGUCIk3DGpfxD9SR0elqoXcA&s=10",
        { s: String -> s.contains("reno 15") || s.contains("reno15") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR3H2PbSoagR7q0WdzODT67AhaWle4F9ZztVBErgdUwbQ&s=10",
        { s: String -> s.contains("oppo") && s.contains("f35 pro") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQgkX56ALlnB-TYbTwrvXCa8X5J7hfFt4TnJFO3uWAtWQ&s",
        { s: String -> s.contains("oppo") && s.contains("f35") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSE-zry0ozAdkLNMDYQEk9258w63KFakH75UBDHxTepQA&s",
        { s: String -> s.contains("oppo") && s.contains("k14 plus") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0CZBKrbqdySZ6a4jtViaAZ1OcSDk86H9OLD3TOiXDrQ&s=10",
        { s: String -> s.contains("oppo") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRa57Vs8V4m2Lc6wu7zW--YEyTkxs6tQpFHu_PVhdrtWA&s=10",

        // Vivo (7)
        { s: String -> s.contains("vivo") && s.contains("x300 ultra") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQWau1p1Gx15fk89z91l8a_lqhsZTpvNNrWTIGtiX8p7Q&s=10",
        { s: String -> s.contains("vivo") && s.contains("x300 fe") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQUgU3N0g6LUjXpH4nAWZiyL6KG3BI1jiglv2f88Y7WbA&s=10",
        { s: String -> s.contains("vivo") && s.contains("v80") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ8Ai0j_Q4Q_m1R24wblKl56jX8ktk_gsLUpTSQxpgVew&s=10",
        { s: String -> s.contains("vivo") && s.contains("v70 elite") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR-KBw8PCzkCrQAefocbVFNm7o3hkfSEKsWuTfitGRVyQ&s",
        { s: String -> s.contains("vivo") && s.contains("v70 fe") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTd_9k1eazK0GD63EYO_DZJcmVYZ-UQG5VemiiP_n-FaQ&s=10",
        { s: String -> s.contains("vivo") && s.contains("t5 pro") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSEst15yBAgQqeQwq_MHdnSgmpreFUsS0rwgaaEdD8dzw&s=10",
        { s: String -> s.contains("vivo") && s.contains("t5") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTGigbASbQQDtrizOUGP9-8joyOZbbmreEL4vPenNxUlQ&s=10",
        { s: String -> s.contains("vivo") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQWau1p1Gx15fk89z91l8a_lqhsZTpvNNrWTIGtiX8p7Q&s=10",

        // Realme (5)
        { s: String -> s.contains("realme") && (s.contains("16 pro plus") || s.contains("16 pro+")) } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRp2RGdcKpUGXs6afD7he5FvLwqUGLW6xdblGQdnvBFww&s=10",
        { s: String -> s.contains("realme") && s.contains("16 pro") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR_50o-cB8_ZTTPu1UbMAqQCKSaEpvsyUgataZnzr1JUA&s=10",
        { s: String -> s.contains("realme") && s.contains("16") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTTssNAfk5-bdWaK7urqQMxXTA9Hnj1YBeRyWk3PpwlOA&s=10",
        { s: String -> s.contains("realme") && s.contains("p4s") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSJWtMUgp9_3RAIF_dxYtT1QkmC3nNnL4COH2Rz5AiaTg&s=10",
        { s: String -> s.contains("realme") && s.contains("p4 power") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcT7VplYf-LvD2ukGCLB1AlniJQR9YI4dNvPGZ7mSFBtfg&s=10",
        { s: String -> s.contains("realme") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR_50o-cB8_ZTTPu1UbMAqQCKSaEpvsyUgataZnzr1JUA&s=10",

        // Nothing (3)
        { s: String -> s.contains("nothing") && s.contains("4a pro") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSHf6kaOygAuj3IxT8f4bbOSuyerYql2XwgbJqo5plSDw&s=10",
        { s: String -> s.contains("nothing") && s.contains("4a") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcT4UwZkHOWfRS7A196nrTSKENRzv4fVMjU_WNJ-x01Q3w&s=10",
        { s: String -> s.contains("nothing") && s.contains("4b") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQj5kPMFHoVzv9wKwUV8DcjZM1hdFydl3l9egjdT8MdTg&s=10",
        { s: String -> s.contains("nothing") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSHf6kaOygAuj3IxT8f4bbOSuyerYql2XwgbJqo5plSDw&s=10",

        // Motorola (6)
        { s: String -> (s.contains("motorola") || s.contains("moto")) && s.contains("edge 70 max") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRuJJAtdV7d9V5fNvcfwHgRHFKfcdCQ3S1vCjtNMLt58A&s",
        { s: String -> (s.contains("motorola") || s.contains("moto")) && s.contains("signature") } to "https://fdn2.gsmarena.com/vv/bigpic/motorola-signature.jpg",
        { s: String -> (s.contains("motorola") || s.contains("moto")) && s.contains("razr fold") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTBZzPTPalRZt6NfWSndll8b7h6vcsDGBLQKVxNs7M09Q&s=10",
        { s: String -> (s.contains("motorola") || s.contains("moto")) && (s.contains("edge 70 pro plus") || s.contains("edge 70 pro+")) } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSHN3_cWsfwZ8erlkc9O98D6B8bwrd6bf4dlHxdvdR3ow&s=10",
        { s: String -> (s.contains("motorola") || s.contains("moto")) && s.contains("edge 70 pro") } to "https://fdn2.gsmarena.com/vv/bigpic/motorola-edge-70-pro-.jpg",
        { s: String -> (s.contains("motorola") || s.contains("moto")) && s.contains("edge 70 fusion") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSqGBUltiHsCzK42m9BIPkoseQIQ0l4Zus_p5MBW6JamQ&s=10",
        { s: String -> s.contains("motorola") || s.contains("moto") } to "https://fdn2.gsmarena.com/vv/bigpic/motorola-signature.jpg",

        // iQOO (2)
        { s: String -> s.contains("iqoo") && s.contains("15r") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQT8ZxdAQMjMYMW32ThlHJFTkXNm3hzWAgnLVvNO9ZNiw&s=10",
        { s: String -> s.contains("iqoo") && s.contains("z11") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRS2FvObnxcmu0UWQ_53_ZheXMUYORlO5eLi8Wc0OpDGQ&s=10",
        { s: String -> s.contains("iqoo") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQT8ZxdAQMjMYMW32ThlHJFTkXNm3hzWAgnLVvNO9ZNiw&s=10",

        // POCO (3)
        { s: String -> s.contains("poco") && s.contains("x8 pro max") } to "https://cdn.etoren.com/upload/images/0.16552400_1773799331_xiaomi-poco-x8-pro-5g-dual-sim-256gb-white-8gb-ram-global-version.png",
        { s: String -> s.contains("poco") && s.contains("x8 pro") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSA-g_rSERVjI6PLwoFjP5NiDRfFiK_0WG0WwC6m9RfAA&s=10",
        { s: String -> s.contains("poco") && s.contains("x8 power") } to "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTm3la8KsNKUrEHondoayq0mwB0JVMySS3mW9ZNv6kyCQ&s",
        { s: String -> s.contains("poco") } to "https://cdn.etoren.com/upload/images/0.16552400_1773799331_xiaomi-poco-x8-pro-5g-dual-sim-256gb-white-8gb-ram-global-version.png"
    )

    private fun getDirectBrandUrl(brand: String, model: String): String? {
        val s = "$brand $model".lowercase().trim()
        for ((matcher, url) in directBrandUrlRules) {
            if (matcher(s)) return url
        }
        return null
    }

    fun getServerImageUrl(brand: String, model: String = ""): String {
        val dynamic = getDynamicImageUrl(brand, model)
        if (!dynamic.isNullOrBlank()) {
            return com.phonerental.app.util.ImageUrlResolver.resolve(dynamic)
        }
        val direct = getDirectBrandUrl(brand, model)
        if (!direct.isNullOrBlank()) {
            return direct
        }
        val fileName = getServerImageFileName(brand, model)
        return com.phonerental.app.util.ImageUrlResolver.resolve("/images/phones/$fileName")
    }

    fun getLocalDrawableRes(brand: String, model: String = ""): Int {
        val s = (brand + " " + model).lowercase()
        return when {
            // Apple iPhones
            s.contains("16 pro max") -> R.drawable.phone_iphone16_promax
            s.contains("16 pro") -> R.drawable.phone_iphone16_pro
            s.contains("16 plus") -> R.drawable.phone_iphone16_plus
            s.contains("iphone 16") || s.contains("apple 16") -> R.drawable.phone_iphone16
            s.contains("15 pro") -> R.drawable.phone_iphone15_pro
            s.contains("iphone 15") || s.contains("apple 15") -> R.drawable.phone_iphone15
            s.contains("se 4") || s.contains("se4") -> R.drawable.phone_iphone_se4

            // Other Brands
            s.contains("apple") || s.contains("iphone") -> R.drawable.phone_apple
            s.contains("nothing") -> R.drawable.phone_nothing
            s.contains("vivo") -> R.drawable.phone_vivo
            s.contains("oppo") -> R.drawable.phone_oppo
            s.contains("realme") -> R.drawable.phone_realme
            s.contains("motorola") || s.contains("moto") -> R.drawable.phone_motorola
            s.contains("iqoo") -> R.drawable.phone_iqoo
            s.contains("poco") -> R.drawable.phone_poco
            s.contains("tecno") -> R.drawable.phone_tecno
            s.contains("infinix") -> R.drawable.phone_infinix
            s.contains("lava") -> R.drawable.phone_lava
            s.contains("asus") || s.contains("rog") -> R.drawable.phone_rog
            else -> R.drawable.phone_placeholder
        }
    }

    private fun lookupDrawableId(context: android.content.Context, name: String): Int {
        if (name.isBlank()) return 0
        return drawableIdCache.getOrPut(name) {
            try {
                context.resources.getIdentifier(name, "drawable", context.packageName)
            } catch (_: Throwable) {
                0
            }
        }
    }

    fun getLocalDrawableForModel(context: android.content.Context, brand: String, model: String = ""): Int {
        if (getDirectBrandUrl(brand, model) != null) return R.drawable.phone_placeholder
        val fileName = getServerImageFileName(brand, model).removeSuffix(".png")
        val resId = lookupDrawableId(context, fileName)
        if (resId != 0) return resId
        return getLocalDrawableRes(brand, model)
    }

    fun getDrawableForPath(context: android.content.Context, pathOrUrl: String): Int {
        val clean = pathOrUrl.substringAfterLast("/").substringBefore("?").removeSuffix(".png")
        if (clean.isNotBlank()) {
            val resId = lookupDrawableId(context, clean)
            if (resId != 0) return resId
        }
        return R.drawable.phone_placeholder
    }

    /**
     * Resolves the fastest crisp image source for a catalog card or selector:
     * 1. Uses a custom/admin URL (e.g. encrypted-tbn, /uploads/, HTTPS CDN) cleanly sized for cards.
     * 2. Uses the bundled APK drawable (0 ms) whenever the path refers to a bundled /images/phones/ PNG
     *    that exists locally in res/drawable, avoiding slow or failing server PNG round-trips.
     */
    fun resolveCardImageSource(
        context: android.content.Context,
        brand: String,
        modelName: String,
        modelImageUrl: String? = null
    ): Any {
        val dynamicUrl = getDynamicImageUrl(brand, modelName)
        val raw = dynamicUrl?.takeIf { it.isNotBlank() }
            ?: modelImageUrl?.takeIf { it.isNotBlank() }

        if (raw != null) {
            val resolved = com.phonerental.app.util.ImageUrlResolver.resolve(raw)
            if (resolved.contains("/images/phones/")) {
                val bundledRes = getDrawableForPath(context, resolved)
                if (bundledRes != 0 && bundledRes != R.drawable.phone_placeholder) {
                    return bundledRes
                }
                val direct = getDirectBrandUrl(brand, modelName)
                if (!direct.isNullOrBlank()) return direct
            }
            if (resolved.contains("unsplash.com")) {
                return com.phonerental.app.util.ImageUrlResolver.toCardUrl(resolved)
            }
            if (!resolved.contains("googleusercontent") || resolved.contains("encrypted-tbn")) {
                return resolved
            }
        }

        val direct = getDirectBrandUrl(brand, modelName)
        if (!direct.isNullOrBlank()) return direct

        val localRes = getLocalDrawableForModel(context, brand, modelName)
        if (localRes != 0 && localRes != R.drawable.phone_placeholder) {
            return localRes
        }
        return getServerImageUrl(brand, modelName)
    }

    fun prefetchCatalogImages(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: return
        Thread {
            try {
                val loader = ctx.imageLoader
                val urls = linkedSetOf<String>()
                for ((_, u) in directBrandUrlRules) {
                    if (u.startsWith("http")) urls.add(u)
                }
                for (item in dynamicBrandPhones) {
                    val u = com.phonerental.app.util.ImageUrlResolver.toCardUrl(item.imageUrl)
                    if (u.startsWith("http") && !u.contains("/images/phones/")) {
                        urls.add(u)
                        if (urls.size >= 60) break
                    }
                }
                for (d in devices.take(30)) {
                    val u = com.phonerental.app.util.ImageUrlResolver.toCardUrl(d.imageUrl)
                    if (u.startsWith("http") && !u.contains("/images/phones/")) {
                        urls.add(u)
                        if (urls.size >= 75) break
                    }
                }
                for (targetUrl in urls) {
                    if (prefetchedUrls.add(targetUrl)) {
                        val req = ImageRequest.Builder(ctx)
                            .data(targetUrl)
                            .size(420, 420)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .allowRgb565(true)
                            .build()
                        loader.enqueue(req)
                    }
                }
            } catch (_: Throwable) {}
        }.start()
    }

    fun normalizeKey(text: String): String {
        return text.replace("+", "plus").lowercase().replace(Regex("[^a-z0-9]"), "")
    }

    var catalogVersion by mutableIntStateOf(0)
        internal set

    private fun triggerCatalogVersionIncrement() {
        try {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                catalogVersion++
            }
        } catch (_: Exception) {
            catalogVersion++
        }
    }

    private val dynamicImages = ConcurrentHashMap<String, String>()
    private val dynamicCatalogSpecs = ConcurrentHashMap<String, PhoneModelSpecConfig>()
    private val dynamicPhoneModels = ConcurrentHashMap<String, PhoneModelDto>()
    val dynamicBrandPhones = java.util.concurrent.CopyOnWriteArrayList<DynamicBrandPhoneItem>()
    private var isCatalogFetching = false

    private fun parseStringList(arr: org.json.JSONArray?, str: String?): List<String> {
        val result = mutableListOf<String>()
        if (arr != null && arr.length() > 0) {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "").trim()
                if (item.isNotBlank()) result.add(item)
            }
        }
        if (result.isEmpty() && !str.isNullOrBlank()) {
            val tokens = str.split(Regex("[,/|]+")).map { it.trim() }.filter { it.isNotBlank() }
            result.addAll(tokens)
        }
        return result
    }

    fun registerDynamicImage(brand: String, model: String, displayName: String = "", id: String = "", imageUrl: String) {
        if (imageUrl.isBlank()) return
        val resolved = com.phonerental.app.util.ImageUrlResolver.resolve(imageUrl)
        val b = brand.trim()
        val m = model.trim()
        val mNoBrand = m.replace(Regex("(?i)^${Regex.escape(b)}\\s*"), "").trim()
        val mNoGen = mNoBrand.replace(Regex("(?i)\\b(5g|4g|lte)\\b"), "").trim()

        val keys = mutableSetOf<String>()
        keys.add(normalizeKey("${b}_${m}"))
        keys.add(normalizeKey(m))
        keys.add(normalizeKey("$b $m"))
        if (displayName.isNotBlank()) keys.add(normalizeKey(displayName))
        if (mNoBrand.isNotBlank()) {
            keys.add(normalizeKey(mNoBrand))
            keys.add(normalizeKey("${b}_${mNoBrand}"))
            keys.add(normalizeKey("$b $mNoBrand"))
        }
        if (mNoGen.isNotBlank()) {
            keys.add(normalizeKey(mNoGen))
            keys.add(normalizeKey("${b}_${mNoGen}"))
            keys.add(normalizeKey("$b $mNoGen"))
        }
        if (!m.contains("5g", ignoreCase = true)) {
            keys.add(normalizeKey("$m 5g"))
            keys.add(normalizeKey("${b}_$m 5g"))
            keys.add(normalizeKey("$b $m 5g"))
            if (mNoBrand.isNotBlank()) {
                keys.add(normalizeKey("$mNoBrand 5g"))
                keys.add(normalizeKey("${b}_$mNoBrand 5g"))
            }
        }
        if (id.isNotBlank()) {
            keys.add(id.lowercase().trim())
            keys.add(normalizeKey(id))
        }

        for (k in keys) {
            if (k.isNotBlank()) dynamicImages[k] = resolved
        }

        // Also update matching items in `devices`
        devices = devices.map { d ->
            val dk1 = normalizeKey("${d.brand}_${d.model}")
            val dk2 = normalizeKey(d.model)
            val dClean = normalizeKey(d.model.replace(Regex("(?i)\\b(5g|4g|lte)\\b"), "").trim())
            val dTitle = normalizeKey(d.title)
            val mClean = normalizeKey(mNoGen.ifBlank { mNoBrand })
            if (dk1 in keys || dk2 in keys || (mClean.isNotBlank() && dClean == mClean) || (id.isNotBlank() && d.id.equals(id, ignoreCase = true))) {
                d.copy(imageUrl = resolved, galleryPhotos = listOf(resolved))
            } else {
                d
            }
        }
    }

    private fun registerDynamicSpecs(
        brand: String,
        model: String,
        displayName: String,
        id: String,
        specsConfig: PhoneModelSpecConfig
    ) {
        val b = brand.trim()
        val m = model.trim()
        val mNoBrand = m.replace(Regex("(?i)^${Regex.escape(b)}\\s*"), "").trim()
        val mNoGen = mNoBrand.replace(Regex("(?i)\\b(5g|4g|lte)\\b"), "").trim()

        val keys = mutableSetOf<String>()
        keys.add(normalizeKey("${b}_${m}"))
        keys.add(normalizeKey(m))
        keys.add(normalizeKey("$b $m"))
        if (displayName.isNotBlank()) keys.add(normalizeKey(displayName))
        if (mNoBrand.isNotBlank()) {
            keys.add(normalizeKey(mNoBrand))
            keys.add(normalizeKey("${b}_${mNoBrand}"))
            keys.add(normalizeKey("$b $mNoBrand"))
        }
        if (mNoGen.isNotBlank()) {
            keys.add(normalizeKey(mNoGen))
            keys.add(normalizeKey("${b}_${mNoGen}"))
            keys.add(normalizeKey("$b $mNoGen"))
        }
        if (!m.contains("5g", ignoreCase = true)) {
            keys.add(normalizeKey("$m 5g"))
            keys.add(normalizeKey("${b}_$m 5g"))
            keys.add(normalizeKey("$b $m 5g"))
            if (mNoBrand.isNotBlank()) {
                keys.add(normalizeKey("$mNoBrand 5g"))
                keys.add(normalizeKey("${b}_$mNoBrand 5g"))
            }
        }
        if (id.isNotBlank()) {
            keys.add(id.lowercase().trim())
            keys.add(normalizeKey(id))
        }

        keys.add("${b.lowercase()}_${m.lowercase()}")
        keys.add(m.lowercase())
        if (mNoBrand.isNotBlank()) {
            keys.add("${b.lowercase()}_${mNoBrand.lowercase()}")
            keys.add(mNoBrand.lowercase())
        }

        for (k in keys) {
            if (k.isNotBlank()) {
                dynamicCatalogSpecs[k] = specsConfig
            }
        }
    }

    fun getDynamicImageUrl(brand: String, model: String = ""): String? {
        val b = brand.trim()
        val m = model.trim()
        if (b.isBlank() && m.isBlank()) return null
        val mNoBrand = m.replace(Regex("(?i)^${Regex.escape(b)}\\s*"), "").trim()
        val mNoGen = mNoBrand.replace(Regex("(?i)\\b(5g|4g|lte)\\b"), "").trim()

        val candidates = listOf(
            normalizeKey("${b}_${m}"),
            normalizeKey(m),
            normalizeKey("$b $m"),
            normalizeKey(mNoBrand),
            normalizeKey("${b}_${mNoBrand}"),
            normalizeKey("$b $mNoBrand"),
            normalizeKey(mNoGen),
            normalizeKey("${b}_${mNoGen}"),
            normalizeKey("$b $mNoGen")
        )

        for (k in candidates) {
            dynamicImages[k]?.let { return it }
        }

        val mClean = normalizeKey(mNoGen.ifBlank { mNoBrand })
        if (mClean.isNotBlank()) {
            dynamicImages[mClean]?.let { return it }
        }
        return null
    }

    fun loadCatalogInBackground(force: Boolean = false) {
        val now = System.currentTimeMillis()
        val cooldownMs = if (force) 8_000L else 120_000L
        if (lastSuccessfulFetchMs > 0L && (now - lastSuccessfulFetchMs) < cooldownMs) return
        if (!fetchingLock.compareAndSet(false, true)) return
        isCatalogFetching = true
        Thread {
            try {
                val client = catalogHttpClient ?: OkHttpClient.Builder()
                    .connectTimeout(8, TimeUnit.SECONDS)
                    .readTimeout(12, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true)
                    .build().also { catalogHttpClient = it }

                val serverBase = com.phonerental.app.util.ImageUrlResolver.getServerBaseUrl().removeSuffix("/")
                val endpoints = listOf(
                    "$serverBase/api/v1/catalog/phones?limit=500",
                    "https://project-01-phone.onrender.com/api/v1/catalog/phones?limit=500"
                ).distinct()

                var loaded = false
                for (targetUrl in endpoints) {
                    if (loaded) break
                    try {
                        val req = Request.Builder()
                            .url(targetUrl)
                            .header("Accept", "application/json")
                            .header("User-Agent", "PhoneRent-Android-App")
                            .get()
                            .build()
                        client.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                val jsonText = resp.body?.string().orEmpty()
                                if (jsonText.isNotBlank()) {
                                    parseAndApplyCatalogJson(jsonText, persistCache = true)
                                    lastSuccessfulFetchMs = System.currentTimeMillis()
                                    loaded = true
                                    try {
                                        android.util.Log.d("DemoCatalog", "Loaded dynamic catalog from $targetUrl (models: ${dynamicBrandPhones.size})")
                                    } catch (_: Throwable) {}
                                }
                            }
                        }
                    } catch (e: Exception) {
                        try {
                            android.util.Log.w("DemoCatalog", "Failed fetching catalog from $targetUrl: ${e.message}")
                        } catch (_: Throwable) {}
                    }
                }
            } catch (e: Exception) {
                try {
                    android.util.Log.e("DemoCatalog", "Catalog background loader error: ${e.message}")
                } catch (_: Throwable) {}
            } finally {
                isCatalogFetching = false
                fetchingLock.set(false)
            }
        }.start()
    }

    fun parseAndApplyCatalogJson(jsonText: String, persistCache: Boolean = true) {
        if (persistCache) {
            try {
                appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    ?.edit()
                    ?.putString(KEY_CATALOG_JSON, jsonText)
                    ?.apply()
            } catch (_: Throwable) {}
        }
        try {
            val jsonArray = org.json.JSONArray(jsonText)
            val newBrandPhones = mutableListOf<DynamicBrandPhoneItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.optString("id", "")
                val brand = obj.optString("brand", "").trim()
                val model = obj.optString("model", "").trim()
                val displayName = obj.optString("display_name", "$brand $model").trim()

                var rawImage = obj.optString("imageUrl", "").ifBlank {
                    obj.optString("image_url", "")
                }
                if (rawImage.isBlank() && obj.has("images")) {
                    val imgs = obj.optJSONArray("images")
                    if (imgs != null && imgs.length() > 0) {
                        rawImage = imgs.optString(0, "")
                    }
                }
                val specsObj = obj.optJSONObject("specs")
                if (rawImage.isBlank() && specsObj != null) {
                    rawImage = specsObj.optString("imageUrl", "").ifBlank {
                        specsObj.optString("image_url", "")
                    }
                }

                if (rawImage.isNotBlank()) {
                    registerDynamicImage(brand, model, displayName, id, rawImage)
                }

                // Specs: RAM, Storage, Color options
                val ramList = parseStringList(
                    obj.optJSONArray("ramOptions") ?: specsObj?.optJSONArray("ramOptions") ?: obj.optJSONArray("ram"),
                    obj.optString("ramOptions").ifBlank { specsObj?.optString("ramOptions") ?: specsObj?.optString("ram") ?: obj.optString("ram") }
                )
                val storageList = parseStringList(
                    obj.optJSONArray("storageOptions") ?: specsObj?.optJSONArray("storageOptions") ?: obj.optJSONArray("storage"),
                    obj.optString("storageOptions").ifBlank { specsObj?.optString("storageOptions") ?: specsObj?.optString("storage") ?: obj.optString("storage") }
                )
                val colorList = parseStringList(
                    obj.optJSONArray("colorOptions") ?: specsObj?.optJSONArray("colorOptions") ?: obj.optJSONArray("colors"),
                    obj.optString("colorOptions").ifBlank { specsObj?.optString("colorOptions") ?: specsObj?.optString("colors") ?: obj.optString("colors") }
                )

                val dailyRent = (if (obj.has("basePricePerDay")) obj.optDouble("basePricePerDay") else 0.0).takeIf { it > 0 }
                    ?: (if (obj.has("base_price_per_day")) obj.optDouble("base_price_per_day") else 0.0).takeIf { it > 0 }
                    ?: (if (obj.has("dailyRent")) obj.optDouble("dailyRent") else 0.0).takeIf { it > 0 }
                    ?: (if (obj.has("daily_rent")) obj.optDouble("daily_rent") else 0.0).takeIf { it > 0 }
                    ?: specsObj?.optDouble("basePricePerDay", 0.0)?.takeIf { it > 0 }
                    ?: specsObj?.optDouble("base_price_per_day", 0.0)?.takeIf { it > 0 }
                    ?: specsObj?.optDouble("dailyRent", 0.0)?.takeIf { it > 0 }
                    ?: specsObj?.optDouble("daily_rent", 0.0)?.takeIf { it > 0 }
                    ?: 99.0

                val monthlyRent = (if (obj.has("baseMonthlyRent")) obj.optDouble("baseMonthlyRent") else 0.0).takeIf { it > 0 }
                    ?: (if (obj.has("base_monthly_rent")) obj.optDouble("base_monthly_rent") else 0.0).takeIf { it > 0 }
                    ?: (if (obj.has("monthlyRent")) obj.optDouble("monthlyRent") else 0.0).takeIf { it > 0 }
                    ?: (if (obj.has("monthly_rent")) obj.optDouble("monthly_rent") else 0.0).takeIf { it > 0 }
                    ?: specsObj?.optDouble("baseMonthlyRent", 0.0)?.takeIf { it > 0 }
                    ?: specsObj?.optDouble("base_monthly_rent", 0.0)?.takeIf { it > 0 }
                    ?: specsObj?.optDouble("monthlyRent", 0.0)?.takeIf { it > 0 }
                    ?: specsObj?.optDouble("monthly_rent", 0.0)?.takeIf { it > 0 }
                    ?: (dailyRent * 30.0)

                val securityDeposit = (if (obj.has("securityDeposit")) obj.optDouble("securityDeposit") else 0.0).takeIf { it > 0 }
                    ?: (if (obj.has("security_deposit")) obj.optDouble("security_deposit") else 0.0).takeIf { it > 0 }
                    ?: (if (obj.has("deposit")) obj.optDouble("deposit") else 0.0).takeIf { it > 0 }
                    ?: specsObj?.optDouble("securityDeposit", 0.0)?.takeIf { it > 0 }
                    ?: specsObj?.optDouble("security_deposit", 0.0)?.takeIf { it > 0 }
                    ?: specsObj?.optDouble("deposit", 0.0)?.takeIf { it > 0 }
                    ?: (dailyRent * 60.0)

                val specsConfig = PhoneModelSpecConfig(
                    ramOptions = if (ramList.isNotEmpty()) ramList else listOf("8 GB", "12 GB"),
                    storageOptions = if (storageList.isNotEmpty()) storageList else listOf("128 GB", "256 GB"),
                    colorOptions = if (colorList.isNotEmpty()) colorList else listOf("Default Color"),
                    baseMonthlyRent = monthlyRent,
                    baseDailyRent = dailyRent,
                    securityDeposit = securityDeposit
                )
                registerDynamicSpecs(brand, model, displayName, id, specsConfig)

                val resolvedImg = if (rawImage.isNotBlank()) com.phonerental.app.util.ImageUrlResolver.resolve(rawImage) else ""
                val item = DynamicBrandPhoneItem(
                    id = id,
                    brand = brand,
                    name = model,
                    imageUrl = resolvedImg,
                    imageRes = getLocalDrawableRes(brand, model),
                    monthlyRent = monthlyRent,
                    dailyRent = dailyRent,
                    deposit = securityDeposit,
                    ramOptions = specsConfig.ramOptions,
                    storageOptions = specsConfig.storageOptions,
                    colorOptions = specsConfig.colorOptions,
                    listingId = if (id.isNotBlank()) "catalog-$id" else "demo-${normalizeKey(model)}"
                )
                newBrandPhones.add(item)

                // Also update matching items in `devices`
                val mClean = normalizeKey(model.replace(Regex("(?i)\\b(5g|4g|lte)\\b"), "").trim())
                devices = devices.map { d ->
                    val dk1 = normalizeKey("${d.brand}_${d.model}")
                    val dk2 = normalizeKey(d.model)
                    val dClean = normalizeKey(d.model.replace(Regex("(?i)\\b(5g|4g|lte)\\b"), "").trim())
                    val isMatch = dk1 == normalizeKey("${brand}_${model}") ||
                            dk2 == normalizeKey(model) ||
                            (mClean.isNotBlank() && dClean == mClean) ||

                            (id.isNotBlank() && d.id.equals(id, ignoreCase = true))

                    if (isMatch) {
                        d.copy(
                            imageUrl = if (resolvedImg.isNotBlank()) resolvedImg else d.imageUrl,
                            galleryPhotos = if (resolvedImg.isNotBlank()) listOf(resolvedImg) else d.galleryPhotos,
                            rent = if (monthlyRent > 0) monthlyRent else d.rent,
                            deposit = if (securityDeposit > 0) securityDeposit else d.deposit,
                            color = colorList.firstOrNull() ?: d.color
                        )
                    } else {
                        d
                    }
                }
            }
            if (newBrandPhones.isNotEmpty()) {
                dynamicBrandPhones.clear()
                dynamicBrandPhones.addAll(newBrandPhones)

                val existingDeviceKeys = devices.map { normalizeKey("${it.brand}_${it.model}") }.toSet()
                val newDemoDevices = mutableListOf<DemoDevice>()
                for (item in newBrandPhones) {
                    val key = normalizeKey("${item.brand}_${item.name}")
                    if (key !in existingDeviceKeys) {
                        newDemoDevices.add(
                            DemoDevice(
                                id = if (item.id.isNotBlank()) item.id else "catalog-${normalizeKey(item.name)}",
                                title = "${item.name} • ${item.storageOptions.firstOrNull() ?: "128 GB"}",
                                brand = item.brand,
                                model = item.name,
                                color = item.colorOptions.firstOrNull() ?: "Default Color",
                                condition = "Flagship Standard • Master Catalog",
                                lender = "Official Partner",
                                rating = "4.9",
                                rentalsCount = "10 rentals",
                                distance = "Available Online",
                                rent = item.monthlyRent,
                                originalRent = item.monthlyRent * 1.3,
                                discount = "30% Auto-Discount",
                                deposit = item.deposit,
                                audit = "AUDIT #${item.id.take(8).uppercase()}",
                                imageUrl = item.imageUrl.ifBlank { getServerImageUrl(item.brand, item.name) },
                                galleryPhotos = listOf(item.imageUrl.ifBlank { getServerImageUrl(item.brand, item.name) }),
                                launchYear = 2026
                            )
                        )
                    }
                }
                if (newDemoDevices.isNotEmpty()) {
                    devices = devices + newDemoDevices
                }
            }
            prefetchCatalogImages(appContext)
            triggerCatalogVersionIncrement()
        } catch (_: Exception) {}
    }

    fun updateDynamicCatalogFromApi(models: List<PhoneModelDto>) {
        val newBrandPhones = mutableListOf<DynamicBrandPhoneItem>()
        models.forEach { dto ->
            val brand = dto.brand.trim()
            val model = dto.model.trim()
            val displayName = dto.display_name?.trim() ?: "$brand $model"

            val rawImage = dto.imageUrl ?: dto.image_url ?: dto.images?.firstOrNull() ?: ""
            if (rawImage.isNotBlank()) {
                registerDynamicImage(brand, model, displayName, dto.id, rawImage)
            }

            val dailyRent = dto.basePricePerDay ?: 99.0
            val monthlyRent = dto.baseMonthlyRent ?: (dailyRent * 30.0)
            val deposit = dto.securityDeposit ?: (dailyRent * 60.0)

            val specsConfig = PhoneModelSpecConfig(
                ramOptions = dto.ramOptions?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: listOf("8 GB", "12 GB"),
                storageOptions = dto.storageOptions?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: listOf("128 GB", "256 GB"),
                colorOptions = dto.colorOptions?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: listOf("Default Color"),
                baseMonthlyRent = monthlyRent,
                baseDailyRent = dailyRent,
                securityDeposit = deposit
            )
            registerDynamicSpecs(brand, model, displayName, dto.id, specsConfig)
            dynamicPhoneModels[normalizeKey("${brand}_${model}")] = dto
            dynamicPhoneModels[normalizeKey(model)] = dto

            val resolvedImg = if (rawImage.isNotBlank()) com.phonerental.app.util.ImageUrlResolver.resolve(rawImage) else ""
            val item = DynamicBrandPhoneItem(
                id = dto.id,
                brand = brand,
                name = model,
                imageUrl = resolvedImg,
                imageRes = getLocalDrawableRes(brand, model),
                monthlyRent = monthlyRent,
                dailyRent = dailyRent,
                deposit = deposit,
                ramOptions = specsConfig.ramOptions,
                storageOptions = specsConfig.storageOptions,
                colorOptions = specsConfig.colorOptions,
                listingId = if (dto.id.isNotBlank()) "catalog-${dto.id}" else "demo-${normalizeKey(model)}"
            )
            newBrandPhones.add(item)

            // Also update matching items in `devices`
            val mClean = normalizeKey(model.replace(Regex("(?i)\\b(5g|4g|lte)\\b"), "").trim())
            devices = devices.map { d ->
                val dk1 = normalizeKey("${d.brand}_${d.model}")
                val dk2 = normalizeKey(d.model)
                val dClean = normalizeKey(d.model.replace(Regex("(?i)\\b(5g|4g|lte)\\b"), "").trim())
                val isMatch = dk1 == normalizeKey("${brand}_${model}") ||
                        dk2 == normalizeKey(model) ||
                        (mClean.isNotBlank() && dClean == mClean) ||
                        (mClean.length >= 3 && (dClean.contains(mClean) || mClean.contains(dClean))) ||
                        (dto.id.isNotBlank() && d.id.equals(dto.id, ignoreCase = true))

                if (isMatch) {
                    d.copy(
                        imageUrl = if (resolvedImg.isNotBlank()) resolvedImg else d.imageUrl,
                        galleryPhotos = if (resolvedImg.isNotBlank()) listOf(resolvedImg) else d.galleryPhotos,
                        rent = if (monthlyRent > 0) monthlyRent else d.rent,
                        deposit = if (deposit > 0) deposit else d.deposit,
                        color = dto.colorOptions?.firstOrNull() ?: d.color
                    )
                } else {
                    d
                }
            }
        }
        if (newBrandPhones.isNotEmpty()) {
            dynamicBrandPhones.clear()
            dynamicBrandPhones.addAll(newBrandPhones)

            val existingDeviceKeys = devices.map { normalizeKey("${it.brand}_${it.model}") }.toSet()
            val newDemoDevices = mutableListOf<DemoDevice>()
            for (item in newBrandPhones) {
                val key = normalizeKey("${item.brand}_${item.name}")
                if (key !in existingDeviceKeys) {
                    newDemoDevices.add(
                        DemoDevice(
                            id = if (item.id.isNotBlank()) item.id else "catalog-${normalizeKey(item.name)}",
                            title = "${item.name} • ${item.storageOptions.firstOrNull() ?: "128 GB"}",
                            brand = item.brand,
                            model = item.name,
                            color = item.colorOptions.firstOrNull() ?: "Default Color",
                            condition = "Flagship Standard • Master Catalog",
                            lender = "Official Partner",
                            rating = "4.9",
                            rentalsCount = "10 rentals",
                            distance = "Available Online",
                            rent = item.monthlyRent,
                            originalRent = item.monthlyRent * 1.3,
                            discount = "30% Auto-Discount",
                            deposit = item.deposit,
                            audit = "AUDIT #${item.id.take(8).uppercase()}",
                            imageUrl = item.imageUrl.ifBlank { getServerImageUrl(item.brand, item.name) },
                            galleryPhotos = listOf(item.imageUrl.ifBlank { getServerImageUrl(item.brand, item.name) }),
                            launchYear = 2026
                        )
                    )
                }
            }
            if (newDemoDevices.isNotEmpty()) {
                devices = devices + newDemoDevices
            }
        }
        prefetchCatalogImages(appContext)
        triggerCatalogVersionIncrement()
    }

    fun getBrandModels(brandQuery: String, fallbackItems: List<DynamicBrandPhoneItem> = emptyList()): List<DynamicBrandPhoneItem> {
        val bq = brandQuery.trim().lowercase()
        val fromApi = dynamicBrandPhones.filter { item ->
            val ib = item.brand.trim().lowercase()
            val iname = item.name.trim().lowercase()
            ib == bq ||
            ib.contains(bq) ||
            bq.contains(ib) ||
            (bq == "google" && (ib.contains("pixel") || iname.contains("pixel"))) ||
            (bq == "asus" && (ib.contains("rog") || iname.contains("rog"))) ||
            (bq == "iqoo" && (ib.contains("iqoo") || iname.contains("iqoo"))) ||
            (bq == "poco" && (ib.contains("poco") || iname.contains("poco"))) ||
            (bq == "xiaomi" && (ib.contains("redmi") || iname.contains("redmi") || ib.contains("xiaomi") || iname.contains("xiaomi")))
        }
        if (fromApi.isNotEmpty()) {
            return fromApi.map { item ->
                val dynImg = getDynamicImageUrl(item.brand, item.name) ?: item.imageUrl
                val specs = getPhoneSpecsForModel(item.brand, item.name)
                item.copy(
                    imageUrl = dynImg,
                    monthlyRent = if (specs.baseMonthlyRent > 0) specs.baseMonthlyRent else item.monthlyRent,
                    dailyRent = if (specs.baseDailyRent > 0) specs.baseDailyRent else item.dailyRent,
                    deposit = if (specs.securityDeposit > 0) specs.securityDeposit else item.deposit,
                    ramOptions = if (specs.ramOptions.isNotEmpty()) specs.ramOptions else item.ramOptions,
                    storageOptions = if (specs.storageOptions.isNotEmpty()) specs.storageOptions else item.storageOptions,
                    colorOptions = if (specs.colorOptions.isNotEmpty()) specs.colorOptions else item.colorOptions
                )
            }
        }
        return fallbackItems.map { item ->
            val dynImg = getDynamicImageUrl(brandQuery, item.name) ?: item.imageUrl
            val specs = getPhoneSpecsForModel(brandQuery, item.name)
            item.copy(
                imageUrl = dynImg,
                monthlyRent = if (specs.baseMonthlyRent > 0) specs.baseMonthlyRent else item.monthlyRent,
                dailyRent = if (specs.baseDailyRent > 0) specs.baseDailyRent else item.dailyRent,
                deposit = if (specs.securityDeposit > 0) specs.securityDeposit else item.deposit,
                ramOptions = if (specs.ramOptions.isNotEmpty()) specs.ramOptions else item.ramOptions,
                storageOptions = if (specs.storageOptions.isNotEmpty()) specs.storageOptions else item.storageOptions,
                colorOptions = if (specs.colorOptions.isNotEmpty()) specs.colorOptions else item.colorOptions
            )
        }
    }

    fun getPhoneSpecsForModel(brand: String, model: String): PhoneModelSpecConfig {
        val b = brand.trim()
        val m = model.trim()
        val mNoBrand = m.replace(Regex("(?i)^${Regex.escape(b)}\\s*"), "").trim()
        val mNoGen = mNoBrand.replace(Regex("(?i)\\b(5g|4g|lte)\\b"), "").trim()

        val candidates = listOf(
            normalizeKey("${b}_${m}"),
            normalizeKey(m),
            normalizeKey("$b $m"),
            normalizeKey(mNoBrand),
            normalizeKey("${b}_${mNoBrand}"),
            normalizeKey("$b $mNoBrand"),
            "${b.lowercase()}_${m.lowercase()}",
            m.lowercase(),
            "${b.lowercase()}_${mNoBrand.lowercase()}",
            mNoBrand.lowercase(),
            normalizeKey(mNoGen),
            normalizeKey("${b}_${mNoGen}"),
            normalizeKey("$b $mNoGen")
        )

        for (k in candidates) {
            dynamicCatalogSpecs[k]?.let { return it }
        }

        // Token match fallback against dynamicCatalogSpecs
        val mClean = normalizeKey(mNoGen.ifBlank { mNoBrand })
        for ((k, v) in dynamicCatalogSpecs) {
            if (k.length >= 3) {
                if (k == mClean) {
                    return v
                }
            }
        }

        // Check dynamicPhoneModels
        for ((k, dto) in dynamicPhoneModels) {
            val dtoBrand = dto.brand.trim()
            val dtoModel = dto.model.trim()
            if (dtoBrand.equals(b, ignoreCase = true) &&
                (dtoModel.equals(m, ignoreCase = true) || dtoModel.equals(mNoBrand, ignoreCase = true) || dtoModel.equals(mNoGen, ignoreCase = true) ||
                 normalizeKey(dtoModel) == mClean)) {
                return PhoneModelSpecConfig(
                    ramOptions = dto.ramOptions?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: listOf("8 GB", "12 GB"),
                    storageOptions = dto.storageOptions?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: listOf("128 GB", "256 GB"),
                    colorOptions = dto.colorOptions?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: listOf("Default Color"),
                    baseMonthlyRent = dto.baseMonthlyRent ?: ((dto.basePricePerDay ?: 99.0) * 30.0),
                    baseDailyRent = dto.basePricePerDay ?: 99.0,
                    securityDeposit = dto.securityDeposit ?: 3000.0
                )
            }
        }

        return when {
            // Tablets
            m.contains("ipad pro 13") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB", "1 TB", "2 TB"),
                colorOptions = listOf("Space Black", "Silver")
            )
            m.contains("ipad air 11") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                colorOptions = listOf("Space Grey", "Starlight", "Blue", "Purple")
            )
            m.contains("ipad mini 7") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                colorOptions = listOf("Space Grey", "Starlight", "Blue", "Purple")
            )
            m.contains("tab s10 ultra") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                colorOptions = listOf("Moonstone Gray", "Platinum Silver")
            )
            m.contains("tab s10+") || m.contains("tab s10 plus") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Moonstone Gray", "Platinum Silver")
            )
            m.contains("tab s9 fe") -> PhoneModelSpecConfig(
                ramOptions = listOf("6 GB", "8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Gray", "Mint", "Silver", "Lavender")
            )
            m.contains("pad 7 pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                colorOptions = listOf("Black", "Cyan", "Green")
            )
            m.contains("pad 6") -> PhoneModelSpecConfig(
                ramOptions = listOf("6 GB", "8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Graphite Grey", "Mist Blue")
            )
            m.contains("redmi pad pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("6 GB", "8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Graphite Gray", "Quick Silver")
            )
            m.contains("oneplus pad 2") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Nimbus Gray")
            )
            m.contains("oneplus pad go") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Twin Mint")
            )
            m.contains("oneplus pad pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Space Gray", "Khaki Green")
            )
            m.contains("tab p12 pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Storm Grey")
            )
            m.contains("legion tab") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Storm Grey")
            )
            m.contains("tab m11") -> PhoneModelSpecConfig(
                ramOptions = listOf("4 GB", "8 GB"),
                storageOptions = listOf("64 GB", "128 GB"),
                colorOptions = listOf("Seafoam Green", "Luna Grey")
            )

            // Laptops
            m.contains("macbook pro 16") -> PhoneModelSpecConfig(
                ramOptions = listOf("36 GB", "48 GB", "64 GB", "128 GB"),
                storageOptions = listOf("1 TB", "2 TB", "4 TB"),
                colorOptions = listOf("Space Black", "Silver")
            )
            m.contains("macbook air 15") -> PhoneModelSpecConfig(
                ramOptions = listOf("16 GB", "24 GB"),
                storageOptions = listOf("512 GB", "1 TB"),
                colorOptions = listOf("Midnight", "Starlight", "Space Grey", "Silver")
            )
            m.contains("xps 16") -> PhoneModelSpecConfig(
                ramOptions = listOf("32 GB", "64 GB"),
                storageOptions = listOf("1 TB", "2 TB"),
                colorOptions = listOf("Platinum Silver", "Graphite")
            )
            m.contains("alienware m18") -> PhoneModelSpecConfig(
                ramOptions = listOf("32 GB", "64 GB"),
                storageOptions = listOf("1 TB", "2 TB", "4 TB"),
                colorOptions = listOf("Dark Metallic Moon")
            )
            m.contains("thinkpad x1") -> PhoneModelSpecConfig(
                ramOptions = listOf("16 GB", "32 GB"),
                storageOptions = listOf("512 GB", "1 TB"),
                colorOptions = listOf("Eclipse Black")
            )
            m.contains("legion pro 7i") -> PhoneModelSpecConfig(
                ramOptions = listOf("32 GB"),
                storageOptions = listOf("1 TB", "2 TB"),
                colorOptions = listOf("Onyx Grey")
            )
            m.contains("spectre x360") -> PhoneModelSpecConfig(
                ramOptions = listOf("16 GB", "32 GB"),
                storageOptions = listOf("1 TB", "2 TB"),
                colorOptions = listOf("Nightfall Black", "Slate Blue")
            )
            m.contains("omen transcend") -> PhoneModelSpecConfig(
                ramOptions = listOf("16 GB", "32 GB"),
                storageOptions = listOf("1 TB"),
                colorOptions = listOf("Shadow Black", "Ceramic White")
            )
            m.contains("zephyrus g16") -> PhoneModelSpecConfig(
                ramOptions = listOf("32 GB"),
                storageOptions = listOf("1 TB", "2 TB"),
                colorOptions = listOf("Eclipse Gray", "Platinum White")
            )
            m.contains("zenbook duo") -> PhoneModelSpecConfig(
                ramOptions = listOf("32 GB"),
                storageOptions = listOf("1 TB", "2 TB"),
                colorOptions = listOf("Inkwell Gray")
            )

            // --- 48 NEW SMARTPHONES SPEC CONFIGS ---
            // Xiaomi / Redmi
            m.contains("17 ultra") -> PhoneModelSpecConfig(
                ramOptions = listOf("16 GB"),
                storageOptions = listOf("512 GB"),
                colorOptions = listOf("White")
            )
            m.contains("17t") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Violet", "Blue", "Black")
            )
            m.contains("xiaomi 17") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Black", "Blue", "Green")
            )
            m.contains("turbo 5") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Turbo White", "Nitro Blue", "Asphalt Black")
            )
            m.contains("note 15 pro+") || m.contains("note 15 pro plus") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Carbon Black", "Mirage Blue", "Coffee Mocha")
            )
            m.contains("note 15 pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Silver Ash", "Mirage Blue", "Carbon Black"),
                baseMonthlyRent = 1500.0
            )
            m.contains("note 17 pro max") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Stealth Black", "Matcha Green", "Secret Sunrise")
            )
            m.contains("note 17 pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Cloud Blue", "Purple Vibe", "Stealth Black")
            )

            // Realme
            m.contains("16 pro+") || m.contains("16 pro plus") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Master Gold", "Master Grey", "Camellia Pink", "Orchid Purple")
            )
            m.contains("16 pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Master Gold", "Pebble Grey", "Orchid Purple")
            )
            m.contains("16t") -> PhoneModelSpecConfig(
                ramOptions = listOf("6 GB", "8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Aurora Green", "Starlight Black", "Starlight Red")
            )
            m.contains("16x") -> PhoneModelSpecConfig(
                ramOptions = listOf("4 GB", "6 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Endurance Brown", "Glory White")
            )
            m.contains("realme 16") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Air White", "Air Black")
            )
            m.contains("p4s") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Electric Cyan", "Titanium Grey")
            )

            // Samsung S26 & Fold8 & A/M/F Series
            m.contains("s26 ultra") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                colorOptions = listOf("Cobalt Violet", "Black", "Sky Blue", "White", "Pink Gold", "Silver Shadow")
            )
            m.contains("s26+") || m.contains("s26 plus") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Cobalt Violet", "Black", "Pink Gold", "Silver Shadow")
            )
            m.contains("s26 fe") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Pistachio", "Blueberry", "Graphite")
            )
            m.contains("s26") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Cobalt Violet", "Black", "Sky Blue", "White", "Pink Gold", "Silver Shadow")
            )
            m.contains("fold8 ultra") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                colorOptions = listOf("Graphite", "Cream", "Violet Shadow", "Green Shadow")
            )
            m.contains("fold8") || m.contains("fold 8") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                colorOptions = listOf("Graphite", "Cream", "Lavender", "Pistachio")
            )
            m.contains("flip8") || m.contains("flip 8") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Graphite", "Cream", "Pink", "Mint")
            )
            m.contains("a57") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Awesome Navy", "Awesome Icyblue", "Awesome Lilac")
            )
            m.contains("a37") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Awesome Lavender", "Awesome Charcoal", "Awesome Graygreen")
            )
            m.contains("a27") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Black", "Light Green", "Light Pink")
            )
            m.contains("m47") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Blaze Blue", "Rogue Red")
            )
            m.contains("f70") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Alpha Black", "Aura Green")
            )

            // OnePlus Nord 6
            m.contains("nord 6") && !m.contains("ce") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Fresh Mint", "Quick Silver", "Pitch Black")
            )
            m.contains("nord ce 6") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Fresh Blue", "Pitch Black", "Lunar Pearl")
            )

            // Google Pixel 10a & 11 Series
            m.contains("pixel 10a") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Fog", "Lavender", "Obsidian", "Berry")
            )
            m.contains("11 pro fold") -> PhoneModelSpecConfig(
                ramOptions = listOf("16 GB"),
                storageOptions = listOf("512 GB"),
                colorOptions = listOf("Olive")
            )
            m.contains("11 pro xl") || m.contains("11 pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Canyon", "Fog", "Olive", "Obsidian")
            )
            m.contains("pixel 11") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Frost", "Hibiscus", "Pistachio", "Obsidian")
            )

            // Nothing Phone
            m.contains("4a pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Silver", "Black", "Pink")
            )
            m.contains("4a") -> PhoneModelSpecConfig(
                ramOptions = listOf("6 GB", "8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Black", "White", "Blue", "Pink")
            )
            m.contains("4b") -> PhoneModelSpecConfig(
                ramOptions = listOf("6 GB", "8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Blue", "White", "Black")
            )

            // iQOO 15 / Z11
            m.contains("iqoo 15r") || m.contains("15r") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Dark Knight", "Triumph Silver")
            )
            m.contains("iqoo 15") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Legend", "Alpha", "Apex")
            )
            m.contains("z11") -> PhoneModelSpecConfig(
                ramOptions = listOf("6 GB", "8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Aurora Green", "Celestial Blue")
            )

            // Infinix
            m.contains("gt 50") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Black Abyss", "Red Blaze")
            )
            m.contains("pininfarina") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Torino Black")
            )
            m.contains("note 60") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Solar Orange", "Frost Silver", "Mocha Brown", "Mist Titanium", "Deep Ocean Blue")
            )

            // Motorola 70 & Razr Fold
            m.contains("signature") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                colorOptions = listOf("Pantone Martini Olive", "Pantone Carbon")
            )
            m.contains("edge 70 fusion") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                colorOptions = listOf("Pantone Silhouette", "Country Air", "Blue Surf", "Orient Blue")
            )
            m.contains("edge 70 pro+") || m.contains("edge 70 pro plus") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Pantone Zinfandel", "Chicory Coffee", "Stormy Sea")
            )
            m.contains("edge 70 pro") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Pantone Tea", "Titan", "Lily White")
            )
            m.contains("edge 70 max") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB"),
                colorOptions = listOf("Pantone Dark Shadow", "Ice Melt", "Aqua Gray")
            )
            m.contains("razr fold") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Pantone Blackened Blue", "Lily White", "FIFA World Cup 26 Edition")
            )

            // --- APPLE IPHONE MODELS ---
            b.contains("apple") || m.contains("iphone") -> when {
                m.contains("16 pro max") || m.contains("15 pro max") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB"),
                    storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                    colorOptions = if (m.contains("16")) listOf("Desert Titanium", "Natural Titanium", "White Titanium", "Black Titanium") else listOf("Natural Titanium", "Blue Titanium", "White Titanium", "Black Titanium")
                )
                m.contains("16 pro") || m.contains("15 pro") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB"),
                    storageOptions = listOf("128 GB", "256 GB", "512 GB", "1 TB"),
                    colorOptions = if (m.contains("16")) listOf("Desert Titanium", "Natural Titanium", "White Titanium", "Black Titanium") else listOf("Natural Titanium", "Blue Titanium", "White Titanium", "Black Titanium")
                )
                m.contains("16") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB"),
                    storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                    colorOptions = listOf("Ultramarine", "Teal", "Pink", "White", "Black")
                )
                m.contains("15") -> PhoneModelSpecConfig(
                    ramOptions = listOf("6 GB"),
                    storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                    colorOptions = listOf("Pink", "Yellow", "Green", "Blue", "Black")
                )
                m.contains("se") -> PhoneModelSpecConfig(
                    ramOptions = listOf("4 GB", "6 GB"),
                    storageOptions = listOf("64 GB", "128 GB", "256 GB"),
                    colorOptions = listOf("Starlight Silver", "Midnight Black", "Product RED")
                )
                else -> PhoneModelSpecConfig(
                    ramOptions = listOf("6 GB", "8 GB"),
                    storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                    colorOptions = listOf("Space Black", "Silver", "Gold", "Deep Purple")
                )
            }

            // --- SAMSUNG GALAXY MODELS ---
            b.contains("samsung") || m.contains("galaxy") || m.contains("s25") || m.contains("s24") || m.contains("z fold") || m.contains("z flip") -> when {
                m.contains("ultra") || m.contains("s25u") || m.contains("s24u") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB", "16 GB"),
                    storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                    colorOptions = listOf("Titanium Silverblue", "Titanium Black", "Titanium Gray", "Titanium Violet")
                )
                m.contains("z fold") || m.contains("fold6") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB", "16 GB"),
                    storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                    colorOptions = listOf("Silver Shadow", "Pink", "Navy", "Crafted Black")
                )
                m.contains("z flip") || m.contains("flip6") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Yellow", "Silver Shadow", "Mint", "Blue")
                )
                m.contains("s25+") || m.contains("s24+") || m.contains("plus") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Navy Blue", "Amber Yellow", "Cobalt Violet", "Onyx Black")
                )
                m.contains("fe") || m.contains("a55") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Blue", "Graphite", "Mint", "Awesome Iceblue")
                )
                else -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                    colorOptions = listOf("Onyx Black", "Marble Gray", "Cobalt Violet", "Amber Yellow")
                )
            }

            // --- GOOGLE PIXEL MODELS ---
            b.contains("google") || m.contains("pixel") -> when {
                m.contains("xl") || m.contains("pro") -> PhoneModelSpecConfig(
                    ramOptions = listOf("16 GB"),
                    storageOptions = listOf("128 GB", "256 GB", "512 GB", "1 TB"),
                    colorOptions = listOf("Obsidian Black", "Porcelain White", "Hazel Green", "Rose Quartz")
                )
                m.contains("fold") -> PhoneModelSpecConfig(
                    ramOptions = listOf("16 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Obsidian Black", "Porcelain White")
                )
                else -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Peony", "Wintergreen", "Porcelain", "Obsidian")
                )
            }

            // --- ONEPLUS MODELS ---
            b.contains("oneplus") || m.contains("nord") -> when {
                m.contains("13r") || m.contains("12r") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB", "16 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Cool Blue", "Iron Gray", "Nebula Noir")
                )
                m.contains("13") || m.contains("12") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB", "16 GB", "24 GB"),
                    storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                    colorOptions = listOf("Midnight Ocean", "Emerald Green", "Silky Black", "Pure White")
                )
                m.contains("open") -> PhoneModelSpecConfig(
                    ramOptions = listOf("16 GB"),
                    storageOptions = listOf("512 GB", "1 TB"),
                    colorOptions = listOf("Crimson Shadow (Leather)", "Emerald Dusk")
                )
                else -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Celadon Marble", "Dark Chrome", "Mercurial Silver")
                )
            }

            // --- XIAOMI / VIVO / OPPO / REALME / MOTOROLA MODELS ---
            b.contains("xiaomi") || b.contains("redmi") || m.contains("xiaomi") || m.contains("mi") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB"),
                storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                colorOptions = listOf("Black Leather", "White Ceramic", "Olive Green", "Titanium Gray")
            )

            // --- VIVO NEW & FLAGSHIP MODELS ---
            b.contains("vivo") -> when {
                m.contains("x300 ultra") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB", "16 GB"),
                    storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                    colorOptions = listOf("Victory Green", "Titanium Black")
                )
                m.contains("x300 fe") || m.contains("x300") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Urban Olive", "Frost White")
                )
                m.contains("v80") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Sunrise Anthem", "Midnight Blue")
                )
                m.contains("v70 elite") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Sand Beige", "Obsidian Black")
                )
                m.contains("v70 fe") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Northern Lights Purple", "Ice Silver")
                )
                m.contains("t5 pro") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Glacier Blue", "Shadow Black")
                )
                m.contains("t5") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Silver Green", "Slate Black")
                )
                else -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB", "16 GB"),
                    storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                    colorOptions = listOf("Victory Green", "Obsidian Black", "Glacier Blue")
                )
            }

            // --- OPPO NEW & FLAGSHIP MODELS ---
            b.contains("oppo") -> when {
                m.contains("find x10 pro max") -> PhoneModelSpecConfig(
                    ramOptions = listOf("16 GB"),
                    storageOptions = listOf("512 GB", "1 TB"),
                    colorOptions = listOf("Obsidian Black", "Titanium Silver")
                )
                m.contains("find x9 ultra") || m.contains("find x9u") -> PhoneModelSpecConfig(
                    ramOptions = listOf("16 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Canyon Orange", "Obsidian Black")
                )
                m.contains("find x10") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB", "16 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Glacier Silver", "Graphite Black")
                )
                m.contains("find x9s") || m.contains("find x9") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Lavender Sky", "Midnight Black")
                )
                m.contains("reno 15 pro") || m.contains("reno15 pro") -> PhoneModelSpecConfig(
                    ramOptions = listOf("12 GB"),
                    storageOptions = listOf("256 GB", "512 GB"),
                    colorOptions = listOf("Cocoa Brown", "Pearl White")
                )
                m.contains("reno 16 c") || m.contains("reno 16c") || m.contains("reno16c") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Starry White", "Ice Blue")
                )
                m.contains("reno 16") || m.contains("reno16") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Stellar Purple", "Aurora Blue")
                )
                m.contains("reno 15") || m.contains("reno15") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Aurora Blue", "Moonlight Silver")
                )
                m.contains("f35 pro") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Misty Forest", "Space Black")
                )
                m.contains("f35") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Forest Green", "Graphite Gray")
                )
                m.contains("k14 plus") -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB"),
                    storageOptions = listOf("128 GB", "256 GB"),
                    colorOptions = listOf("Glacier Blue", "Obsidian Black")
                )
                else -> PhoneModelSpecConfig(
                    ramOptions = listOf("8 GB", "12 GB", "16 GB"),
                    storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                    colorOptions = listOf("Obsidian Black", "Glacier Silver", "Aurora Blue")
                )
            }

            b.contains("iqoo") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                colorOptions = listOf("Triumph Silver", "Aurora Green", "Obsidian Black")
            )

            b.contains("realme") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                colorOptions = listOf("Monet Gold", "Suede Grey", "Peacock Green", "Hyper Silver")
            )

            b.contains("motorola") || b.contains("moto") || m.contains("razr") || m.contains("edge") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB", "16 GB"),
                storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                colorOptions = listOf("Pantone Martini Olive", "Ice Melt", "Pantone Bronze Green", "Pecan Beige")
            )

            b.contains("poco") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                colorOptions = listOf("Glacier White", "POCO Yellow", "Cyber Blue", "Stealth Black")
            )

            b.contains("asus") || b.contains("rog") -> PhoneModelSpecConfig(
                ramOptions = listOf("12 GB", "16 GB", "24 GB"),
                storageOptions = listOf("256 GB", "512 GB", "1 TB"),
                colorOptions = listOf("Phantom Black", "Storm White")
            )

            b.contains("nothing") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Silver", "Blue", "Dark Slate", "White")
            )

            b.contains("infinix") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Cyber Mecha Silver", "Cyber Mecha Orange", "Cyber Mecha Blue")
            )

            b.contains("lava") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB"),
                storageOptions = listOf("128 GB", "256 GB"),
                colorOptions = listOf("Heather Glass", "Pristine Glass", "Iron Glass")
            )

            b.contains("tecno") -> PhoneModelSpecConfig(
                ramOptions = listOf("8 GB", "12 GB"),
                storageOptions = listOf("256 GB", "512 GB"),
                colorOptions = listOf("Alps Snowy White", "Hawaii Lava Black", "Icelandic Blue")
            )

            else -> PhoneModelSpecConfig(
                ramOptions = listOf("6 GB", "8 GB", "12 GB", "16 GB"),
                storageOptions = listOf("128 GB", "256 GB", "512 GB"),
                colorOptions = listOf("Midnight Black", "Natural Silver", "Ocean Blue", "Emerald Green")
            )
        }
    }

    val defaultBanners: List<BannerItem> = listOf(
        BannerItem(
            id = "banner-01",
            title = "Monsoon Mega Rental Fest",
            subtitle = "Flat ₹500 off on Flagship Apple & Samsung Rentals • Use Code: MONSOON500",
            badge = "LIMITED OFFER",
            bgColor = "navy",
            imageUrl = "/images/phones/phone_iphone16_promax.png",
            hasArrow = true,
            linkType = "custom_page",
            linkTarget = "monsoon-sale",
            isActive = true,
            sortOrder = 1
        ),
        BannerItem(
            id = "banner-02",
            title = "Zero Deposit & 100% Escrow Shield",
            subtitle = "Rent verified flagships with instant KYC & safe doorstep verification",
            badge = "VERIFIED ESCROW",
            bgColor = "green",
            imageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10",
            hasArrow = true,
            linkType = "custom_page",
            linkTarget = "zero-deposit-guarantee",
            isActive = true,
            sortOrder = 2
        ),
        BannerItem(
            id = "banner-03",
            title = "Pro Gaming & Creator Lineup",
            subtitle = "Snapdragon 8 Elite beasts starting ₹1,499/mo with zero lock-in commitment",
            badge = "NEW ARRIVAL",
            bgColor = "white",
            imageUrl = "/images/phones/phone_iqoo_13.png",
            hasArrow = true,
            linkType = "custom_page",
            linkTarget = "gaming-creators-hub",
            isActive = true,
            sortOrder = 3
        )
    )

    val defaultCustomPages: Map<String, CustomPage> = mapOf(
        "monsoon-sale" to CustomPage(
            id = "page-01",
            slug = "monsoon-sale",
            title = "Monsoon Mega Rental Fest 2026",
            subtitle = "Save up to ₹500/mo on certified Grade A+ smartphones with zero security deposit.",
            heroImageUrl = "/images/phones/phone_iphone16_promax.png",
            content = """
                # Welcome to Monsoon Mega Rental Fest
                
                Upgrade to the latest flagship without buying! Experience Apple iPhone 16 Pro Max, Samsung Galaxy S25 Ultra, and OnePlus 13 with full peace of mind.
                
                ### Exclusive Perks:
                • Instant ₹500 Discount: Applied on all 3+ month rentals with coupon code MONSOON500.
                • Zero Hidden Charges: Transparent monthly rental with no security deposit required for KYC-verified users.
                • Free Doorstep Dispatch: 24-hour delivery across Mumbai, Delhi, Bengaluru, and Pune.
                • Complimentary PhoneRent Shield: Up to ₹10,000 accidental damage coverage included on every order.
                
                ### How It Works:
                1. Choose your favorite phone from the catalog.
                2. Complete quick 2-minute Aadhaar verification.
                3. Receive your phone sealed and sanitized at your doorstep.
            """.trimIndent(),
            ctaText = "Explore Flagship Phones",
            ctaLink = "selection"
        ),
        "zero-deposit-guarantee" to CustomPage(
            id = "page-02",
            slug = "zero-deposit-guarantee",
            title = "Zero Deposit & Escrow Protection Program",
            subtitle = "How PhoneRent protects both renters and device lenders with escrow technology.",
            heroImageUrl = "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10",
            content = """
                # 100% Escrow & Zero Deposit Protection
                
                At PhoneRent, we believe accessing technology should be seamless and risk-free. Our dual-sided escrow model protects both renters and lenders.
                
                ### For Renters:
                • No Massive Upfront Cash: Rent premium devices without locking up ₹15,000+ security deposits.
                • Authenticity Guaranteed: Every device undergoes a 42-point hardware and IMEI audit before dispatch.
                • Easy Returns & Upgrades: Swap to a new model at the end of your tenure with single-tap returns.
                
                ### For Lenders:
                • Full Replacement Escrow: Your hardware collateral is backed by PhoneRent's ₹50 Lakh escrow pool.
                • Guaranteed Monthly Payouts: Automated direct bank payouts via Cashfree on the 1st of every month.
                • Transit & Thefts Covered: Complete transit tracking with OTP-verified courier handover.
            """.trimIndent(),
            ctaText = "Rent With Escrow Coverage",
            ctaLink = "selection"
        ),
        "gaming-creators-hub" to CustomPage(
            id = "page-03",
            slug = "gaming-creators-hub",
            title = "High Performance Gaming & Creator Hub",
            subtitle = "Rent top-tier esports and content creation flagships on flexible 3-6 month terms.",
            heroImageUrl = "/images/phones/phone_iqoo_13.png",
            content = """
                # High Performance Gaming & Content Hub
                
                Unleash maximum frame rates and cinema-grade cameras for streaming, esports tournaments, and 4K HDR video production.
                
                ### Featured Hardware Specs:
                • Snapdragon 8 Elite & Dimensity 9400: Record-breaking AnTuTu scores exceeding 3,000,000.
                • 144Hz - 165Hz LTPO AMOLED Panels: Ultra-low touch latency for BGMI, Call of Duty, and Genshin Impact.
                • Advanced Vapor Chambers: IceLoop liquid cooling maintaining sub-40°C under extended gaming sessions.
                • 4K 60FPS Dolby Vision: Broadcast directly to YouTube and Twitch with studio-grade micro-telephoto optics.
                
                Rent for a tournament weekend or an entire esports season!
            """.trimIndent(),
            ctaText = "View Gaming Phones",
            ctaLink = "selection"
        )
    )
}

data class BannerItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String = "",
    val bgColor: String = "navy", // "navy", "white", "green"
    val imageUrl: String = "",
    val hasArrow: Boolean = true,
    val linkType: String = "custom_page", // "custom_page", "route", "none"
    val linkTarget: String = "",
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)

data class CustomPage(
    val id: String,
    val slug: String,
    val title: String,
    val subtitle: String = "",
    val heroImageUrl: String = "",
    val content: String,
    val ctaText: String = "Explore Flagship Phones",
    val ctaLink: String = "selection",
    val isPublished: Boolean = true
)

data class PhoneModelSpecConfig(
    val ramOptions: List<String>,
    val storageOptions: List<String>,
    val colorOptions: List<String>,
    val baseMonthlyRent: Double = 0.0,
    val baseDailyRent: Double = 0.0,
    val securityDeposit: Double = 0.0
)

data class DynamicBrandPhoneItem(
    val id: String = "",
    val brand: String = "",
    val name: String = "",
    val imageUrl: String = "",
    val imageRes: Int = R.drawable.phone_placeholder,
    val monthlyRent: Double = 1899.0,
    val dailyRent: Double = 99.0,
    val deposit: Double = 3799.0,
    val ramOptions: List<String> = listOf("8 GB", "12 GB"),
    val storageOptions: List<String> = listOf("128 GB", "256 GB"),
    val colorOptions: List<String> = listOf("Default Color"),
    val listingId: String = ""
)
