package com.phonerental.app.ui.navigation

import android.net.Uri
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
import com.phonerental.app.ui.screens.support.SupportChatScreen
import com.phonerental.app.ui.screens.feedback.DisputeScreen
import com.phonerental.app.ui.screens.feedback.RatingScreen
import com.phonerental.app.ui.screens.growth.GrowthScreen
import com.phonerental.app.ui.screens.contract.HandoffScreen
import com.phonerental.app.ui.screens.contract.ContractDetailScreen
import com.phonerental.app.ui.screens.contract.MyContractsScreen
import com.phonerental.app.ui.screens.dashboard.LenderDashboardScreen
import com.phonerental.app.ui.screens.dashboard.LenderPayoutsScreen
import com.phonerental.app.ui.screens.listing.BoxVerificationScreen
import com.phonerental.app.ui.screens.listing.BrowseListingsScreen
import com.phonerental.app.ui.screens.listing.CreateListingScreen
import com.phonerental.app.ui.screens.listing.ListingDetailScreen
import com.phonerental.app.ui.screens.payment.PaymentHistoryScreen
import com.phonerental.app.ui.screens.profile.ProfileScreen
import com.phonerental.app.ui.screens.notification.NotificationScreen
import com.phonerental.app.ui.screens.delivery.DeliveryTrackingScreen
import com.phonerental.app.viewmodel.AuthViewModel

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
    const val PROFILE = "profile"
    const val NOTIFICATIONS = "notifications"
    const val SUPPORT_CHAT = "support_chat"
    const val CHAT_LIST = "chat_list"
    const val CHAT_THREAD = "chat_thread/{conversationId}"
    const val CHAT_BY_CONTRACT = "chat_contract/{contractId}"
    const val RATE = "rate/{contractId}"
    const val DISPUTE = "dispute/{contractId}"
    const val HANDOFF = "handoff/{contractId}/{mode}?token={token}"
    const val GROWTH = "growth"
    const val DELIVERY_TRACKING = "delivery_tracking?waybill={waybill}&model={model}&pincode={pincode}"
    const val PHONE_SELECTION = "phone_selection"
    const val APPLE_MODELS = "apple_models"
    const val SAMSUNG_MODELS = "samsung_models"
    const val VIVO_MODELS = "vivo_models"
    const val ONEPLUS_MODELS = "oneplus_models"
    const val XIAOMI_MODELS = "xiaomi_models"
    const val OPPO_MODELS = "oppo_models"
    const val REALME_MODELS = "realme_models"
    const val MOTOROLA_MODELS = "motorola_models"
    const val ADMIN_WEB = "admin_web"

    fun deliveryTracking(waybill: String = "", model: String = "", pincode: String = "") =
        "delivery_tracking?waybill=${Uri.encode(waybill)}&model=${Uri.encode(model)}&pincode=${Uri.encode(pincode)}"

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

    NavHost(navController = navController, startDestination = start) {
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
                onProfile = { navController.navigate(Routes.PROFILE) }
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
        composable(Routes.SUPPORT_CHAT) {
            SupportChatScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { navigateSafe(it) }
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
            DeliveryTrackingScreen(
                waybillNumber = waybill,
                phoneModel = model,
                deliveryPincode = pincode,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.PHONE_SELECTION) {
            com.phonerental.app.ui.screens.selection.SelectBrandScreen(
                onBack = { navController.popBackStack() },
                onAppleClick = { navController.navigate(Routes.APPLE_MODELS) },
                onSamsungClick = { navController.navigate(Routes.SAMSUNG_MODELS) },
                onVivoClick = { navController.navigate(Routes.VIVO_MODELS) },
                onOnePlusClick = { navController.navigate(Routes.ONEPLUS_MODELS) },
                onXiaomiClick = { navController.navigate(Routes.XIAOMI_MODELS) },
                onOppoClick = { navController.navigate(Routes.OPPO_MODELS) },
                onRealmeClick = { navController.navigate(Routes.REALME_MODELS) },
                onMotorolaClick = { navController.navigate(Routes.MOTOROLA_MODELS) },
                onListingClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.APPLE_MODELS) {
            com.phonerental.app.ui.screens.selection.AppleModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.SAMSUNG_MODELS) {
            com.phonerental.app.ui.screens.selection.SamsungModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.VIVO_MODELS) {
            com.phonerental.app.ui.screens.selection.VivoModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.ONEPLUS_MODELS) {
            com.phonerental.app.ui.screens.selection.OnePlusModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.XIAOMI_MODELS) {
            com.phonerental.app.ui.screens.selection.XiaomiModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.OPPO_MODELS) {
            com.phonerental.app.ui.screens.selection.OppoModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.REALME_MODELS) {
            com.phonerental.app.ui.screens.selection.RealmeModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.MOTOROLA_MODELS) {
            com.phonerental.app.ui.screens.selection.MotorolaModelsScreen(
                onBack = { navController.popBackStack() },
                onModelClick = { listingId -> navigateSafe(Routes.listingDetail(listingId)) },
                onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                onProfile = { navController.navigate(Routes.PROFILE) },
                onNavigate = { navigateSafe(it) }
            )
        }
        composable(Routes.ADMIN_WEB) {
            com.phonerental.app.ui.screens.admin.AdminPortalScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
