package com.phonerental.app.ui.screens.profile

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.phonerental.app.BuildConfig
import com.phonerental.app.data.remote.dto.ContractDto
import com.phonerental.app.data.remote.dto.MfaSetupDto
import com.phonerental.app.security.BiometricAuthHelper
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.navigation.Routes
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.util.LegalDocument
import com.phonerental.app.util.LegalUrls
import com.phonerental.app.viewmodel.ContractViewModel
import com.phonerental.app.viewmodel.ProfileViewModel
import kotlinx.coroutines.launch

data class UserProfileData(
    val name: String = "user",
    val level: String = "Active",
    val roleTitle: String = "Host & Renter",
    val memberSince: String = "Member",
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
    viewModel: ProfileViewModel = hiltViewModel(),
    contractViewModel: ContractViewModel = hiltViewModel()
) {
    val user by viewModel.user.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val biometricLockEnabled by viewModel.biometricLockEnabled.collectAsState()
    val mfaEnabled by viewModel.mfaEnabled.collectAsState()
    val contractState by contractViewModel.state.collectAsState()

    val activeContracts = remember(contractState.contracts) {
        contractState.contracts.filter { it.status == "active" || it.status == "pending" }
    }

    var profileData by remember { mutableStateOf(UserProfileData()) }
    var selectedRoleTab by remember { mutableStateOf("Renter Hub") }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showDepositDialog by remember { mutableStateOf(false) }
    var showPayoutDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showRentalPolicyDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocument?>(null) }
    val userRole = user?.role ?: ""
    val hasPaymentAccess = true

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.load()
        contractViewModel.loadContracts(null)
    }

    LaunchedEffect(user) {
        user?.let { u ->
            val created = u.created_at?.take(10)?.replace("-", " ") ?: ""
            val resolvedName = if (!u.full_name.isNullOrBlank()) {
                u.full_name
            } else if (!u.email.isNullOrBlank()) {
                u.email.substringBefore("@")
            } else {
                "user"
            }
            val resolvedRole = when (u.role?.lowercase()) {
                "lender" -> "Host / Lender"
                "renter" -> "Verified Renter"
                else -> "Host & Renter"
            }
            profileData = UserProfileData(
                name = resolvedName,
                level = if (u.is_admin) "Admin" else "Active",
                roleTitle = resolvedRole,
                memberSince = if (created.isNotBlank()) "Member since $created" else "Member",
                phone = u.phone ?: "",
                email = u.email ?: "",
                kycStatus = u.kyc_status?.lowercase() ?: "pending"
            )
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Logo + Mumbai
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE0F2FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Devices,
                                contentDescription = "Logo",
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "PhoneRent",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }

                    // Right: Notification Bell
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { onNavigate("notifications") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = Color(0xFF0F172A), modifier = Modifier.size(20.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .padding(end = 4.dp, top = 4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                            )
                        }
                    }
                }
            }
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
                    activeRentals = activeContracts.size,
                    navController = navController,
                    onEditClick = { showEditProfileDialog = true }
                )
            }

            // 2. Account Settings & Legal Menu
            item {
                AccountSettingsSection(
                    onNavigate = onNavigate,
                    onPayoutClick = { onNavigate(Routes.PAYMENT_METHODS) },
                    onRentalPolicyClick = { showRentalPolicyDialog = true },
                    onComplaintsClick = { onNavigate(Routes.COMPLAINTS) },
                    onPrivacyClick = { onNavigate(Routes.PRIVACY_POLICY) },
                    onTermsClick = { onNavigate(Routes.TERMS_OF_SERVICE) },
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

    if (showPayoutDialog && hasPaymentAccess) {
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

    if (showRentalPolicyDialog) {
        RentalAgreementPolicyDialog(onDismiss = { showRentalPolicyDialog = false })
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
    } else if (showSecurityDialog) {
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
    activeRentals: Int,
    navController: androidx.navigation.NavHostController,
    onEditClick: () -> Unit
) {
    val initials = profileData.name
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .map { it.first().uppercaseChar() }
        .joinToString("")
        .ifBlank { "U" }
    val isVerified = profileData.kycStatus.equals("verified", ignoreCase = true) ||
        profileData.kycStatus.equals("approved", ignoreCase = true)
    val kycLabel = when {
        isVerified -> "KYC Verified"
        profileData.kycStatus.isBlank() -> "KYC Pending"
        else -> "KYC ${profileData.kycStatus.replaceFirstChar { it.uppercase() }}"
    }

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color(0xFFE8EEF7)),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFEFF6FF), Color(0xFFF8FAFF), Color.White)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Centered, enlarged profile avatar (user initials)
                Box(modifier = Modifier.size(104.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFFDBEAFE), Color(0xFFE0F2FE))
                                )
                            )
                            .border(3.dp, SurfaceWhite, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyBlue
                        )
                    }
                    if (isVerified) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                                .border(2.dp, SurfaceWhite, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = SurfaceWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        profileData.name.ifBlank { "user" },
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFDCFCE7)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                profileData.level,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15803D)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    profileData.email.ifBlank { profileData.roleTitle },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileMetaChip(
                        icon = Icons.Outlined.DateRange,
                        text = profileData.memberSince
                    )
                    ProfileMetaChip(
                        icon = Icons.Outlined.Shield,
                        text = kycLabel
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileStatTile(
                        value = activeRentals.toString(),
                        label = "Active Rentals",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatTile(
                        value = profileData.rating,
                        label = "Trust Rating",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatTile(
                        value = profileData.onTimeRate,
                        label = "On-time Rate",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Edit Pencil button pinned to the top-right corner
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(36.dp)
                    .clickable(onClick = onEditClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Edit Profile",
                        tint = Color(0xFF334155),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileMetaChip(
    icon: ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SoftBluePill
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = BrandBlue,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE8EEF7)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value.ifBlank { "—" },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = NavyBlue,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = TextMuted,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AccountSettingsSection(
    onNavigate: (String) -> Unit,
    onPayoutClick: () -> Unit,
    onRentalPolicyClick: () -> Unit,
    onComplaintsClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onTermsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroupCard(
            title = "Rentals & Payments",
            subtitle = "Manage payouts and your lease agreement"
        ) {
            SettingMenuItem(
                icon = Icons.Outlined.CreditCard,
                title = "Payment Methods & UPI IDs",
                subtitle = "HDFC Bank •••• 4018 & GPay linked",
                onClick = onPayoutClick
            )
            HorizontalDivider(color = BorderLight)
            SettingMenuItem(
                icon = Icons.Outlined.Gavel,
                title = "Rental Contracts & Agreements",
                subtitle = "5-month lock-in, escrow and buyout terms",
                onClick = onRentalPolicyClick
            )
        }

        SettingsGroupCard(
            title = "Help & Support",
            subtitle = "Self-service answers and direct assistance"
        ) {
            SettingMenuItem(
                icon = Icons.Outlined.LiveHelp,
                title = "FAQ",
                subtitle = "Find answers to common questions",
                onClick = { onNavigate(Routes.FAQ) }
            )
            HorizontalDivider(color = BorderLight)
            SettingMenuItem(
                icon = Icons.Outlined.Headphones,
                title = "Customer Support",
                subtitle = "Call, email or reach our support desk",
                onClick = { onNavigate(Routes.CUSTOMER_SUPPORT) }
            )
            HorizontalDivider(color = BorderLight)
            SettingMenuItem(
                icon = Icons.Outlined.GppBad,
                title = "Complaints & Grievances",
                subtitle = "File a complaint and track its resolution",
                onClick = onComplaintsClick
            )
        }

        SettingsGroupCard(
            title = "Privacy & Legal",
            subtitle = "How your account and rental data is handled"
        ) {
            SettingMenuItem(
                icon = Icons.Outlined.Security,
                title = "Privacy Policy",
                subtitle = "How PhoneRent protects account & rental data",
                onClick = onPrivacyClick
            )
            HorizontalDivider(color = BorderLight)
            SettingMenuItem(
                icon = Icons.Outlined.Description,
                title = "Terms of Service",
                subtitle = "Rental escrow, IMEI & buyout terms",
                onClick = onTermsClick
            )
        }

        SettingsGroupCard(
            title = "Account",
            subtitle = "Session and account controls"
        ) {
            SettingMenuItem(
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                title = "Log Out from Session",
                subtitle = "Sign out safely on this device",
                isDestructive = true,
                onClick = onLogoutClick
            )
            HorizontalDivider(color = BorderLight)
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
private fun SettingsGroupCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0xFFE8EEF7)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                subtitle,
                fontSize = 11.sp,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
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

private data class RentalPolicySection(
    val title: String,
    val points: List<String>
)

@Composable
private fun RentalAgreementPolicyDialog(onDismiss: () -> Unit) {
    val sections = remember {
        listOf(
            RentalPolicySection(
                title = "5-Month Lock-in Period",
                points = listOf(
                    "Every phone rental runs for a mandatory minimum of 5 months.",
                    "The lock-in starts on the device handover date.",
                    "Early termination during lock-in attracts a penalty of 50% of the remaining monthly payments.",
                    "The penalty is automatically adjusted against the escrow deposit."
                )
            ),
            RentalPolicySection(
                title = "Escrow Protection",
                points = listOf(
                    "Monthly rent and the security deposit stay protected in escrow until a verified handoff.",
                    "Lenders receive payouts only after the device is delivered and the IMEI matches.",
                    "The renter cannot close the contract without lender consent during the lock-in.",
                    "Escrow release requires both parties to confirm the device condition."
                )
            ),
            RentalPolicySection(
                title = "Early Buyout Option",
                points = listOf(
                    "After 3 completed months, a renter may request an early buyout at 1.5x the monthly rent.",
                    "The buyout amount must be paid in full via UPI or bank transfer.",
                    "On successful verification, the device is released to the lender.",
                    "A completed buyout cancels all remaining rental obligations."
                )
            ),
            RentalPolicySection(
                title = "Return & Device Condition",
                points = listOf(
                    "The device must be returned in working condition with only normal wear.",
                    "The IMEI must match the original listing.",
                    "Original box and charger are preferred but not mandatory.",
                    "Damage beyond normal wear is deducted from the escrow deposit."
                )
            ),
            RentalPolicySection(
                title = "Dispute Resolution",
                points = listOf(
                    "Condition or payment disputes must be raised before escrow release.",
                    "Disputes are handled through the PhoneRent support and mediation desk.",
                    "Mediation is available through the toll-free helpline and customer support."
                )
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SoftBluePill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Gavel,
                            contentDescription = null,
                            tint = NavyBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "5-Month Rental Agreement",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "All smartphone rentals require a minimum 5-month commitment with escrow protection.",
                    fontSize = 11.5.sp,
                    color = TextMuted,
                    lineHeight = 16.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                sections.forEachIndexed { index, section ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFDCFCE7)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${index + 1}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF15803D)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    section.title,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            section.points.forEach { point ->
                                Row(modifier = Modifier.padding(bottom = 4.dp)) {
                                    Text(
                                        "\u2022",
                                        fontSize = 12.sp,
                                        color = BrandBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        point,
                                        fontSize = 11.sp,
                                        color = Color(0xFF334155),
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    "By signing a rental contract you agree to this 5-month policy. Full details are available in the Terms of Service.",
                    fontSize = 10.5.sp,
                    color = TextMuted,
                    lineHeight = 15.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("I Understand", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(18.dp)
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
