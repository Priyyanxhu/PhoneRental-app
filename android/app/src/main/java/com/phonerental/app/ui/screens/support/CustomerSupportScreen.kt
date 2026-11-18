package com.phonerental.app.ui.screens.support

import androidx.compose.runtime.Composable

@Composable
fun CustomerSupportScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    SupportChatScreen(
        onBack = onBack,
        onNavigate = onNavigate
    )
}
