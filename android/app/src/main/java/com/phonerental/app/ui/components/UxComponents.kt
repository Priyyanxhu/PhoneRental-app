package com.phonerental.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phonerental.app.ui.theme.*

/**
 * Reusable confirmation dialog for irreversible or high-impact actions
 * (cancel a delivery, withdraw a lease, delete a listing, refund, etc.).
 *
 * Shows a blocking spinner while [loading] is true so users cannot double
 * submit, and keeps the destructive action visually distinct from the safe
 * exit so the default choice is always "Cancel".
 */
@Composable
fun ConfirmActionDialog(
    visible: Boolean,
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Confirm",
    dismissLabel: String = "Cancel",
    destructive: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector = Icons.Outlined.WarningAmber
) {
    if (!visible) return

    val accent = if (destructive) Danger else NavyBlue

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
        },
        title = {
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                message,
                fontSize = 13.sp,
                color = TextMuted,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !loading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = SurfaceWhite,
                    disabledContainerColor = accent.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = SurfaceWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Working…", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text(confirmLabel, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(dismissLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(18.dp)
    )
}

/**
 * Labelled multi-step progress indicator. Reads out "Step N of M: label" to
 * screen readers so a sighted-only dot/line design stays accessible.
 *
 * @param steps ordered step labels.
 * @param currentStep 1-based index of the active step.
 */
@Composable
fun StepProgressBar(
    steps: List<String>,
    currentStep: Int,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    val safeCurrent = currentStep.coerceIn(1, steps.size)
    val currentLabel = steps[safeCurrent - 1]

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Step $safeCurrent of ${steps.size}: $currentLabel"
            }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            steps.forEachIndexed { index, _ ->
                val number = index + 1
                val isDone = number < safeCurrent
                val isCurrent = number == safeCurrent
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDone -> SuccessGreen
                                isCurrent -> NavyBlue
                                else -> BorderLight
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = SurfaceWhite,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Text(
                            "$number",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) SurfaceWhite else TextMuted
                        )
                    }
                }
                if (index != steps.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(if (number < safeCurrent) SuccessGreen else BorderLight)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Step $safeCurrent of ${steps.size} • $currentLabel",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextMuted
        )
    }
}

/**
 * Collects every blocking validation issue into one place instead of surfacing
 * errors one at a time. Saves the user repeated submit-and-fix cycles.
 */
@Composable
fun FormValidationSummary(
    issues: List<String>,
    modifier: Modifier = Modifier,
    title: String = "Please fix these before continuing"
) {
    if (issues.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Danger.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Danger.copy(alpha = 0.30f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = Danger, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Danger)
            }
            Spacer(modifier = Modifier.height(6.dp))
            issues.forEach { issue ->
                Row(modifier = Modifier.padding(vertical = 2.dp)) {
                    Text("•", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Danger)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(issue, fontSize = 12.sp, color = TextDark, lineHeight = 16.sp)
                }
            }
        }
    }
}

/** Inline, screen-reader friendly validation message shown under a field. */
@Composable
fun InlineFieldError(
    message: String?,
    modifier: Modifier = Modifier
) {
    if (message.isNullOrBlank()) return
    Row(
        modifier = modifier
            .padding(start = 4.dp, top = 4.dp)
            .semantics { contentDescription = "Error: $message" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Danger, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            message,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Danger,
            lineHeight = 15.sp
        )
    }
}

/**
 * Icon button that guarantees the 48dp minimum touch target recommended by
 * Material while keeping the visible icon compact.
 */
@Composable
fun AccessibleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextDark,
    iconSize: Dp = 20.dp
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Small inline progress hint for background actions (upload, sync, save). */
@Composable
fun InlineProgress(
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            color = NavyBlue,
            strokeWidth = 2.dp,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, fontSize = 12.sp, color = TextMuted, fontWeight = FontWeight.Medium)
    }
}
