package com.phonerental.app.ui.navigation

import android.net.Uri
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.ui.components.LoadingBox
import com.phonerental.app.ui.components.SessionExpiredDialog
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.phonerental.app.ui.screens.auth.LoginScreen
import com.phonerental.app.ui.screens.auth.RegisterScreen
import com.phonerental.app.ui.screens.catalog.CatalogSearchScreen
import com.phonerental.app.ui.screens.catalog.LaptopCatalogScreen
import com.phonerental.app.ui.screens.catalog.TabletCatalogScreen
import com.phonerental.app.ui.screens.chat.ChatListScreen
import com.phonerental.app.ui.screens.chat.ChatThreadScreen
import com.phonerental.app.ui.screens.support.FAQScreen
import com.phonerental.app.ui.screens.complaint.ComplaintScreen
import com.phonerental.app.ui.screens.feedback.DisputeScreen
import com.phonerental.app.ui.screens.feedback.RatingScreen
import com.phonerental.app.ui.screens.growth.GrowthScreen
import com.phonerental.app.ui.screens.contract.HandoffScreen
import com.phonerental.app.ui.screens.contract.ContractDetailScreen
import com.phonerental.app.ui.screens.contract.MyContractsScreen
import com.phonerental.app.ui.screens.contract.PhoneLendingContractScreen
import com.phonerental.app.ui.screens.dashboard.LenderDashboardScreen
import com.phonerental.app.ui.screens.dashboard.LenderPayoutsScreen
import com.phonerental.app.ui.screens.delivery.DeliveryManagementScreen
import com.phonerental.app.ui.screens.delivery.DeliverySetupScreen
import com.phonerental.app.ui.screens.listing.BoxVerificationScreen
import com.phonerental.app.ui.screens.listing.BrowseListingsScreen
import com.phonerental.app.ui.screens.listing.CreateListingScreen
import com.phonerental.app.ui.screens.listing.DeviceDetailsVariantScreen
import com.phonerental.app.ui.screens.listing.DeviceDiagnosticsMcqScreen
import com.phonerental.app.ui.screens.listing.DeviceInvoiceProofScreen
import com.phonerental.app.ui.screens.listing.IneligibleDeviceScreen
import com.phonerental.app.ui.screens.listing.ListingDetailScreen
import com.phonerental.app.ui.screens.payment.PaymentHistoryScreen
import com.phonerental.app.ui.screens.payment.PaymentMethodsScreen
import com.phonerental.app.ui.screens.profile.ProfileScreen
import com.phonerental.app.ui.screens.profile.EditProfileScreen
import com.phonerental.app.ui.screens.legal.PrivacyPolicyScreen
import com.phonerental.app.ui.screens.legal.TermsOfServiceScreen
import com.phonerental.app.ui.screens.notification.NotificationScreen
import com.phonerental.app.ui.screens.delivery.DeliveryTrackingScreen
import com.phonerental.app.viewmodel.AuthViewModel
import com.phonerental.app.ui.theme.AppMotion

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val BROWSE = "browse"
    const val CATALOG = "catalog"
    const val TABLET_CATALOG = "tablet_catalog"
    const val LAPTOP_CATALOG = "laptop_catalog"
    const val CREATE_LISTING = "create_listing"
    const val LISTING_DETAIL = "listing_detail/{listingId}"
    const val BOX_VERIFICATION = "box_verification/{listingId}"
    const val MY_CONTRACTS = "my_contracts"
    const val CONTRACT_DETAIL = "contract_detail/{contractId}"
    const val DASHBOARD = "dashboard"
    const val LENDER_PAYOUTS = "lender_payouts"
    const val PAYMENTS = "payments"
    const val PAYMENT_METHODS = "payment_methods"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "edit_profile"
    const val PHONE_LENDING_CONTRACT = "phone_lending_contract"
    const val NOTIFICATIONS = "notifications"
    const val PRIVACY_POLICY = "privacy_policy"
    const val TERMS_OF_SERVICE = "terms_of_service"
    const val FAQ = "faq"
    const val COMPLAINTS = "complaints"
    fun complaints(category: String? = null, subject: String? = null): String {
        val params = mutableListOf<String>()
        if (!category.isNullOrBlank()) params.add("category=${Uri.encode(category)}")
        if (!subject.isNullOrBlank()) params.add("subject=${Uri.encode(subject)}")
        return if (params.isEmpty()) COMPLAINTS else "$COMPLAINTS?${params.joinToString("&")}"
    }
    const val CHAT_LIST = "chat_list"
    const val CHAT_THREAD = "chat_thread/{conversationId}"
    const val CHAT_BY_CONTRACT = "chat_contract/{contractId}"
    const val RATE = "rate/{contractId}"
    const val DISPUTE = "dispute/{contractId}"
    const val HANDOFF = "handoff/{contractId}/{mode}?token={token}"
    const val GROWTH = "growth"
    const val DELIVERY_MANAGEMENT = "delivery_management"
    const val DELIVERY_TRACKING = "delivery_tracking?waybill={waybill}&model={model}&pincode={pincode}"
    const val DELIVERY_PROCESS =
        "delivery_process?brand={brand}&model={model}&ram={ram}&storage={storage}&color={color}&imei={imei}&months={months}&rent={rent}"
    const val PHONE_SELECTION = "phone_selection"
    const val APPLE_MODELS = "apple_models"
    const val SAMSUNG_MODELS = "samsung_models"
    const val VIVO_MODELS = "vivo_models"
    const val ONEPLUS_MODELS = "oneplus_models"
    const val XIAOMI_MODELS = "xiaomi_models"
    const val OPPO_MODELS = "oppo_models"
    const val REALME_MODELS = "realme_models"
    const val MOTOROLA_MODELS = "motorola_models"
    const val IQOO_MODELS = "iqoo_models"
    const val POCO_MODELS = "poco_models"
    const val INFINIX_MODELS = "infinix_models"
    const val ASUS_ROG_MODELS = "asus_rog_models"
    const val LAVA_MODELS = "lava_models"
    const val TECNO_MODELS = "tecno_models"
    const val NOTHING_MODELS = "nothing_models"
    const val GOOGLE_MODELS = "google_models"
    const val DEDICATED_PAGE = "page/{slug}"
    const val ADMIN_WEB = "admin_web"
    const val DEVICE_DETAILS = "device_details?brand={brand}&model={model}"
    const val MCQ_DIAGNOSTICS =
        "mcq_diagnostics?brand={brand}&model={model}&ram={ram}&storage={storage}&color={color}&baseRent={baseRent}"
    const val INVOICE_PROOF =
        "invoice_proof?brand={brand}&model={model}&ram={ram}&storage={storage}&color={color}&monthlyRent={monthlyRent}"
    const val INELIGIBLE_DEVICE = "ineligible_device?issues={issues}"

    fun deviceDetails(brand: String, model: String) =
        "device_details?brand=${Uri.encode(brand)}&model=${Uri.encode(model)}"

    fun mcqDiagnostics(brand: String, model: String, ram: String, storage: String, color: String, baseRent: Double) =
        "mcq_diagnostics?brand=${Uri.encode(brand)}&model=${Uri.encode(model)}&ram=${Uri.encode(ram)}&storage=${
            Uri.encode(
                storage
            )
        }&color=${Uri.encode(color)}&baseRent=$baseRent"

    fun invoiceProof(brand: String, model: String, ram: String, storage: String, color: String, monthlyRent: Double) =
        "invoice_proof?brand=${Uri.encode(brand)}&model=${Uri.encode(model)}&ram=${Uri.encode(ram)}&storage=${
            Uri.encode(
                storage
            )
        }&color=${Uri.encode(color)}&monthlyRent=$monthlyRent"

    fun ineligibleDevice(issues: String) =
        "ineligible_device?issues=${Uri.encode(issues)}"

    fun dedicatedPage(slug: String) = "page/$slug"

    fun deliveryTracking(waybill: String = "", model: String = "", pincode: String = "") =
        "delivery_tracking?waybill=${Uri.encode(waybill)}&model=${Uri.encode(model)}&pincode=${Uri.encode(pincode)}"

    fun deliveryProcess(
        brand: String,
        model: String,
        ram: String,
        storage: String,
        color: String,
        imei: String,
        months: Int,
        rent: Double
    ) = "delivery_process?brand=${Uri.encode(brand)}&model=${Uri.encode(model)}&ram=${Uri.encode(ram)}&storage=${
        Uri.encode(storage)
    }&color=${Uri.encode(color)}&imei=${Uri.encode(imei)}&months=$months&rent=$rent"

    fun listingDetail(id: String) = "listing_detail/$id"
    fun boxVerification(id: String) = "box_verification/$id"
    fun contractDetail(id: String) = "contract_detail/$id"
    fun chatThread(id: String) = "chat_thread/$id"
    fun chatForContract(id: String) = "chat_contract/$id"
    fun rateContract(id: String) = "rate/$id"
    fun disputeContract(id: String) = "dispute/$id"
    fun growth() = "growth"
    fun handoff(id: String, mode: String, token: String? = null) =
        "handoff/$id/$mode" + if (token.isNullOrBlank()) "" else "?token=${Uri.encode(token)}"
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val session by authViewModel.session.collectAsState()
    val sessionExpired by authViewModel.sessionExpired.collectAsState()
    if (session == null) {
        LoadingBox()
        return
    }

    // Lock the initial NavHost startDestination once DataStore emits so NavGraph isn't rebuilt mid-flight
    val start = remember {
        if (session?.isLoggedIn == true) Routes.BROWSE else Routes.LOGIN
    }

    var wasLoggedIn by remember { mutableStateOf(session?.isLoggedIn == true) }
    LaunchedEffect(session?.isLoggedIn) {
        val loggedIn = session?.isLoggedIn == true
        if (wasLoggedIn && !loggedIn) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
        wasLoggedIn = loggedIn
    }

    val navigateSafe: (String) -> Unit = { route ->
        try {
            if (route == Routes.LOGIN) {
                navController.navigate(Routes.LOGIN) {
                    popUpTo(0) { inclusive = true }
                }
            } else {
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
        } catch (_: Exception) {
            // Ignore invalid or duplicate navigation requests gracefully
        }
    }

    NavHost(
        navController = navController,
        startDestination = start,
        enterTransition = {
            fadeIn(tween(AppMotion.Medium)) +
                slideInHorizontally(tween(AppMotion.Medium)) { full -> full / 14 }
        },
        exitTransition = {
            fadeOut(tween(AppMotion.Short))
        },
        popEnterTransition = {
            fadeIn(tween(AppMotion.Medium))
        },
        popExitTransition = {
            fadeOut(tween(AppMotion.Short)) +
                slideOutHorizontally(tween(AppMotion.Medium)) { full -> full / 14 }
        }
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoggedIn = {
                    navController.navigate(Routes.BROWSE) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onGoRegister = { navController.navigate(Routes.REGISTER) }
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                onRegistered = {
                    navController.navigate(Routes.BROWSE) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onGoLogin = { navController.popBackStack(Routes.LOGIN, inclusive = false) }
            )
        }
        composable(Routes.BROWSE) {
            BrowseListingsScreen(
                onListingClick = { navController.navigate(Routes.listingDetail(it)) },
                onCreateListing = { navController.navigate(Routes.CREATE_LISTING) },
                onMyContracts = { navController.navigate(Routes.MY_CONTRACTS) },
                onDashboard = { navController.navigate(Routes.DASHBOARD) },
                onPayments = { navController.navigate(Routes.PAYMENTS) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onTrackDelivery = { navController.navigate(Routes.deliveryTracking()) },
                onPhoneSelection = { navController.navigate(Routes.PHONE_SELECTION) },
                onTabletClick = { navController.navigate(Routes.TABLET_CATALOG) },
                onLaptopClick = { navController.navigate(Routes.LAPTOP_CATALOG) },
                onDedicatedPageClick = { slug -> navController.navigate(Routes.dedicatedPage(slug)) },
                onBannerRouteClick = { route -> navigateSafe(route) },
                onDeviceDetailsClick = { brand, model ->
                    navigateSafe(Routes.deviceDetails(brand, model))
                },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onAppleClick = { navController.navigate(Routes.APPLE_MODELS) },
                onSamsungClick = { navController.navigate(Routes.SAMSUNG_MODELS) },
                onGoogleClick = { navController.navigate(Routes.GOOGLE_MODELS) },
                onVivoClick = { navController.navigate(Routes.VIVO_MODELS) },
                onOnePlusClick = { navController.navigate(Routes.ONEPLUS_MODELS) },
                onXiaomiClick = { navController.navigate(Routes.XIAOMI_MODELS) },
                onOppoClick = { navController.navigate(Routes.OPPO_MODELS) },
                onRealmeClick = { navController.navigate(Routes.REALME_MODELS) },
                onMotorolaClick = { navController.navigate(Routes.MOTOROLA_MODELS) },
                onIqooClick = { navController.navigate(Routes.IQOO_MODELS) },
                onPocoClick = { navController.navigate(Routes.POCO_MODELS) },
                onInfinixClick = { navController.navigate(Routes.INFINIX_MODELS) },
                onTecnoClick = { navController.navigate(Routes.TECNO_MODELS) },
                onNothingClick = { navController.navigate(Routes.NOTHING_MODELS) },
                onLavaClick = { navController.navigate(Routes.LAVA_MODELS) }
            )
        }
        composable(Routes.CATALOG) {
            CatalogSearchScreen(onModelSelected = { navController.popBackStack() })
        }
        composable(Routes.TABLET_CATALOG) {
            TabletCatalogScreen(
                onBack = { navController.popBackStack() },
                onTabletClick = { tabletId -> navController.navigate(Routes.listingDetail(tabletId)) }
            )
        }
        composable(Routes.LAPTOP_CATALOG) {
            LaptopCatalogScreen(
                onBack = { navController.popBackStack() },
                onLaptopClick = { laptopId -> navController.navigate(Routes.listingDetail(laptopId)) }
            )
        }
        composable(Routes.CREATE_LISTING) {
            CreateListingScreen(
                onCreated = { listingId -> navController.navigate(Routes.boxVerification(listingId)) },
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(
            Routes.LISTING_DETAIL,
            arguments = listOf(navArgument("listingId") { type = NavType.StringType })
        ) { entry ->
            ListingDetailScreen(
                listingId = entry.arguments?.getString("listingId") ?: "",
                onRentRequested = { contractId -> navController.navigate(Routes.contractDetail(contractId)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.BOX_VERIFICATION,
            arguments = listOf(navArgument("listingId") { type = NavType.StringType })
        ) { entry ->
            BoxVerificationScreen(
                listingId = entry.arguments?.getString("listingId") ?: "",
                onDone = { navController.popBackStack() }
            )
        }
        composable(Routes.MY_CONTRACTS) {
            MyContractsScreen(
                onContractClick = { navController.navigate(Routes.contractDetail(it)) },
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(
            Routes.CONTRACT_DETAIL,
            arguments = listOf(navArgument("contractId") { type = NavType.StringType })
        ) { entry ->
            ContractDetailScreen(
                contractId = entry.arguments?.getString("contractId") ?: "",
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.DASHBOARD) {
            LenderDashboardScreen(
                onContractClick = { navController.navigate(Routes.contractDetail(it)) },
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.LENDER_PAYOUTS) {
            LenderPayoutsScreen(
                onBack = { navController.popBackStack() },
                onContractClick = { navController.navigate(Routes.contractDetail(it)) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onNavigate = { route ->
                    if (route == Routes.LOGIN) {
                        authViewModel.logout()
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    } else {
                        navController.navigate(route)
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.PAYMENTS) {
            PaymentHistoryScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.GROWTH) {
            GrowthScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.PAYMENT_METHODS) {
            PaymentMethodsScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.EDIT_PROFILE) {
            EditProfileScreen(
                navController = navController,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.PHONE_LENDING_CONTRACT) {
            PhoneLendingContractScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.FAQ) {
            FAQScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable(
            route = "${Routes.COMPLAINTS}?category={category}&subject={subject}",
            arguments = listOf(
                navArgument("category") { type = NavType.StringType; defaultValue = ""; nullable = true },
                navArgument("subject") { type = NavType.StringType; defaultValue = ""; nullable = true }
            )
        ) { backStackEntry ->
            ComplaintScreen(
                onBack = { navController.popBackStack() },
                initialCategory = backStackEntry.arguments?.getString("category"),
                initialSubject = backStackEntry.arguments?.getString("subject")
            )
        }
        composable(Routes.COMPLAINTS) {
            ComplaintScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.PRIVACY_POLICY) {
            PrivacyPolicyScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.TERMS_OF_SERVICE) {
            TermsOfServiceScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.CHAT_LIST) {
            ChatListScreen(
                onOpenChat = { navController.navigate(Routes.chatThread(it)) },
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(
            Routes.CHAT_THREAD,
            arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
        ) { entry ->
            ChatThreadScreen(
                conversationId = entry.arguments?.getString("conversationId"),
                contractId = null,
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(
            Routes.CHAT_BY_CONTRACT,
            arguments = listOf(navArgument("contractId") { type = NavType.StringType })
        ) { entry ->
            ChatThreadScreen(
                conversationId = null,
                contractId = entry.arguments?.getString("contractId"),
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(
            Routes.RATE,
            arguments = listOf(navArgument("contractId") { type = NavType.StringType })
        ) { entry ->
            RatingScreen(
                contractId = entry.arguments?.getString("contractId") ?: "",
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(
            Routes.DISPUTE,
            arguments = listOf(navArgument("contractId") { type = NavType.StringType })
        ) { entry ->
            DisputeScreen(
                contractId = entry.arguments?.getString("contractId") ?: "",
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(
            Routes.HANDOFF,
            arguments = listOf(
                navArgument("contractId") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType },
                navArgument("token") { type = NavType.StringType; defaultValue = "" }
            )
        ) { entry ->
            HandoffScreen(
                contractId = entry.arguments?.getString("contractId") ?: "",
                initialMode = entry.arguments?.getString("mode") ?: "checkout",
                handoffToken = entry.arguments?.getString("token")?.ifBlank { null },
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.NOTIFICATIONS) {
            NotificationScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(
            route = Routes.DELIVERY_TRACKING,
            arguments = listOf(
                navArgument("waybill") { type = NavType.StringType; defaultValue = "" },
                navArgument("model") { type = NavType.StringType; defaultValue = "" },
                navArgument("pincode") { type = NavType.StringType; defaultValue = "" }
            )
        ) { entry ->
            val waybill = entry.arguments?.getString("waybill").orEmpty()
            val model = entry.arguments?.getString("model").orEmpty()
            val pincode = entry.arguments?.getString("pincode").orEmpty()
            val customerUniqueId = session?.uniqueId
            DeliveryTrackingScreen(
                waybillNumber = waybill,
                phoneModel = model,
                deliveryPincode = pincode,
                customerUniqueId = customerUniqueId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.DELIVERY_MANAGEMENT) {
            DeliveryManagementScreen(
                onBack = { navController.popBackStack() },
                onNavigateToTracking = { waybill, model, pincode ->
                    navigateSafe(Routes.deliveryTracking(waybill, model, pincode))
                }
            )
        }
        composable(Routes.PHONE_SELECTION) {
            com.phonerental.app.ui.screens.selection.SelectBrandScreen(
                onBack = { navController.popBackStack() },
                onAppleClick = { navController.navigate(Routes.APPLE_MODELS) },
                onSamsungClick = { navController.navigate(Routes.SAMSUNG_MODELS) },
                onGoogleClick = { navController.navigate(Routes.GOOGLE_MODELS) },
                onVivoClick = { navController.navigate(Routes.VIVO_MODELS) },
                onOnePlusClick = { navController.navigate(Routes.ONEPLUS_MODELS) },
                onXiaomiClick = { navController.navigate(Routes.XIAOMI_MODELS) },
                onOppoClick = { navController.navigate(Routes.OPPO_MODELS) },
                onRealmeClick = { navController.navigate(Routes.REALME_MODELS) },
                onMotorolaClick = { navController.navigate(Routes.MOTOROLA_MODELS) },
                onIqooClick = { navController.navigate(Routes.IQOO_MODELS) },
                onPocoClick = { navController.navigate(Routes.POCO_MODELS) },
                onInfinixClick = { navController.navigate(Routes.INFINIX_MODELS) },
                onAsusRogClick = { navController.navigate(Routes.ASUS_ROG_MODELS) },
                onLavaClick = { navController.navigate(Routes.LAVA_MODELS) },
                onTecnoClick = { navController.navigate(Routes.TECNO_MODELS) },
                onNothingClick = { navController.navigate(Routes.NOTHING_MODELS) },
                onListingClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.APPLE_MODELS) {
            com.phonerental.app.ui.screens.selection.AppleModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Apple", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.SAMSUNG_MODELS) {
            com.phonerental.app.ui.screens.selection.SamsungModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Samsung", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.VIVO_MODELS) {
            com.phonerental.app.ui.screens.selection.VivoModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Vivo", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.ONEPLUS_MODELS) {
            com.phonerental.app.ui.screens.selection.OnePlusModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("OnePlus", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.XIAOMI_MODELS) {
            com.phonerental.app.ui.screens.selection.XiaomiModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Xiaomi", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.OPPO_MODELS) {
            com.phonerental.app.ui.screens.selection.OppoModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Oppo", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.REALME_MODELS) {
            com.phonerental.app.ui.screens.selection.RealmeModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Realme", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.MOTOROLA_MODELS) {
            com.phonerental.app.ui.screens.selection.MotorolaModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Motorola", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.IQOO_MODELS) {
            com.phonerental.app.ui.screens.selection.IqooModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("iQOO", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.POCO_MODELS) {
            com.phonerental.app.ui.screens.selection.PocoModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Poco", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.INFINIX_MODELS) {
            com.phonerental.app.ui.screens.selection.InfinixModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Infinix", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.ASUS_ROG_MODELS) {
            com.phonerental.app.ui.screens.selection.AsusRogModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Asus", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.LAVA_MODELS) {
            com.phonerental.app.ui.screens.selection.LavaModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Lava", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.TECNO_MODELS) {
            com.phonerental.app.ui.screens.selection.TecnoModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Tecno", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.NOTHING_MODELS) {
            com.phonerental.app.ui.screens.selection.NothingModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Nothing", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.GOOGLE_MODELS) {
            com.phonerental.app.ui.screens.selection.GoogleModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { modelName ->
                    navigateSafe(Routes.deviceDetails("Google", modelName))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(
            route = Routes.DEDICATED_PAGE,
            arguments = listOf(androidx.navigation.navArgument("slug") {
                type = androidx.navigation.NavType.StringType
            })
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug").orEmpty()
            com.phonerental.app.ui.screens.page.DedicatedPageViewScreen(
                slug = slug,
                onBack = { navController.popBackStack() },
                onCtaClick = { target ->
                    when (target.lowercase().trim()) {
                        "selection" -> navController.navigate(Routes.PHONE_SELECTION)
                        "catalog" -> navController.navigate(Routes.CATALOG)
                        "apple" -> navController.navigate(Routes.APPLE_MODELS)
                        "samsung" -> navController.navigate(Routes.SAMSUNG_MODELS)
                        "google" -> navController.navigate(Routes.GOOGLE_MODELS)
                        "vivo" -> navController.navigate(Routes.VIVO_MODELS)
                        "oneplus" -> navController.navigate(Routes.ONEPLUS_MODELS)
                        "iqoo" -> navController.navigate(Routes.IQOO_MODELS)
                        else -> navController.navigate(Routes.PHONE_SELECTION)
                    }
                }
            )
        }
        composable(Routes.ADMIN_WEB) {
            com.phonerental.app.ui.screens.admin.AdminPortalScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.DEVICE_DETAILS,
            arguments = listOf(
                navArgument("brand") { type = NavType.StringType; defaultValue = "Redmi" },
                navArgument("model") { type = NavType.StringType; defaultValue = "Redmi Note 15 Pro 5G" }
            )
        ) { backStackEntry ->
            val brand = backStackEntry.arguments?.getString("brand") ?: "Redmi"
            val model = backStackEntry.arguments?.getString("model") ?: "Redmi Note 15 Pro 5G"
            DeviceDetailsVariantScreen(
                brand = brand,
                model = model,
                onBack = { navController.popBackStack() },
                onContinueToMcq = { ram, storage, color, rent ->
                    navigateSafe(Routes.mcqDiagnostics(brand, model, ram, storage, color, rent))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) }
            )
        }
        composable(
            route = Routes.MCQ_DIAGNOSTICS,
            arguments = listOf(
                navArgument("brand") { type = NavType.StringType; defaultValue = "Redmi" },
                navArgument("model") { type = NavType.StringType; defaultValue = "Redmi Note 15 Pro 5G" },
                navArgument("ram") { type = NavType.StringType; defaultValue = "8 GB" },
                navArgument("storage") { type = NavType.StringType; defaultValue = "128 GB" },
                navArgument("color") { type = NavType.StringType; defaultValue = "Silver Ash" },
                navArgument("baseRent") { type = NavType.FloatType; defaultValue = 1500f }
            )
        ) { backStackEntry ->
            val brand = backStackEntry.arguments?.getString("brand") ?: "Redmi"
            val model = backStackEntry.arguments?.getString("model") ?: "Redmi Note 15 Pro 5G"
            val ram = backStackEntry.arguments?.getString("ram") ?: "8 GB"
            val storage = backStackEntry.arguments?.getString("storage") ?: "128 GB"
            val color = backStackEntry.arguments?.getString("color") ?: "Silver Ash"
            val baseRent = backStackEntry.arguments?.getFloat("baseRent")?.toDouble() ?: 1500.0
            DeviceDiagnosticsMcqScreen(
                brand = brand,
                model = model,
                ram = ram,
                storage = storage,
                color = color,
                baseRent = baseRent,
                onBack = { navController.popBackStack() },
                onProceedToVerification = { finalRent ->
                    navigateSafe(Routes.invoiceProof(brand, model, ram, storage, color, finalRent))
                },
                onIneligibleDevice = { issues ->
                    val joined = issues.joinToString("||")
                    navigateSafe(Routes.ineligibleDevice(joined))
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) }
            )
        }
        composable(
            route = Routes.INVOICE_PROOF,
            arguments = listOf(
                navArgument("brand") { type = NavType.StringType; defaultValue = "Redmi" },
                navArgument("model") { type = NavType.StringType; defaultValue = "Redmi Note 15 Pro 5G" },
                navArgument("ram") { type = NavType.StringType; defaultValue = "8 GB" },
                navArgument("storage") { type = NavType.StringType; defaultValue = "128 GB" },
                navArgument("color") { type = NavType.StringType; defaultValue = "Silver Ash" },
                navArgument("monthlyRent") { type = NavType.FloatType; defaultValue = 1500f }
            )
        ) { backStackEntry ->
            val brand = backStackEntry.arguments?.getString("brand") ?: "Redmi"
            val model = backStackEntry.arguments?.getString("model") ?: "Redmi Note 15 Pro 5G"
            val ram = backStackEntry.arguments?.getString("ram") ?: "8 GB"
            val storage = backStackEntry.arguments?.getString("storage") ?: "128 GB"
            val color = backStackEntry.arguments?.getString("color") ?: "Silver Ash"
            val monthlyRent = backStackEntry.arguments?.getFloat("monthlyRent")?.toDouble() ?: 1500.0
            DeviceInvoiceProofScreen(
                brand = brand,
                model = model,
                ram = ram,
                storage = storage,
                color = color,
                monthlyRent = monthlyRent,
                onBack = { navController.popBackStack() },
                onConfirmLease = { imei, months, rent ->
                    navigateSafe(
                        Routes.deliveryProcess(
                            brand = brand,
                            model = model,
                            ram = ram,
                            storage = storage,
                            color = color,
                            imei = imei,
                            months = months,
                            rent = rent.toDouble()
                        )
                    )
                },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) }
            )
        }
        composable(
            route = Routes.DELIVERY_PROCESS,
            arguments = listOf(
                navArgument("brand") { type = NavType.StringType; defaultValue = "Redmi" },
                navArgument("model") { type = NavType.StringType; defaultValue = "Redmi Note 15 Pro 5G" },
                navArgument("ram") { type = NavType.StringType; defaultValue = "8 GB" },
                navArgument("storage") { type = NavType.StringType; defaultValue = "128 GB" },
                navArgument("color") { type = NavType.StringType; defaultValue = "Silver Ash" },
                navArgument("imei") { type = NavType.StringType; defaultValue = "" },
                navArgument("months") { type = NavType.IntType; defaultValue = 5 },
                navArgument("rent") { type = NavType.FloatType; defaultValue = 1500f }
            )
        ) { backStackEntry ->
            val brand = backStackEntry.arguments?.getString("brand") ?: "Redmi"
            val model = backStackEntry.arguments?.getString("model") ?: "Redmi Note 15 Pro 5G"
            val ram = backStackEntry.arguments?.getString("ram") ?: "8 GB"
            val storage = backStackEntry.arguments?.getString("storage") ?: "128 GB"
            val color = backStackEntry.arguments?.getString("color") ?: "Silver Ash"
            val imei = backStackEntry.arguments?.getString("imei") ?: ""
            val months = backStackEntry.arguments?.getInt("months") ?: 5
            val rent = backStackEntry.arguments?.getFloat("rent")?.toDouble() ?: 1500.0
            DeliverySetupScreen(
                brand = brand,
                model = model,
                ram = ram,
                storage = storage,
                color = color,
                imei = imei,
                durationMonths = months,
                monthlyRent = rent,
                onBack = { navController.popBackStack() },
                onTrackDelivery = { waybill, phoneModel, pincode, customerUniqueId ->
                    navigateSafe(Routes.deliveryTracking(waybill, phoneModel, pincode))
                },
                onGoContracts = {
                    navController.navigate(Routes.MY_CONTRACTS) {
                        popUpTo(Routes.BROWSE) { inclusive = false }
                    }
                }
            )
        }
        composable(
            route = Routes.INELIGIBLE_DEVICE,
            arguments = listOf(
                navArgument("issues") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val rawIssues = backStackEntry.arguments?.getString("issues").orEmpty()
            val list = if (rawIssues.isNotBlank()) {
                rawIssues.split("||").map { Uri.decode(it) }.filter { it.isNotBlank() }
            } else {
                com.phonerental.app.ui.screens.listing.DeviceDiagnosticsStateHolder.currentIssues
            }
            IneligibleDeviceScreen(
                issuesList = list.ifEmpty { com.phonerental.app.ui.screens.listing.DeviceDiagnosticsStateHolder.currentIssues.ifEmpty { listOf("Hardware Defects / Unapproved Condition") } },
                onRecheck = { navController.popBackStack() },
                onGoHome = {
                    navController.navigate(Routes.BROWSE) {
                        popUpTo(Routes.BROWSE) { inclusive = true }
                    }
                }
            )
        }
    }

    if (sessionExpired) {
        SessionExpiredDialog(
            onLoginClick = {
                authViewModel.consumeSessionExpired()
                navController.navigate(Routes.LOGIN) {
                    popUpTo(0) { inclusive = true }
                }
            }
        )
    }
}
