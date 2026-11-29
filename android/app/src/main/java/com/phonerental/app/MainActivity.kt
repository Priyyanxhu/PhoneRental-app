package com.phonerental.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.navigation.compose.rememberNavController
import com.phonerental.app.data.session.SessionManager
import com.phonerental.app.security.BiometricAuthHelper
import com.phonerental.app.security.DeviceIntegrityChecker
import com.phonerental.app.ui.components.NetworkConnectivityBanner
import com.phonerental.app.ui.navigation.AppNavHost
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.CashfreeHelper
import com.phonerental.app.util.RazorpayHelper
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    @Inject
    lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handlePaymentReturn(intent)
        enableEdgeToEdge()
        val integrityReport = DeviceIntegrityChecker.evaluate(this)

        setContent {
            PhoneRentalTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = LightBg) {
                    if (integrityReport.isTampered) {
                        IntegrityBlockedScreen(reasons = integrityReport.reasons)
                    } else {
                        val scope = rememberCoroutineScope()
                        val session by sessionManager.session.collectAsState(initial = null)
                        var unlocked by rememberSaveable { mutableStateOf(false) }
                        var lockEvaluated by rememberSaveable { mutableStateOf(false) }
                        var lockError by remember { mutableStateOf<String?>(null) }
                        var showRootWarning by rememberSaveable {
                            mutableStateOf(integrityReport.isRooted && !BuildConfig.DEBUG)
                        }

                        val keyguardLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.StartActivityForResult()
                        ) { res ->
                            if (res.resultCode == Activity.RESULT_OK) {
                                unlocked = true
                                lockError = null
                            } else {
                                lockError = "Device PIN or biometric verification required."
                            }
                        }

                        fun requestUnlock() {
                            lockError = null
                            BiometricAuthHelper.authenticate(
                                context = this@MainActivity,
                                title = "Unlock PhoneRent",
                                subtitle = "Verify your fingerprint or device PIN",
                                onLaunchKeyguardFallback = { intent -> keyguardLauncher.launch(intent) },
                                onSuccess = {
                                    unlocked = true
                                    lockError = null
                                },
                                onError = { msg -> lockError = msg }
                            )
                        }

                        LaunchedEffect(session) {
                            val s = session ?: return@LaunchedEffect
                            if (!lockEvaluated) {
                                lockEvaluated = true
                                if (!s.isLoggedIn || !s.biometricLockEnabled) {
                                    unlocked = true
                                } else if (!unlocked) {
                                    requestUnlock()
                                }
                            } else if (!s.isLoggedIn || !s.biometricLockEnabled) {
                                unlocked = true
                            }
                        }

                        val needsUnlockGate = session?.let {
                            it.isLoggedIn && it.biometricLockEnabled && !unlocked
                        } ?: false

                        when {
                            session == null -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = NavyBlue)
                                }
                            }
                            needsUnlockGate -> {
                                BiometricLockScreen(
                                    error = lockError,
                                    onUnlockClick = { requestUnlock() },
                                    onSignOutClick = {
                                        scope.launch {
                                            sessionManager.clear()
                                            unlocked = true
                                        }
                                    }
                                )
                            }
                            else -> {
                                val navController = rememberNavController()
                                val connectivityObserver = remember { com.phonerental.app.util.NetworkConnectivityObserver(this@MainActivity) }
                                val networkState by connectivityObserver.observe().collectAsState(initial = com.phonerental.app.util.NetworkConnectivityState.CONNECTED)

                                Box(modifier = Modifier.fillMaxSize()) {
                                    AppNavHost(navController = navController)
                                    NetworkConnectivityBanner(
                                        state = networkState,
                                        onRetry = {
                                            com.phonerental.app.data.local.DemoCatalog.loadCatalogInBackground(force = true)
                                        },
                                        onRefresh = {
                                            com.phonerental.app.data.local.DemoCatalog.loadCatalogInBackground(force = true)
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .statusBarsPadding()
                                            .zIndex(10f)
                                    )
                                }
                                if (showRootWarning) {
                                    AlertDialog(
                                        onDismissRequest = { showRootWarning = false },
                                        title = { Text("Device Security Notice", fontWeight = FontWeight.Bold, color = TextDark) },
                                        text = {
                                            Text(
                                                "This device appears rooted or running test-keys firmware. Avoid storing sensitive payment credentials on modified OS builds.",
                                                fontSize = 13.sp,
                                                color = TextMuted
                                            )
                                        },
                                        confirmButton = {
                                            TextButton(onClick = { showRootWarning = false }) {
                                                Text("Understand", color = NavyBlue, fontWeight = FontWeight.Bold)
                                            }
                                        },
                                        containerColor = SurfaceWhite,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Auto-refresh dynamic catalog whenever returning to the app
        com.phonerental.app.data.local.DemoCatalog.loadCatalogInBackground(force = true)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handlePaymentReturn(intent)
    }

    private fun handlePaymentReturn(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "phonerent" && uri.host == "payment-return") {
            val status = uri.getQueryParameter("status")
            val paymentId = uri.getQueryParameter("payment_id")
            if (status.equals("FAILED", ignoreCase = true) || status.equals("CANCELLED", ignoreCase = true)) {
                CashfreeHelper.dispatchError("Payment was cancelled or failed.")
            } else {
                CashfreeHelper.dispatchSuccess(paymentId)
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayHelper.dispatchSuccess(razorpayPaymentId, paymentData?.signature)
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        RazorpayHelper.dispatchError(code, response)
    }
}

@Composable
private fun IntegrityBlockedScreen(reasons: List<String>) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Danger.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.Warning, contentDescription = null, tint = Danger, modifier = Modifier.size(40.dp))
                Text(
                    "Security Integrity Check Failed",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    textAlign = TextAlign.Center
                )
                Text(
                    "PhoneRent cannot run in this environment because runtime tampering was detected.",
                    fontSize = 13.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                reasons.forEach { r ->
                    Text("• $r", fontSize = 12.sp, color = Danger)
                }
            }
        }
    }
}

@Composable
private fun BiometricLockScreen(
    error: String?,
    onUnlockClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(42.dp))
                Text(
                    "PhoneRent Locked",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    "Authenticate with your fingerprint, face, or device PIN to access your rental escrow account.",
                    fontSize = 13.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        error,
                        fontSize = 12.sp,
                        color = Danger,
                        textAlign = TextAlign.Center
                    )
                }
                Button(
                    onClick = onUnlockClick,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Unlock PhoneRent", fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onSignOutClick) {
                    Text("Sign out instead", fontSize = 12.sp, color = TextMuted)
                }
            }
        }
    }
}
