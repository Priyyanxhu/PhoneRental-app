package com.phonerental.app.ui.screens.complaint

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.MarkUnreadChatAlt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.phonerental.app.data.remote.dto.ComplaintDto
import com.phonerental.app.ui.components.DetailTopBar
import com.phonerental.app.ui.components.ErrorBanner
import com.phonerental.app.ui.components.PrimaryNavyButton
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.ImageUrlResolver
import com.phonerental.app.viewmodel.ComplaintViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private data class CategoryOption(val id: String, val label: String)
private data class PriorityOption(val id: String, val label: String, val fg: Color, val bg: Color)

private val PRIORITY_OPTIONS = listOf(
    PriorityOption("low", "Low", Color(0xFF0F766E), Color(0xFFCCFBF1)),
    PriorityOption("medium", "Medium", Color(0xFF1D4ED8), Color(0xFFDBEAFE)),
    PriorityOption("high", "High", Color(0xFFB45309), Color(0xFFFEF3C7)),
    PriorityOption("urgent", "Urgent", Color(0xFFB91C1C), Color(0xFFFEE2E2))
)

private fun compressImageToDataUri(context: Context, uri: Uri): String? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    val maxDim = 1024
    while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val rawBitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        ?: return null

    val scale = minOf(1f, maxDim.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1))
    val scaledBitmap = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            rawBitmap,
            (rawBitmap.width * scale).toInt().coerceAtLeast(1),
            (rawBitmap.height * scale).toInt().coerceAtLeast(1),
            true
        ).also { if (it !== rawBitmap) rawBitmap.recycle() }
    } else {
        rawBitmap
    }

    val out = ByteArrayOutputStream()
    var quality = 80
    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    while (out.size() > 320 * 1024 && quality > 35) {
        out.reset()
        quality -= 15
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    }
    scaledBitmap.recycle()
    if (out.size() > 600 * 1024) return null

    val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    return "data:image/jpeg;base64,$base64"
}

private val CATEGORY_OPTIONS = listOf(
    CategoryOption("delivery", "Delivery & Shipment"),
    CategoryOption("billing", "Billing & Payments"),
    CategoryOption("device", "Device Condition"),
    CategoryOption("lender", "Lender / Listing Issue"),
    CategoryOption("customer_service", "Customer Service"),
    CategoryOption("app_bug", "App Technical Issue"),
    CategoryOption("fraud", "Fraud & Safety"),
    CategoryOption("other", "General Complaint")
)

private fun categoryLabel(id: String?): String =
    CATEGORY_OPTIONS.find { it.id == id }?.label ?: "General Complaint"

private fun statusColor(status: String): Pair<Color, Color> = when (status.lowercase()) {
    "submitted" -> Color(0xFF0284C7) to Color(0xFFE0F2FE)
    "in_review" -> Color(0xFFB45309) to Color(0xFFFEF3C7)
    "resolved" -> Color(0xFF15803D) to Color(0xFFDCFCE7)
    "rejected" -> Color(0xFFB91C1C) to Color(0xFFFEE2E2)
    else -> TextMuted to LightBg
}

private fun statusLabel(status: String): String = when (status.lowercase()) {
    "submitted" -> "Submitted"
    "in_review" -> "In Review"
    "resolved" -> "Resolved"
    "rejected" -> "Rejected"
    else -> status.replaceFirstChar { it.uppercase() }
}

private fun formatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    return try {
        iso.substring(0, 10).replace('-', '/')
    } catch (e: Exception) {
        iso
    }
}

@Composable
fun ComplaintScreen(
    onBack: () -> Unit,
    initialCategory: String? = null,
    initialSubject: String? = null,
    viewModel: ComplaintViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val hasPrefill = !initialCategory.isNullOrBlank() || !initialSubject.isNullOrBlank()
    var showForm by remember { mutableStateOf(hasPrefill) }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.justFiledId) {
        if (!state.justFiledId.isNullOrBlank()) {
            showForm = false
        }
    }

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "Complaints & Grievances",
                onBack = onBack
            )
        },
        containerColor = LightBg
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFEE2E2)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.GppBad,
                                    contentDescription = null,
                                    tint = Color(0xFFB91C1C),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    "File a Complaint",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    "Grievance redressal within 24 working hours",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        PrimaryNavyButton(
                            text = if (showForm) "Close Form" else "New Complaint",
                            onClick = {
                                if (!showForm) viewModel.clearMessages()
                                showForm = !showForm
                            },
                            leadingIcon = if (showForm) null else Icons.Outlined.Add
                        )
                    }
                }
            }

            if (showForm) {
                item {
                    ComplaintForm(
                        submitting = state.submitting,
                        initialCategory = initialCategory,
                        initialSubject = initialSubject,
                        onSubmit = { subject, category, priority, description, imageUrl ->
                            viewModel.submit(
                                subject = subject,
                                category = category,
                                description = description,
                                priority = priority,
                                imageUrl = imageUrl
                            )
                        }
                    )
                }
            }

            item {
                ErrorBanner(state.error) { viewModel.clearMessages() }
            }

            state.justFiledId?.let { id ->
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SuccessBadgeBg,
                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Complaint registered successfully!",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkGreenText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Ticket ID: $id • Track status below — our team responds within 24 working hours.",
                                fontSize = 11.sp,
                                color = DarkGreenText
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "My Complaints (${state.complaints.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    TextButton(
                        onClick = { viewModel.load(isRefresh = true) },
                        enabled = !state.loading && !state.refreshing
                    ) {
                        if (state.refreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = BrandBlue
                            )
                        } else {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "Refresh complaints",
                                tint = BrandBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (state.refreshing) "Refreshing..." else "Refresh",
                            fontSize = 12.sp,
                            color = BrandBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (state.loading && state.complaints.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BrandBlue, strokeWidth = 3.dp)
                    }
                }
            }

            if (!state.loading && state.complaints.isEmpty()) {
                item {
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Outlined.MarkUnreadChatAlt,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                if (state.error != null) "Could not load complaints" else "No complaints yet",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                            Text(
                                if (state.error != null) {
                                    "Check your connection and try again."
                                } else {
                                    "Raise a grievance and track it here until it's resolved."
                                },
                                fontSize = 11.5.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                            if (state.error != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(onClick = { viewModel.load() }) {
                                    Text("Retry", fontSize = 12.sp, color = BrandBlue)
                                }
                            }
                        }
                    }
                }
            }

            items(state.complaints, key = { it.id }) { complaint ->
                ComplaintCard(complaint)
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ComplaintForm(
    submitting: Boolean,
    initialCategory: String? = null,
    initialSubject: String? = null,
    onSubmit: (subject: String, category: String, priority: String, description: String, imageUrl: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val defaultCat = remember(initialCategory) {
        val norm = initialCategory?.lowercase()?.trim()
        if (norm != null && CATEGORY_OPTIONS.any { it.id == norm }) norm else "other"
    }
    var subject by remember(initialSubject) { mutableStateOf(initialSubject?.take(255) ?: "") }
    var description by remember { mutableStateOf("") }
    var category by remember(defaultCat) { mutableStateOf(defaultCat) }
    var priority by remember { mutableStateOf("medium") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var attachedBase64 by remember { mutableStateOf<String?>(null) }
    var compressingImage by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }
    var attempted by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            attachedImageUri = uri
            imageError = null
            compressingImage = true
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    runCatching { compressImageToDataUri(context, uri) }.getOrNull()
                }
                compressingImage = false
                if (compressed != null) {
                    attachedBase64 = compressed
                } else {
                    attachedImageUri = null
                    attachedBase64 = null
                    imageError = "Selected image could not be compressed under 600 KB. Please choose a clearer/smaller photo."
                }
            }
        }
    }

    val subjectError = attempted && subject.isBlank()
    val descriptionError = attempted && description.isBlank()

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Complaint Details",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Describe the issue clearly — include order/contract IDs if relevant.",
                fontSize = 11.sp,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("Category", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
            Spacer(modifier = Modifier.height(6.dp))
            CATEGORY_OPTIONS.chunked(2).forEach { rowCats ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowCats.forEach { opt ->
                        val selected = category == opt.id
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) SoftBluePill else LightBg,
                            border = BorderStroke(1.dp, if (selected) BrandBlue else BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { category = opt.id }
                        ) {
                            Text(
                                opt.label,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) BrandBlue else TextDark,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                    if (rowCats.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text("Priority", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PRIORITY_OPTIONS.forEach { opt ->
                    val selected = priority == opt.id
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) opt.bg else LightBg,
                        border = BorderStroke(1.dp, if (selected) opt.fg else BorderLight),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { priority = opt.id }
                    ) {
                        Text(
                            opt.label,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) opt.fg else TextDark,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it.take(255) },
                label = { Text("Subject") },
                singleLine = true,
                isError = subjectError,
                supportingText = if (subjectError) {
                    { Text("Subject is required") }
                } else null,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(5000) },
                label = { Text("Description") },
                minLines = 4,
                maxLines = 8,
                isError = descriptionError,
                supportingText = if (descriptionError) {
                    { Text("Description is required") }
                } else {
                    { Text("${description.length}/5000 characters") }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text("Attach Photo / Screenshot (Optional)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
            Spacer(modifier = Modifier.height(6.dp))

            if (attachedImageUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LightBg)
                        .border(1.dp, BorderLight, RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(attachedImageUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Attached screenshot",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    if (compressingImage) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                        }
                    }
                    IconButton(
                        onClick = {
                            attachedImageUri = null
                            attachedBase64 = null
                            imageError = null
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { photoPickerLauncher.launch("image/*") },
                    enabled = !compressingImage && !submitting,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = LightBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Attach Screenshot / Photo (Optional)", fontSize = 12.sp, color = TextDark)
                }
            }

            imageError?.let { msg ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(msg, fontSize = 11.sp, color = Color(0xFFB91C1C))
            }

            Spacer(modifier = Modifier.height(14.dp))

            PrimaryNavyButton(
                text = if (compressingImage) "Preparing Photo..." else "Submit Complaint",
                loading = submitting || compressingImage,
                enabled = !compressingImage && !submitting,
                onClick = {
                    attempted = true
                    if (subject.isNotBlank() && description.isNotBlank()) {
                        onSubmit(subject, category, priority, description, attachedBase64)
                    }
                }
            )
        }
    }
}

@Composable
private fun ComplaintCard(complaint: ComplaintDto) {
    val (statusFg, statusBg) = statusColor(complaint.status)
    val prioOpt = PRIORITY_OPTIONS.find { it.id == complaint.priority?.lowercase() }
        ?: PRIORITY_OPTIONS[1]

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        complaint.subject ?: "Complaint",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        "${categoryLabel(complaint.category)} • ${formatDate(complaint.created_at)}",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = statusBg
                ) {
                    Text(
                        statusLabel(complaint.status),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                complaint.description ?: "",
                fontSize = 12.sp,
                color = Color(0xFF475569),
                lineHeight = 17.sp,
                maxLines = 4
            )

            complaint.image_url?.takeIf { it.isNotBlank() }?.let { rawImg ->
                val resolvedImg = if (rawImg.startsWith("data:")) rawImg else ImageUrlResolver.resolve(rawImg)
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(LightBg)
                        .border(1.dp, BorderLight, RoundedCornerShape(10.dp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(resolvedImg)
                            .crossfade(100)
                            .build(),
                        contentDescription = "Complaint attachment",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "ID: ${complaint.id}",
                    fontSize = 10.sp,
                    color = TextSubtle
                )
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = prioOpt.bg
                ) {
                    Text(
                        prioOpt.label.uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = prioOpt.fg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            complaint.admin_reply?.takeIf { it.isNotBlank() }?.let { reply ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftBluePill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "Grievance Team Reply",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlue
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            reply,
                            fontSize = 11.5.sp,
                            color = TextDark,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
