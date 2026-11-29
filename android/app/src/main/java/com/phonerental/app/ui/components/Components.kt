package com.phonerental.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.R
import com.phonerental.app.data.local.DemoCatalog
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.ShareUtils

@Composable
fun PhoneRentTopBar(
    location: String = "Mumbai, IN",
    onLocationClick: () -> Unit = {},
    onShareClick: (() -> Unit)? = null,
    onNotificationClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSupportClick: (() -> Unit)? = null,
    showProfile: Boolean = false,
    elevated: Boolean = false,
    notificationCount: Int = 0
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (elevated) 1f else 0.55f)
        ),
        shadowElevation = if (elevated) AppElevation.level2 else AppElevation.level0,
        tonalElevation = AppElevation.level1
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Brand Logo & Name
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F172A)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.PhoneAndroid,
                        contentDescription = "Logo",
                        tint = SurfaceWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    "PhoneRent",
                    fontWeight = FontWeight.Black,
                    fontSize = 19.sp,
                    color = Color(0xFF0F172A)
                )
            }

            // Right actions (Notification Bell only)
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppBadge(count = notificationCount) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onNotificationClick)
                            .semantics {
                                contentDescription = if (notificationCount > 0) {
                                    "Notifications, $notificationCount unread"
                                } else {
                                    "Notifications"
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailTopBar(
    title: String = "Device Detail",
    onBack: (() -> Unit)? = null,
    onNotificationClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSupportClick: (() -> Unit)? = null,
    elevated: Boolean = false,
    notificationCount: Int = 0
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (elevated) 1f else 0.55f)
        ),
        shadowElevation = if (elevated) AppElevation.level2 else AppElevation.level0,
        tonalElevation = AppElevation.level1
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextDark
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(NavyBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = SurfaceWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextDark
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                AppBadge(count = notificationCount) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onNotificationClick)
                            .semantics {
                                contentDescription = if (notificationCount > 0) {
                                    "Notifications, $notificationCount unread"
                                } else {
                                    "Notifications"
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    onNotificationClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    DetailTopBar(
        title = title,
        onBack = onBack,
        onNotificationClick = onNotificationClick,
        onProfileClick = onProfileClick
    )
}

@Composable
fun PhoneRentBottomNav(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = AppElevation.level3
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                icon = Icons.Outlined.Explore,
                selectedIcon = Icons.Filled.Explore,
                label = "Explore",
                isSelected = currentRoute == "browse",
                activeColor = Color(0xFF0F172A),
                onClick = { onNavigate("browse") }
            )

            NavItem(
                icon = Icons.Outlined.Devices,
                selectedIcon = Icons.Filled.Devices,
                label = "Devices",
                isSelected = currentRoute == "payments" || currentRoute == "devices",
                activeColor = Color(0xFF0F172A),
                onClick = { onNavigate("payments") }
            )

            NavItem(
                icon = Icons.Outlined.Person,
                selectedIcon = Icons.Filled.Person,
                label = "Profile",
                isSelected = currentRoute == "profile",
                activeColor = Color(0xFF0F172A),
                onClick = { onNavigate("profile") }
            )
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    selectedIcon: ImageVector,
    label: String,
    isSelected: Boolean,
    badgeCount: Int? = null,
    activeColor: Color = Color(0xFF0F172A),
    inactiveColor: Color = Color(0xFF94A3B8),
    onClick: () -> Unit
) {
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = tween(AppMotion.Medium),
        label = "navIconScale"
    )
    val tint by animateColorAsState(
        targetValue = if (isSelected) activeColor else inactiveColor,
        animationSpec = tween(AppMotion.Medium),
        label = "navTint"
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(AppMotion.Medium),
        label = "navPill"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                selected = isSelected
                contentDescription = label
            }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xs)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(AppRadius.pill))
                    .background(activeColor.copy(alpha = 0.12f * pillAlpha))
            )
            AppBadge(count = badgeCount ?: 0) {
                Icon(
                    if (isSelected) selectedIcon else icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (isSelected) activeColor else Color.Transparent)
        )
    }
}

@Composable
fun PrimaryNavyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingArrow: Boolean = true
) {
    AppButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        variant = AppButtonVariant.Primary,
        enabled = enabled,
        loading = loading,
        leadingIcon = leadingIcon,
        trailingArrow = trailingArrow
    )
}

@Composable
fun DevicePhotoCard(
    title: String,
    colorSpec: String,
    imageUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val catalogVersion = DemoCatalog.catalogVersion
    val fallbackRes = remember(title, colorSpec) {
        DemoCatalog.getLocalDrawableRes(title, colorSpec)
    }
    val finalImageUrl: Any = remember(title, colorSpec, imageUrl, catalogVersion) {
        if (imageUrl.isNotBlank()) {
            val resolved = com.phonerental.app.util.ImageUrlResolver.resolve(imageUrl)
            if (resolved.contains("/images/phones/")) {
                val bundled = DemoCatalog.getDrawableForPath(context, resolved)
                if (bundled != 0 && bundled != R.drawable.phone_placeholder) bundled
                else com.phonerental.app.util.ImageUrlResolver.toCardUrl(resolved)
            } else {
                com.phonerental.app.util.ImageUrlResolver.toCardUrl(resolved)
            }
        } else if (fallbackRes != R.drawable.phone_placeholder) {
            fallbackRes
        } else {
            DemoCatalog.resolveCardImageSource(context, title, colorSpec)
        }
    }
    val request = remember(finalImageUrl, fallbackRes) {
        ImageRequest.Builder(context)
            .data(finalImageUrl)
            .size(600)
            .crossfade(100)
            .allowHardware(true)
            .allowRgb565(true)
            .placeholder(fallbackRes)
            .error(fallbackRes)
            .build()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(Color(0xFFF8FAFC)),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = request,
            contentDescription = title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(1f)
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(14.dp))
        )
    }
}

@Composable
fun IllustratedPhoneGraphic(
    title: String,
    colorSpec: String,
    modifier: Modifier = Modifier
) {
    val isApple = title.contains("iPhone", ignoreCase = true) || title.contains("Apple", ignoreCase = true)
    val isSamsung = title.contains("Galaxy", ignoreCase = true) || title.contains("Samsung", ignoreCase = true)
    val isPixel = title.contains("Pixel", ignoreCase = true) || title.contains("Google", ignoreCase = true)

    val frameColor = when {
        colorSpec.contains("Natural Titanium", ignoreCase = true) -> Color(0xFFC7BDB3)
        colorSpec.contains("Titanium Gray", ignoreCase = true) -> Color(0xFF8C8E91)
        colorSpec.contains("Deep Purple", ignoreCase = true) -> Color(0xFF4C3E57)
        colorSpec.contains("Obsidian", ignoreCase = true) || colorSpec.contains("Black", ignoreCase = true) -> Color(0xFF24272C)
        colorSpec.contains("Emerald", ignoreCase = true) -> Color(0xFF1E4839)
        colorSpec.contains("Cream", ignoreCase = true) || colorSpec.contains("Starlight", ignoreCase = true) -> Color(0xFFE8E5DF)
        colorSpec.contains("Aqua", ignoreCase = true) -> Color(0xFF3DA3A0)
        else -> Color(0xFF475569)
    }

    val gradientAccent = when {
        isApple -> listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF2563EB))
        isSamsung -> listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF4338CA))
        isPixel -> listOf(Color(0xFF0F172A), Color(0xFF047857), Color(0xFF065F46))
        else -> listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155))
    }

    Box(
        modifier = modifier
            .width(115.dp)
            .height(170.dp)
            .shadow(8.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(frameColor)
            .border(2.dp, frameColor.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        // Phone Screen Surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(17.dp))
                .background(Brush.verticalGradient(gradientAccent)),
            contentAlignment = Alignment.Center
        ) {
            // Camera module (Dynamic Island or punch-hole)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                if (isApple) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                    )
                }
            }

            // Screen Content Mock / Brand
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(8.dp)
            ) {
                Icon(
                    Icons.Default.PhoneAndroid,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    title.substringBefore("•").trim(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1
                )
                Text(
                    colorSpec.substringBefore("•").trim(),
                    fontSize = 8.sp,
                    color = Color.White.copy(alpha = 0.6f),
                    maxLines = 1
                )
            }

            // Home indicator bar at bottom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 6.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.5f))
                )
            }
        }
    }
}

@Composable
fun StatusChip(status: String) {
    val (color, label) = when (status.lowercase()) {
        "active", "approved", "verified", "paid" -> SuccessGreen to status.replaceFirstChar { it.uppercase() }
        "pending", "pending_box_verification", "unsubmitted" -> AlertDark to "Pending"
        "rejected", "failed", "late", "inactive" -> Danger to status.replaceFirstChar { it.uppercase() }
        "rented" -> BrandBlue to "Rented"
        "sold" -> BrandPurple to "Sold"
        "returned" -> TextMuted to "Returned"
        else -> TextMuted to status.replaceFirstChar { it.uppercase() }
    }
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Text(
            label,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ErrorBanner(message: String?, onDismiss: () -> Unit = {}) {
    if (message == null) return
    Surface(
        color = Danger.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Danger.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Danger, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(message, color = Danger, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun InfoBanner(message: String?, color: Color = BrandBlue) {
    if (message == null) return
    Surface(
        color = color.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(message, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun LoadingBox(message: String = "Loading PhoneRent Data...") {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(NavyBlue.copy(alpha = alpha)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.PhoneAndroid,
                    contentDescription = null,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            CircularProgressIndicator(
                color = NavyBlue,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = message,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark,
                modifier = Modifier.graphicsLayer { this.alpha = alpha }
            )
        }
    }
}

@Composable
fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardType: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextDark,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (placeholder.isNotBlank()) {
                @Composable { Text(placeholder, color = TextSubtle, fontSize = 14.sp) }
            } else null,
            leadingIcon = if (leadingIcon != null) {
                @Composable { Icon(leadingIcon, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) }
            } else null,
            trailingIcon = trailingIcon,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NavyBlue,
                unfocusedBorderColor = BorderLight,
                focusedContainerColor = SurfaceWhite,
                unfocusedContainerColor = SurfaceWhite
            ),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType)
        )
    }
}

/**
 * Full-screen or Container No-Internet / Offline State with Retry Action
 */
@Composable
fun NoInternetState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Danger.copy(alpha = 0.08f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.WifiOff,
                    contentDescription = "No Internet",
                    tint = Danger,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No Internet Connection",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Please check your Wi-Fi or mobile data network and try again.",
            fontSize = 12.5.sp,
            color = TextMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 16.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NavyBlue,
                contentColor = SurfaceWhite
            )
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Tap to Retry", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Universal Empty State View for Zero Listings, Empty Contracts, etc.
 */
@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionButtonText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = SoftBluePill,
            modifier = Modifier.size(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = TextMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 16.sp
        )
        if (actionButtonText != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyBlue,
                    contentColor = SurfaceWhite
                )
            ) {
                Text(actionButtonText, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
