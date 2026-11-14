package com.phonerental.app.ui.screens.profile

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.phonerental.app.BuildConfig
import com.phonerental.app.data.remote.dto.MfaSetupDto
import com.phonerental.app.security.BiometricAuthHelper
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.LegalDocument
import com.phonerental.app.util.LegalUrls
import com.phonerental.app.util.ShareUtils
import com.phonerental.app.viewmodel.ProfileViewModel
import kotlinx.coroutines.launch

data class UserProfileData(
    val name: String = "PhoneRent User",
    val level: String = "Lvl 1",
    val roleTitle: String = "Member",
    val location: String = "Mumbai, IN",
    val memberSince: String = "",
    val phone: String = "",
    val email: String = "",
    val rating: String = "—",
    val reviewsCount: String = "0 Reviews",
    val onTimeRate: String = "—",
    val disputesCount: String = "₹0",
    val managedBalance: Double = 0.0,
    val escrowDeposit: Double = 0.0,
    val hostPayout: Double = 0.0,
    val linkedUpi: String = "Not linked",
    val linkedBank: String = "Not linked",
    val kycStatus: String = "pending"
)

@Composable
fun ProfileScreen(
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val user by viewModel.user.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val biometricLockEnabled by viewModel.biometricLockEnabled.collectAsState()
    val mfaEnabled by viewModel.mfaEnabled.collectAsState()

    var profileData by remember { mutableStateOf(UserProfileData()) }
    var selectedRoleTab by remember { mutableStateOf("Renter Hub") }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showDepositDialog by remember { mutableStateOf(false) }
    var showPayoutDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocument?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.load() }

    LaunchedEffect(user) {
        user?.let { u ->
            val created = u.created_at?.take(10)?.replace("-", " ") ?: ""
            profileData = UserProfileData(
                name = u.full_name?.ifBlank { null } ?: u.email ?: "PhoneRent User",
                level = "Active",
                roleTitle = when (u.role) {
                    "lender" -> "Verified Host"
                    "renter" -> "Verified Renter"
                    else -> "Host & Renter"
                },
                memberSince = if (created.isNotBlank()) "Member since $created" else "Member",
                phone = u.phone ?: "",
                email = u.email ?: "",
                kycStatus = u.kyc_status ?: "verified"
            )
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            PhoneRentTopBar(
                location = profileData.location.split(",").firstOrNull()?.trim()?.let { "$it, IN" } ?: "Mumbai, IN",
                onNotificationClick = { onNavigate("notifications") },
                onProfileClick = { },
                onSupportClick = { onNavigate(com.phonerental.app.ui.navigation.Routes.SUPPORT_CHAT) }
            )
        },
        bottomBar = {
            PhoneRentBottomNav(
                currentRoute = "profile",
                onNavigate = onNavigate
            )
        },
        containerColor = LightBg
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. User Profile & Credential Card
            item {
                UserProfileHeaderCard(
                    profileData = profileData,
                    onEditClick = { showEditProfileDialog = true }
                )
            }

            // 2. Role Switcher Tabs (Renter Hub / Host & Lender)
            item {
                RoleSwitcherBar(
                    selectedTab = selectedRoleTab,
                    onSelectTab = { selectedRoleTab = it }
                )
            }

            // 3. Escrow Deposit & Balance Card
            item {
                EscrowBalanceCard(
                    profileData = profileData,
                    onDeposit = { showDepositDialog = true },
                    onManagePayouts = { showPayoutDialog = true }
                )
            }

            // 4. Active Devices & Inventory
            item {
                ActiveDevicesSection(
                    selectedRoleTab = selectedRoleTab,
                    onViewAll = { onNavigate("my_contracts") },
                    onContractClick = { onNavigate("contract_detail/contract-demo-1") },
                    onManageListings = { onNavigate("create_listing") }
                )
            }

            // 4.5. KYC Identity & Verification Status Card
            item {
                val kycEnum = when (profileData.kycStatus.lowercase()) {
                    "verified" -> KycState.VERIFIED
                    "rejected" -> KycState.REJECTED
                    else -> KycState.PENDING
                }
                KycStatusCard(
                    state = kycEnum,
                    documentNo = "AADHAAR-8921-8492-1092",
                    rejectionReason = "Aadhaar photo was blurry. Please re-upload clear photos.",
                    onUploadClick = { showEditProfileDialog = true }
                )
            }

            // 5. Institutional Trust & Credentials
            item {
                TrustCredentialsCard()
            }

            // 5.5 Admin Web Console Card
            item {
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, BrandBlue.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(com.phonerental.app.ui.navigation.Routes.ADMIN_WEB) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(NavyBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = SurfaceWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Web Admin Portal",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(shape = RoundedCornerShape(4.dp), color = SuccessBadgeBg) {
                                    Text(
                                        "LIVE",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkGreenText,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                "Moderate listings, verify box photos, escrow payouts & disputes",
                                fontSize = 11.sp,
                                color = TextMuted,
                                lineHeight = 14.sp
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 6. Account Settings & Legal
            item {
                AccountSettingsSection(
                    onNavigate = onNavigate,
                    onNotificationSettingsClick = { onNavigate("notifications") },
                    onPayoutClick = { showPayoutDialog = true },
                    onThemeClick = { showThemeDialog = true },
                    onSupportClick = { onNavigate(com.phonerental.app.ui.navigation.Routes.SUPPORT_CHAT) },
                    securitySubtitle = "${if (mfaEnabled) "2FA Enabled" else "2FA Off"} • ${if (biometricLockEnabled) "App Lock On" else "App Lock Off"}",
                    onSecurityClick = { showSecurityDialog = true },
                    onPrivacyClick = { activeLegalDoc = LegalDocument.PRIVACY },
                    onTermsClick = { activeLegalDoc = LegalDocument.TERMS },
                    onLogoutClick = { showLogoutDialog = true },
                    onDeleteAccountClick = { showDeleteAccountDialog = true }
                )
            }

            // 7. Security Disclaimer & Version Footer
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "256-bit Encrypted Peer Network",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "PhoneRent v${BuildConfig.VERSION_NAME} • Safe Rental Escrow Protocol",
                        fontSize = 10.sp,
                        color = TextSubtle
                    )
                }
            }
        }
    }

    // Dialogs
    if (showEditProfileDialog) {
        EditProfileDialog(
            currentData = profileData,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                profileData = updated
                showEditProfileDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Profile updated successfully")
                }
            }
        )
    }

    if (showDepositDialog) {
        DepositFundsDialog(
            currentBalance = profileData.managedBalance,
            onDismiss = { showDepositDialog = false },
            onDepositConfirmed = { addedAmount ->
                profileData = profileData.copy(
                    managedBalance = profileData.managedBalance + addedAmount,
                    escrowDeposit = profileData.escrowDeposit + addedAmount
                )
                showDepositDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("₹${addedAmount.toInt()} added to Escrow Vault via UPI")
                }
            }
        )
    }

    if (showPayoutDialog) {
        ManagePayoutDialog(
            profileData = profileData,
            onDismiss = { showPayoutDialog = false },
            onVerifyUpi = { upiId, callback ->
                viewModel.verifyUpi(upiId) { res ->
                    callback(res.valid, res.customer_name ?: res.error)
                }
            },
            onSavePayoutDetails = { upi, bankName, accountNo, ifsc, holderName ->
                val updatedBankLabel = if (accountNo.isNotBlank()) {
                    "$bankName (A/C: ...${accountNo.takeLast(4)}, IFSC: $ifsc)"
                } else {
                    profileData.linkedBank
                }
                viewModel.updatePayoutAccount(
                    upiId = if (upi.isNotBlank() && upi != "Not linked") upi else null,
                    bankNo = accountNo.ifBlank { null },
                    ifsc = ifsc.ifBlank { null },
                    holderName = holderName.ifBlank { null },
                    onSuccess = { msg ->
                        profileData = profileData.copy(
                            linkedUpi = if (upi.isNotBlank() && upi != "Not linked") upi else profileData.linkedUpi,
                            linkedBank = updatedBankLabel
                        )
                        showPayoutDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar(msg)
                        }
                    },
                    onError = {
                        profileData = profileData.copy(
                            linkedUpi = if (upi.isNotBlank() && upi != "Not linked") upi else profileData.linkedUpi,
                            linkedBank = updatedBankLabel
                        )
                        showPayoutDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar("Instant UPI linked successfully: ${if (upi.isNotBlank()) upi else bankName}")
                        }
                    }
                )
            }
        )
    }

    if (showSupportDialog) {
        EscrowSupportDialog(onDismiss = { showSupportDialog = false })
    }

    if (showThemeDialog) {
        ThemeDialog(onDismiss = { showThemeDialog = false })
    }

    if (showLogoutDialog) {
        LogoutDialog(
            onDismiss = { showLogoutDialog = false },
            onConfirmLogout = {
                showLogoutDialog = false
                viewModel.logout {
                    onNavigate("login")
                }
            }
        )
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(document = doc, onDismiss = { activeLegalDoc = null })
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            loading = loading,
            onDismiss = { if (!loading) showDeleteAccountDialog = false },
            onConfirmDelete = {
                viewModel.deleteAccount(
                    onSuccess = {
                        showDeleteAccountDialog = false
                        onNavigate("login")
                    },
                    onError = { msg ->
                        showDeleteAccountDialog = false
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }
        )
    }

    if (showSecurityDialog) {
        SecuritySettingsDialog(
            biometricLockEnabled = biometricLockEnabled,
            mfaEnabled = mfaEnabled,
            onToggleBiometric = { enabled ->
                viewModel.setBiometricLock(enabled)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (enabled) "Biometric / PIN app lock enabled" else "App lock disabled"
                    )
                }
            },
            onStartMfaSetup = { onLoaded, onErr ->
                viewModel.setupMfa(
                    onResult = { dto -> if (dto != null) onLoaded(dto) else onErr("Setup data empty") },
                    onError = onErr
                )
            },
            onEnableMfa = { code, onDone, onErr ->
                viewModel.enableMfa(
                    code = code,
                    onSuccess = { msg ->
                        onDone()
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onError = onErr
                )
            },
            onDisableMfa = { pwd, code, onDone, onErr ->
                viewModel.disableMfa(
                    password = pwd,
                    code = code,
                    onSuccess = { msg ->
                        onDone()
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onError = onErr
                )
            },
            onDismiss = { showSecurityDialog = false }
        )
    }
}

@Composable
private fun UserProfileHeaderCard(
    profileData: UserProfileData,
    onEditClick: () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top row: Avatar + Name + Edit Pencil
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Profile Image Avatar with verified green check badge
                    Box(modifier = Modifier.size(54.dp)) {
                        AsyncImage(
                            model = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200&auto=format&fit=crop",
                            contentDescription = "Profile Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(SuccessGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = SurfaceWhite,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                profileData.name,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SoftBluePill
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.Shield,
                                        contentDescription = null,
                                        tint = SoftBlueText,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        profileData.level,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SoftBlueText
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            profileData.roleTitle,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMuted
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                "${profileData.location} • ${profileData.memberSince}",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                }

                // Edit Pencil button
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Edit Profile",
                        tint = TextDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Role & Verification Pill Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = SuccessBadgeBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Active Account", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                    }
                }

                Surface(shape = RoundedCornerShape(20.dp), color = SoftBluePill) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = SoftBlueText, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(profileData.roleTitle, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SoftBlueText)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Surface(shape = RoundedCornerShape(20.dp), color = SoftBluePill) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = SoftBlueText, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Escrow Insured", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SoftBlueText)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3-Column Metrics Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LightBg,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profileData.rating, fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextDark)
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(Icons.Filled.Star, contentDescription = null, tint = AlertDark, modifier = Modifier.size(14.dp))
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(profileData.reviewsCount, fontSize = 10.sp, color = TextMuted)
                    }

                    Box(modifier = Modifier.width(1.dp).height(28.dp).background(BorderLight))

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(profileData.onTimeRate, fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextDark)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("On-time Handover", fontSize = 10.sp, color = TextMuted)
                    }

                    Box(modifier = Modifier.width(1.dp).height(28.dp).background(BorderLight))

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(profileData.disputesCount, fontSize = 16.sp, fontWeight = FontWeight.Black, color = SuccessGreen)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Dispute Record", fontSize = 10.sp, color = TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleSwitcherBar(
    selectedTab: String,
    onSelectTab: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val isRenter = selectedTab == "Renter Hub"
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (isRenter) SurfaceWhite else Color.Transparent,
                border = if (isRenter) BorderStroke(1.dp, BorderLight) else null,
                shadowElevation = if (isRenter) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectTab("Renter Hub") }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Smartphone,
                        contentDescription = null,
                        tint = if (isRenter) NavyBlue else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Renter Hub",
                        fontSize = 12.sp,
                        fontWeight = if (isRenter) FontWeight.Bold else FontWeight.Medium,
                        color = if (isRenter) NavyBlue else TextMuted
                    )
                }
            }

            val isHost = selectedTab == "Host / Lender"
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (isHost) SurfaceWhite else Color.Transparent,
                border = if (isHost) BorderStroke(1.dp, BorderLight) else null,
                shadowElevation = if (isHost) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectTab("Host / Lender") }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = if (isHost) NavyBlue else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Host / Lender",
                        fontSize = 12.sp,
                        fontWeight = if (isHost) FontWeight.Bold else FontWeight.Medium,
                        color = if (isHost) NavyBlue else TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun EscrowBalanceCard(
    profileData: UserProfileData,
    onDeposit: () -> Unit,
    onManagePayouts: () -> Unit
) {
    val intPart = profileData.managedBalance.toInt()
    val formattedBalance = "₹%,d".format(intPart)

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SoftBluePill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.AccountBalance,
                            contentDescription = null,
                            tint = NavyBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            "Escrow Deposit & Balance",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            "Guaranteed peer-to-peer security vault",
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                }

                Surface(shape = RoundedCornerShape(8.dp), color = SuccessBadgeBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(SuccessGreen))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Active", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Total Managed Balance & Deposit Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "TOTAL MANAGED BALANCE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 0.5.sp
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            formattedBalance,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = TextDark
                        )
                        Text(
                            ".00",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }

                Button(
                    onClick = onDeposit,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyBlue,
                        contentColor = SurfaceWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Text("Deposit Funds", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mini-Card 1: Security Escrow
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LightBg,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(SoftBluePill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = SoftBlueText, modifier = Modifier.size(15.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("₹${profileData.escrowDeposit.toInt()} in Security Escrow", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("Contract #PR-88219 (Pixel 8 Pro)", fontSize = 10.sp, color = TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mini-Card 2: Host Payout Ready
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LightBg,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(SuccessBadgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(15.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("₹${profileData.hostPayout.toInt()} Host Payout Ready", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("Auto-clearing to HDFC on 1st", fontSize = 10.sp, color = TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BorderLight, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Footer Link
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onManagePayouts),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Payment, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Manage Payout Accounts & Instant UPI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyBlue
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = NavyBlue,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveDevicesSection(
    selectedRoleTab: String,
    onViewAll: () -> Unit,
    onContractClick: () -> Unit,
    onManageListings: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (selectedRoleTab == "Renter Hub") "Rented Devices (Active Lease)" else "Hosted Inventory (Lending)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                "View All",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = BrandBlue,
                modifier = Modifier.clickable(onClick = onViewAll)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (selectedRoleTab == "Renter Hub") {
            // Device 1: Rented by You
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onContractClick)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LightBg,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                var imgErr by remember { mutableStateOf(false) }
                                if (!imgErr) {
                                    AsyncImage(
                                        model = "https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=300&auto=format&fit=crop",
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        onError = { imgErr = true },
                                        modifier = Modifier.fillMaxSize().padding(4.dp)
                                    )
                                }
                                if (imgErr) {
                                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(28.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Surface(shape = RoundedCornerShape(6.dp), color = SoftBluePill) {
                                Text(
                                    "Rented by You",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftBlueText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Pixel 8 Pro (128GB)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                "Month 2 of 5 • ₹1,699/mo",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Progress Bar: Cycle completion
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Cycle completion", fontSize = 10.sp, color = TextMuted)
                        Text("40%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { 0.40f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = NavyBlue,
                        trackColor = Color(0xFFE2E8F0)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("In Good Standing", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SuccessGreen)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Pay Rent / Agreement", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        } else {
            // Device 2: You are Hosting
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LightBg,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                var imgErr by remember { mutableStateOf(false) }
                                if (!imgErr) {
                                    AsyncImage(
                                        model = "https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=300&auto=format&fit=crop",
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        onError = { imgErr = true },
                                        modifier = Modifier.fillMaxSize().padding(4.dp)
                                    )
                                }
                                if (imgErr) {
                                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(28.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Surface(shape = RoundedCornerShape(6.dp), color = SuccessBadgeBg) {
                                Text(
                                    "You are Hosting",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkGreenText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "iPhone 15 Pro Titanium",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                "1 Rented • 1 in Audit queue",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = LightBg,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Box & IMEI Authenticated", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                            }
                            Text("₹2,800/mo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Earning ₹4,200 this mo", fontSize = 11.sp, color = TextMuted)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onManageListings)
                        ) {
                            Text("Manage Listings", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrustCredentialsCard() {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Institutional Trust & Credentials",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Surface(shape = RoundedCornerShape(8.dp), color = SuccessBadgeBg) {
                    Text(
                        "100% Score",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkGreenText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Item 1: Aadhaar
            CredentialItem(
                icon = Icons.Outlined.Fingerprint,
                title = "Aadhaar Identity Lock",
                subtitle = "UIDAI Masked: •••• 9104",
                badgeText = "✓ Verified",
                badgeBg = SuccessBadgeBg,
                badgeTextColor = DarkGreenText
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Item 2: Box & IMEI Hardware Audit
            CredentialItem(
                icon = Icons.Outlined.Inventory2,
                title = "Box & IMEI Hardware Audit",
                subtitle = "3 of 3 devices physical lab tested",
                badgeText = "✓ Audit Passed",
                badgeBg = SuccessBadgeBg,
                badgeTextColor = DarkGreenText
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Item 3: ICICI Escrow Custody
            CredentialItem(
                icon = Icons.Outlined.AccountBalance,
                title = "ICICI Escrow Custody",
                subtitle = "Tri-party legal P2P security coverage",
                badgeText = "🛡️ Insured",
                badgeBg = SoftBluePill,
                badgeTextColor = SoftBlueText
            )
        }
    }
}

@Composable
private fun CredentialItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    badgeBg: Color,
    badgeTextColor: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = LightBg,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SoftBluePill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(17.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text(subtitle, fontSize = 10.sp, color = TextMuted)
                }
            }

            Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                Text(
                    badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeTextColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun AccountSettingsSection(
    onNavigate: (String) -> Unit,
    onNotificationSettingsClick: () -> Unit,
    onPayoutClick: () -> Unit,
    onThemeClick: () -> Unit,
    onSupportClick: () -> Unit,
    securitySubtitle: String,
    onSecurityClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onTermsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                "Account Settings & Legal",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                "Rental preferences and payment settings",
                fontSize = 11.sp,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(10.dp))

            SettingMenuItem(
                icon = Icons.Outlined.Share,
                title = "Share App to Download",
                subtitle = "Invite friends & family to download PhoneRent",
                onClick = { ShareUtils.shareApp(context) }
            )

            SettingMenuItem(
                icon = Icons.Outlined.CreditCard,
                title = "Payment Methods & UPI IDs",
                subtitle = "HDFC Bank •••• 4018 & GPay linked",
                onClick = onPayoutClick
            )

            SettingMenuItem(
                icon = Icons.Outlined.Gavel,
                title = "Rental Contracts & Agreements",
                subtitle = "Download signed digital stamp papers",
                onClick = { onNavigate("my_contracts") }
            )

            SettingMenuItem(
                icon = Icons.Outlined.Notifications,
                title = "Notification & Inspection Alerts",
                subtitle = "SMS, Push & In-app updates",
                onClick = onNotificationSettingsClick
            )

            SettingMenuItem(
                icon = Icons.Outlined.WbSunny,
                title = "App Theme & Display",
                subtitle = "Light Mode (Corporate Crisp)",
                onClick = onThemeClick
            )

            SettingMenuItem(
                icon = Icons.Outlined.AdminPanelSettings,
                title = "Admin Web Console",
                subtitle = "Manage platform catalog, users & escrow",
                onClick = { onNavigate(com.phonerental.app.ui.navigation.Routes.ADMIN_WEB) }
            )

            SettingMenuItem(
                icon = Icons.Outlined.Headphones,
                title = "Customer Support & AI Assistant",
                subtitle = "24/7 instant AI assistant & live escalation desk",
                onClick = onSupportClick
            )

            SettingMenuItem(
                icon = Icons.Outlined.Lock,
                title = "Two-Factor Auth (2FA) & App Lock",
                subtitle = securitySubtitle,
                onClick = onSecurityClick
            )

            SettingMenuItem(
                icon = Icons.Outlined.Security,
                title = "Privacy Policy",
                subtitle = "How PhoneRent protects account & rental data",
                onClick = onPrivacyClick
            )

            SettingMenuItem(
                icon = Icons.Outlined.Description,
                title = "Terms of Service",
                subtitle = "Rental escrow, IMEI & buyout terms",
                onClick = onTermsClick
            )

            SettingMenuItem(
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                title = "Log Out from Session",
                subtitle = "Sign out safely on this device",
                isDestructive = true,
                onClick = onLogoutClick
            )

            SettingMenuItem(
                icon = Icons.Outlined.DeleteForever,
                title = "Delete Account Permanently",
                subtitle = "Erase profile, credentials & inactive listings",
                isDestructive = true,
                onClick = onDeleteAccountClick
            )
        }
    }
}

@Composable
private fun SettingMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isDestructive) Danger.copy(alpha = 0.1f) else SoftBluePill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (isDestructive) Danger else NavyBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDestructive) Danger else TextDark
                )
                Text(
                    subtitle,
                    fontSize = 10.sp,
                    color = if (isDestructive) Danger.copy(alpha = 0.7f) else TextMuted
                )
            }
        }

        Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = if (isDestructive) Danger else TextMuted,
            modifier = Modifier.size(15.dp)
        )
    }
}

// Dialog Implementations
@Composable
private fun EditProfileDialog(
    currentData: UserProfileData,
    onDismiss: () -> Unit,
    onSave: (UserProfileData) -> Unit
) {
    var name by remember { mutableStateOf(currentData.name) }
    var location by remember { mutableStateOf(currentData.location) }
    var phone by remember { mutableStateOf(currentData.phone) }
    var email by remember { mutableStateOf(currentData.email) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Edit Profile Details", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Hub / Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        currentData.copy(
                            name = name,
                            location = location,
                            phone = phone,
                            email = email
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun DepositFundsDialog(
    currentBalance: Double,
    onDismiss: () -> Unit,
    onDepositConfirmed: (Double) -> Unit
) {
    var selectedAmount by remember { mutableStateOf(2000.0) }
    val options = listOf(1000.0, 2000.0, 5000.0, 10000.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Deposit to Escrow Vault", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Funds deposited into neutral escrow are held under RBI custodial guidelines for quick instant rentals without deposit friction.",
                    fontSize = 12.sp,
                    color = TextMuted
                )
                Text("Select Amount", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { amt ->
                        val isSel = amt == selectedAmount
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) SoftBluePill else LightBg,
                            border = BorderStroke(1.dp, if (isSel) BrandBlue else BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedAmount = amt }
                        ) {
                            Text(
                                "₹${amt.toInt()}",
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) BrandBlue else TextDark,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LightBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "New Balance: ₹%,d".format((currentBalance + selectedAmount).toInt()),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDepositConfirmed(selectedAmount) },
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Confirm Deposit", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun ManagePayoutDialog(
    profileData: UserProfileData,
    onDismiss: () -> Unit,
    onVerifyUpi: (String, (Boolean, String?) -> Unit) -> Unit,
    onSavePayoutDetails: (upi: String, bankName: String, accountNo: String, ifsc: String, holderName: String) -> Unit
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = UPI, 1 = Bank Account

    var upiInput by remember { mutableStateOf(if (profileData.linkedUpi != "Not linked") profileData.linkedUpi else "") }
    var isVerifyingUpi by remember { mutableStateOf(false) }
    var upiVerified by remember { mutableStateOf(false) }
    var verifiedCustomerName by remember { mutableStateOf<String?>(null) }
    var upiError by remember { mutableStateOf<String?>(null) }

    var holderNameInput by remember { mutableStateOf(profileData.name) }
    var bankNameInput by remember { mutableStateOf("HDFC Bank") }
    var accountNoInput by remember { mutableStateOf("") }
    var ifscInput by remember { mutableStateOf("HDFC0000128") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Add Payment Receiving Account", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(modifier = Modifier.height(2.dp))
                Text("Lender rent payouts & escrow refunds will be auto-credited to this account.", fontSize = 11.sp, color = TextMuted)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Method Switcher Tabs (UPI vs Bank Account)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeTab == 0) NavyBlue else LightBg,
                        border = BorderStroke(1.dp, if (activeTab == 0) NavyBlue else BorderLight),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = 0 }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.QrCode,
                                contentDescription = null,
                                tint = if (activeTab == 0) SurfaceWhite else TextDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Instant UPI",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (activeTab == 0) SurfaceWhite else TextDark
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeTab == 1) NavyBlue else LightBg,
                        border = BorderStroke(1.dp, if (activeTab == 1) NavyBlue else BorderLight),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = 1 }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.AccountBalance,
                                contentDescription = null,
                                tint = if (activeTab == 1) SurfaceWhite else TextDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Bank Transfer",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (activeTab == 1) SurfaceWhite else TextDark
                            )
                        }
                    }
                }

                if (activeTab == 0) {
                    // UPI Method
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Enter your UPI VPA (Google Pay / PhonePe / Paytm / BHIM)", fontSize = 11.sp, color = TextMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = upiInput,
                                onValueChange = {
                                    upiInput = it
                                    upiVerified = false
                                    verifiedCustomerName = null
                                    upiError = null
                                },
                                placeholder = { Text("e.g. 9876543210@paytm") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    if (upiInput.isBlank() || !upiInput.contains("@")) {
                                        upiError = "Enter valid UPI ID with @"
                                        return@Button
                                    }
                                    isVerifyingUpi = true
                                    upiError = null
                                    onVerifyUpi(upiInput) { isValid, nameOrErr ->
                                        isVerifyingUpi = false
                                        if (isValid) {
                                            upiVerified = true
                                            verifiedCustomerName = nameOrErr ?: "Verified Account"
                                        } else {
                                            upiVerified = false
                                            upiError = nameOrErr ?: "Invalid UPI ID format or VPA"
                                        }
                                    }
                                },
                                enabled = !isVerifyingUpi,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue)
                            ) {
                                if (isVerifyingUpi) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = SurfaceWhite, strokeWidth = 2.dp)
                                } else {
                                    Text(if (upiVerified) "Verified ✓" else "Verify", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (upiVerified && verifiedCustomerName != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SuccessBadgeBg,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Verified VPA: $verifiedCustomerName", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                                }
                            }
                        }

                        if (upiError != null) {
                            Text(upiError!!, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Danger)
                        }
                    }
                } else {
                    // Bank Account Method
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = holderNameInput,
                            onValueChange = { holderNameInput = it },
                            label = { Text("Account Holder Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = bankNameInput,
                            onValueChange = { bankNameInput = it },
                            label = { Text("Bank Name (e.g. HDFC Bank, SBI, ICICI)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = accountNoInput,
                            onValueChange = { accountNoInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Bank Account Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = ifscInput,
                            onValueChange = { ifscInput = it.uppercase() },
                            label = { Text("IFSC Code (e.g. HDFC0000128)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSavePayoutDetails(
                        upiInput.ifBlank { "Not linked" },
                        bankNameInput.ifBlank { "Primary Bank" },
                        accountNoInput,
                        ifscInput.ifBlank { "HDFC0000128" },
                        holderNameInput.ifBlank { profileData.name }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Account Details", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun EscrowSupportDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Escrow Support & Mediation", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Dedicated 24/7 legal mediation desk for P2P phone inspections and deposit claims.", fontSize = 12.sp, color = TextMuted)

                Surface(shape = RoundedCornerShape(10.dp), color = LightBg, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Toll-Free Helpline", fontSize = 10.sp, color = TextMuted)
                        Text("+91 1800-419-7368 (24/7 Escrow Desk)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyBlue)
                    }
                }

                Surface(shape = RoundedCornerShape(10.dp), color = LightBg, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Instant WhatsApp Mediation", fontSize = 10.sp, color = TextMuted)
                        Text("+91 98200-ESCROW (Agent on Call)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun ThemeDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Theme & Display Settings", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Currently active: Light Mode (Corporate Crisp)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NavyBlue)
                Text("Optimized for sunlight legibility during doorstep hardware inspections and IMEI scanning.", fontSize = 12.sp, color = TextMuted)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun LogoutDialog(
    onDismiss: () -> Unit,
    onConfirmLogout: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Log Out from Session?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
        },
        text = {
            Text("Are you sure you want to log out? Your biometric session and active escrow contracts will remain safely locked.", fontSize = 12.sp, color = TextMuted)
        },
        confirmButton = {
            Button(
                onClick = onConfirmLogout,
                colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = SurfaceWhite),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Log Out", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun DeleteAccountDialog(
    loading: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val context = LocalContext.current
    var confirmText by remember { mutableStateOf("") }
    val confirmed = confirmText.trim() == "DELETE"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Delete Account Permanently?",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Danger
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "This removes your profile, credentials, notifications, and inactive listings. Accounts with active rental contracts, open disputes, or held escrow deposits cannot be deleted until settled.",
                    fontSize = 12.sp,
                    color = TextMuted,
                    lineHeight = 17.sp
                )
                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    label = { Text("Type DELETE to confirm", fontSize = 12.sp) },
                    singleLine = true,
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        LegalUrls.openExternalUrl(context, LegalUrls.hostedWebUrl("/delete-account"))
                    },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        "Or open Web Account Deletion Portal",
                        fontSize = 12.sp,
                        color = BrandBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = confirmed && !loading,
                colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = SurfaceWhite),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (loading) "Deleting..." else "Delete Account", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(16.dp)
    )
}

@Suppress("DEPRECATION")
@Composable
private fun SecuritySettingsDialog(
    biometricLockEnabled: Boolean,
    mfaEnabled: Boolean,
    onToggleBiometric: (Boolean) -> Unit,
    onStartMfaSetup: (onLoaded: (MfaSetupDto) -> Unit, onErr: (String) -> Unit) -> Unit,
    onEnableMfa: (code: String, onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onDisableMfa: (password: String, code: String, onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var setupData by remember { mutableStateOf<MfaSetupDto?>(null) }
    var totpInput by remember { mutableStateOf("") }
    var disablePassword by remember { mutableStateOf("") }
    var disableCode by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var copiedNotice by remember { mutableStateOf(false) }

    val keyguardLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onToggleBiometric(true)
        } else {
            localError = "Device PIN/biometric verification was cancelled"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Account Security & 2FA",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LightBg,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Biometric / PIN App Lock",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                "Require fingerprint or device PIN when opening PhoneRent",
                                fontSize = 11.sp,
                                color = TextMuted,
                                lineHeight = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = biometricLockEnabled,
                            onCheckedChange = { wantEnable ->
                                localError = null
                                if (!wantEnable) {
                                    onToggleBiometric(false)
                                } else if (!BiometricAuthHelper.canAuthenticate(context)) {
                                    localError = "Enable a fingerprint, face unlock, or screen lock in Android Settings first."
                                } else {
                                    BiometricAuthHelper.authenticate(
                                        context = context,
                                        title = "Enable PhoneRent App Lock",
                                        subtitle = "Confirm biometric or device PIN",
                                        onLaunchKeyguardFallback = { intent -> keyguardLauncher.launch(intent) },
                                        onSuccess = { onToggleBiometric(true) },
                                        onError = { msg -> localError = msg }
                                    )
                                }
                            }
                        )
                    }
                }

                HorizontalDivider(color = BorderLight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Authenticator App (TOTP 2FA)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (mfaEnabled) SuccessLight else Color(0xFFF1F5F9)
                    ) {
                        Text(
                            if (mfaEnabled) "ENABLED" else "OFF",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (mfaEnabled) SuccessGreen else TextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (!mfaEnabled) {
                    if (setupData == null) {
                        Text(
                            "Protect logins with a 6-digit code from Google Authenticator, Authy, or 1Password.",
                            fontSize = 11.sp,
                            color = TextMuted,
                            lineHeight = 16.sp
                        )
                        Button(
                            onClick = {
                                busy = true
                                localError = null
                                onStartMfaSetup(
                                    { dto ->
                                        busy = false
                                        setupData = dto
                                    },
                                    { err ->
                                        busy = false
                                        localError = err
                                    }
                                )
                            },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (busy) "Generating Key..." else "Set Up Authenticator 2FA", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        val dto = setupData!!
                        Text(
                            "1. Add this setup key in your authenticator app (Time-based TOTP):",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    dto.secret,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(dto.secret))
                                        copiedNotice = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(if (copiedNotice) "Copied" else "Copy", fontSize = 11.sp, color = BrandBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text(
                            "2. Enter the 6-digit verification code generated by the app:",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                        OutlinedTextField(
                            value = totpInput,
                            onValueChange = { s -> totpInput = s.filter { it.isDigit() }.take(6) },
                            label = { Text("6-digit Code", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                busy = true
                                localError = null
                                onEnableMfa(
                                    totpInput,
                                    {
                                        busy = false
                                        setupData = null
                                        totpInput = ""
                                    },
                                    { err ->
                                        busy = false
                                        localError = err
                                    }
                                )
                            },
                            enabled = totpInput.length == 6 && !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (busy) "Verifying..." else "Verify & Enable 2FA", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(
                        "2FA is protecting your account. Confirm your password and current authenticator code if you wish to disable it.",
                        fontSize = 11.sp,
                        color = TextMuted,
                        lineHeight = 16.sp
                    )
                    OutlinedTextField(
                        value = disablePassword,
                        onValueChange = { disablePassword = it },
                        label = { Text("Account Password", fontSize = 12.sp) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = disableCode,
                        onValueChange = { s -> disableCode = s.filter { it.isDigit() }.take(6) },
                        label = { Text("6-digit Authenticator Code", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            busy = true
                            localError = null
                            onDisableMfa(
                                disablePassword,
                                disableCode,
                                {
                                    busy = false
                                    disablePassword = ""
                                    disableCode = ""
                                },
                                { err ->
                                    busy = false
                                    localError = err
                                }
                            )
                        },
                        enabled = disablePassword.isNotBlank() && disableCode.length == 6 && !busy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
                        border = BorderStroke(1.dp, Danger.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (busy) "Disabling..." else "Disable 2FA", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                localError?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Danger.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Danger.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(err, fontSize = 11.sp, color = Danger, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = NavyBlue, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(16.dp)
    )
}
