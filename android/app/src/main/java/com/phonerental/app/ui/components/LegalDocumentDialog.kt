package com.phonerental.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.theme.BrandBlue
import com.phonerental.app.ui.theme.TextDark
import com.phonerental.app.ui.theme.TextMuted
import com.phonerental.app.util.LegalDocument
import com.phonerental.app.util.LegalUrls
import com.phonerental.app.util.legalSectionsFromMarkdown
import com.phonerental.app.viewmodel.LegalPageViewModel

@Composable
fun LegalDocumentDialog(
    document: LegalDocument,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: LegalPageViewModel = hiltViewModel()
    val state by viewModel.state.collectAsState()

    LaunchedEffect(document.urlPath) {
        viewModel.load(document.urlPath.trimStart('/'))
    }

    val sections = remember(state.content, document) {
        legalSectionsFromMarkdown(state.content).ifEmpty { document.sections }
    }
    val title = state.title?.takeIf { it.isNotBlank() } ?: document.title

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sections.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = heading,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = body,
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold, color = BrandBlue)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    LegalUrls.openExternalUrl(context, document.fullUrl())
                }
            ) {
                Text("Open Online", color = TextMuted)
            }
        }
    )
}

