package com.phonerental.app.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.ConversationDto
import com.phonerental.app.data.remote.dto.MessageDto
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.ChatViewModel

@Composable
fun ChatListScreen(
    onOpenChat: (String) -> Unit,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: ChatViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadConversations() }

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "Messages",
                onBack = onBack,
                onNotificationClick = { onNavigate("notifications") },
                onProfileClick = { onNavigate("profile") }
            )
        },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            ErrorBanner(state.error) { viewModel.clearError() }
            when {
                state.loading && state.conversations.isEmpty() -> LoadingBox()
                state.conversations.isEmpty() -> EmptyChats()
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.conversations) { c ->
                        ConversationRow(c) { onOpenChat(c.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChats() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text("No conversations yet", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Text("Start a chat from any active contract.", fontSize = 12.sp, color = TextMuted)
    }
}

@Composable
private fun ConversationRow(c: ConversationDto, onClick: () -> Unit) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp).clip(RoundedCornerShape(14.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(SoftBluePill),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("${c.brand ?: "Rental"} ${c.model ?: "Device"}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text("Contract ${c.contract_id.take(8)}", fontSize = 11.sp, color = TextMuted)
            }
            TextButton(onClick = onClick) { Text("Open", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue) }
        }
    }
}

@Composable
fun ChatThreadScreen(
    conversationId: String?,
    contractId: String?,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: ChatViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf("") }

    LaunchedEffect(conversationId, contractId) {
        when {
            !conversationId.isNullOrBlank() -> viewModel.open(conversationId)
            !contractId.isNullOrBlank() -> viewModel.openByContract(contractId)
        }
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.size - 1)
    }

    Scaffold(
        topBar = { DetailTopBar(title = "Chat", onBack = onBack) },
        containerColor = LightBg,
        bottomBar = {
            Surface(color = SurfaceWhite, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Message...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            viewModel.send(draft)
                            draft = ""
                        },
                        enabled = draft.isNotBlank() && !state.sending
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = BrandBlue)
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp)) {
            ErrorBanner(state.error) { viewModel.clearError() }
            if (state.messages.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Say hello to coordinate your handover.", fontSize = 12.sp, color = TextMuted)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    items(state.messages) { m -> MessageBubble(m) }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(m: MessageDto) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth(0.85f)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            if (!m.sender_name.isNullOrBlank()) {
                Text(m.sender_name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
            }
            Text(m.body, fontSize = 13.sp, color = TextDark)
        }
    }
}
