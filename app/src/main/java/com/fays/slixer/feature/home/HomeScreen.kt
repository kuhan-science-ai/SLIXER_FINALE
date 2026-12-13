package com.fays.slixer.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fays.slixer.domain.model.Message

private val AppBackground = Color(0xFF111216)
private val Panel = Color(0xFF1B1C22)
private val RaisedPanel = Color(0xFF25262E)
private val AccentBlue = Color(0xFF5865F2)
private val SecondaryText = Color(0xFF9B9DA7)
private val UnreadPurple = Color(0xFFB04AFF)

private enum class AppTab { Home, Notifications, You }
private data class ConversationPreview(val title: String, val subtitle: String, val time: String, val color: Color, val unread: Boolean = false)
private data class ChatMessage(val author: String, val time: String, val body: String, val mine: Boolean = false)

private val conversations = listOf(
    ConversationPreview("Mira", "That sounds like a plan!", "1min", AccentBlue, true),
    ConversationPreview("Design crew", "Ari: added a new sketch", "4min", UnreadPurple, true),
    ConversationPreview("Weekend makers", "You: see you Saturday", "today", Color(0xFFFF9C36)),
    ConversationPreview("Slixer Global Chat", "Open the shared live chat", "live", Color(0xFF34A9FF)),
    ConversationPreview("SPACE HOST", "Your room is ready", "today", Color(0xFF81858F)),
    ConversationPreview("Study Hall", "See you there", "today", Color(0xFF34A9FF)),
)

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel(), onSignOut: () -> Unit = {}) {
    val live by viewModel.state.collectAsState()
    var tab by rememberSaveable { mutableStateOf(AppTab.Home) }
    var openConversation by rememberSaveable { mutableStateOf<String?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }
    var callMode by rememberSaveable { mutableStateOf<String?>(null) }
    var showNewMessage by rememberSaveable { mutableStateOf(false) }
    val liveMessages = live.messages.map { row ->
        ChatMessage(
            author = if (row.senderId == live.accountId) "You" else row.senderLabel,
            time = if (row.pendingSend) "sending…" else java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(row.createdAtEpochMillis)),
            body = row.body,
            mine = row.senderId == live.accountId,
        )
    }
    val isGlobalChat = openConversation == "Slixer Global Chat"

    androidx.compose.material3.Scaffold(
        containerColor = AppBackground,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF18191F), contentColor = SecondaryText) {
                NavigationBarItem(selected = tab == AppTab.Home, onClick = { tab = AppTab.Home; openConversation = null },
                    icon = { Icon(Icons.Default.ChatBubbleOutline, null) }, label = { Text("Home") })
                NavigationBarItem(selected = tab == AppTab.Notifications, onClick = { tab = AppTab.Notifications; openConversation = null },
                    icon = { Icon(Icons.Default.Notifications, null) }, label = { Text("Notifications") })
                NavigationBarItem(selected = tab == AppTab.You, onClick = { tab = AppTab.You; openConversation = null },
                    icon = { Icon(Icons.Default.Person, null) }, label = { Text("You") })
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).background(AppBackground)) {
            when {
                tab == AppTab.You -> ProfileScreen(email = live.email, onSignOut = {
                    viewModel.signOut { result -> if (result.isSuccess) onSignOut() }
                })
                tab == AppTab.Notifications -> NotificationsScreen()
                callMode != null -> Column(Modifier.fillMaxSize().padding(16.dp)) {
                    IconButton(onClick = { callMode = null }) { Icon(Icons.Default.ArrowBack, "Back to chat") }
                    LiveCallPane(video = callMode == "video", conversationId = live.conversationId, onLeave = { callMode = null })
                }
                openConversation != null -> ChatScreen(
                    title = openConversation!!,
                    messages = if (isGlobalChat) liveMessages else emptyList(),
                    error = if (isGlobalChat) live.error else null,
                    draft = draft,
                    onDraft = { draft = it },
                    onBack = { openConversation = null },
                    onCall = { callMode = it },
                    onSend = {
                        if (isGlobalChat && draft.isNotBlank()) viewModel.send(draft)
                        draft = ""
                    },
                )
                else -> MessagesScreen(onOpen = { openConversation = it }, onNewMessage = { showNewMessage = true })
            }
            if (showNewMessage) {
                AlertDialog(
                    onDismissRequest = { showNewMessage = false },
                    containerColor = Panel,
                    title = { Text("New message") },
                    text = { Text("Choose Slixer Global Chat to start a live conversation. Direct messages will be available when contacts are connected.", color = SecondaryText) },
                    confirmButton = { TextButton(onClick = { showNewMessage = false; openConversation = "Slixer Global Chat" }) { Text("Open chat") } },
                    dismissButton = { TextButton(onClick = { showNewMessage = false }) { Text("Close") } },
                )
            }
        }
    }
}

@Composable
private fun MessagesScreen(onOpen: (String) -> Unit, onNewMessage: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Messages", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onNewMessage) { Icon(Icons.Default.Settings, "Settings", tint = SecondaryText) }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = "", onValueChange = {}, readOnly = true, singleLine = true,
                    modifier = Modifier.weight(1f).height(52.dp),
                    placeholder = { Text("Search or start a conversation", color = SecondaryText) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = SecondaryText) },
                    shape = RoundedCornerShape(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(20.dp), color = RaisedPanel, modifier = Modifier.clickable(onClick = onNewMessage)) {
                    Row(Modifier.padding(horizontal = 13.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(5.dp))
                        Text("Add Friends", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 15.dp, top = 17.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                listOf("Your story", "Mira", "Design", "Weekend", "Global").forEachIndexed { index, name ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(55.dp)) {
                        Box(Modifier.size(52.dp).clip(CircleShape).background(if (index == 0) AccentBlue else conversations[(index - 1).coerceAtLeast(0)].color).padding(3.dp).clip(CircleShape).background(Panel), contentAlignment = Alignment.Center) {
                            if (index == 0) Icon(Icons.Default.Add, "Add story", tint = Color.White)
                            else Text(name.take(1), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(name, style = MaterialTheme.typography.labelSmall, color = SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Text("ALL MESSAGES", Modifier.padding(start = 18.dp, bottom = 6.dp), style = MaterialTheme.typography.labelSmall, color = SecondaryText, fontWeight = FontWeight.SemiBold)
            LazyColumn(Modifier.fillMaxSize()) {
                items(conversations) { item -> ConversationRow(item, onClick = { onOpen(item.title) }) }
            }
        }
        FloatingActionButton(onClick = onNewMessage, modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp), containerColor = AccentBlue, contentColor = Color.White) {
            Icon(Icons.Default.Edit, "New message")
        }
    }
}

@Composable
private fun ConversationRow(item: ConversationPreview, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(item.color), contentAlignment = Alignment.Center) {
            Text(if (item.title == "Slixer Global Chat") "#" else item.title.take(1), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = if (item.unread) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(item.time, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
            if (item.unread) Box(Modifier.padding(top = 5.dp).size(8.dp).clip(CircleShape).background(UnreadPurple))
        }
    }
}

@Composable
private fun ChatScreen(
    title: String, messages: List<ChatMessage>, error: String?, draft: String,
    onDraft: (String) -> Unit, onBack: () -> Unit, onCall: (String) -> Unit, onSend: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(AppBackground)) {
        Row(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Box(Modifier.size(38.dp).clip(CircleShape).background(AccentBlue), contentAlignment = Alignment.Center) {
                Text(if (title == "Slixer Global Chat") "#" else title.take(1), color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (title == "Slixer Global Chat") "Live conversation" else "Preview conversation", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
            }
            IconButton(onClick = { onCall("voice") }) { Icon(Icons.Default.Phone, "Voice call", tint = SecondaryText) }
            IconButton(onClick = { onCall("video") }) { Icon(Icons.Default.Videocam, "Video call", tint = SecondaryText) }
            IconButton(onClick = {}) { Icon(Icons.Default.Search, "Search messages", tint = SecondaryText) }
        }
        if (error != null) Text(error, Modifier.fillMaxWidth().background(Color(0xFF4D2631)).padding(10.dp), color = Color(0xFFFFB8C4), style = MaterialTheme.typography.bodySmall)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 13.dp), verticalArrangement = Arrangement.Bottom) {
            item { Text("May 8, 2026", Modifier.fillMaxWidth().padding(vertical = 15.dp), color = SecondaryText, style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
            if (messages.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(66.dp).clip(CircleShape).background(AccentBlue), contentAlignment = Alignment.Center) { Icon(Icons.Default.Public, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
                        Spacer(Modifier.height(12.dp))
                        Text(if (title == "Slixer Global Chat") "Welcome to Slixer Global Chat" else "This is the start of your chat", fontWeight = FontWeight.Bold)
                        Text(if (title == "Slixer Global Chat") "Messages here are live for signed-in members." else "This conversation is a preview.", color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            items(messages) { message -> ChatMessageRow(message) }
        }
        Row(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {}) { Icon(Icons.Default.Add, "Add attachment", tint = SecondaryText) }
            OutlinedTextField(
                value = draft, onValueChange = onDraft, modifier = Modifier.weight(1f),
                placeholder = { Text("Message $title", maxLines = 1, color = SecondaryText) },
                shape = RoundedCornerShape(22.dp), maxLines = 3,
                trailingIcon = { Icon(Icons.Default.EmojiEmotions, "Emoji", tint = SecondaryText) },
            )
            if (draft.isBlank()) IconButton(onClick = {}) { Icon(Icons.Default.Mic, "Voice message", tint = SecondaryText) }
            else IconButton(onClick = onSend) { Icon(Icons.Default.Send, "Send message", tint = AccentBlue) }
        }
    }
}

@Composable
private fun ChatMessageRow(message: ChatMessage) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(if (message.mine) Color(0xFF5363E8) else Color(0xFF6267C9)), contentAlignment = Alignment.Center) {
            Text(message.author.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(message.author, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(7.dp)); Text(message.time, color = SecondaryText, style = MaterialTheme.typography.labelSmall)
            }
            Text(message.body, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE2E3E8))
        }
        IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, "Message options", tint = SecondaryText) }
    }
}

@Composable
private fun NotificationsScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Notifications", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("You're all caught up", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp)); Text("New messages and activity will show up here.", color = SecondaryText, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ProfileScreen(email: String?, onSignOut: () -> Unit) {
    var editDialog by rememberSaveable { mutableStateOf(false) }
    val displayName = email?.substringBefore('@')?.takeIf(String::isNotBlank) ?: "Slixer member"
    LazyColumn(Modifier.fillMaxSize().background(AppBackground)) {
        item {
            Box(Modifier.fillMaxWidth().height(180.dp).background(AccentBlue)) {
                Row(Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                    IconButton(onClick = {}) { Icon(Icons.Default.Public, "Nitro", tint = Color.White) }
                    IconButton(onClick = {}) { Icon(Icons.Default.Settings, "Settings", tint = Color.White) }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                Box(Modifier.padding(top = 0.dp).size(82.dp).clip(CircleShape).background(Color(0xFF454A57)), contentAlignment = Alignment.Center) {
                    Text(displayName.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text(displayName, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (!email.isNullOrBlank()) Text(email, color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                Button(onClick = { editDialog = true }, modifier = Modifier.fillMaxWidth().padding(top = 14.dp), colors = ButtonDefaults.buttonColors(containerColor = AccentBlue), shape = RoundedCornerShape(18.dp)) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(7.dp)); Text("Edit Profile")
                }
                Spacer(Modifier.height(18.dp))
                ProfileCard(title = "About Me") { Text("Add a little about yourself.", color = SecondaryText, style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(12.dp))
                ProfileCard(title = "Member Since") { Text("Slixer member", color = SecondaryText, style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(12.dp))
                ProfileCard(title = "Connections") {
                    Text("No connected accounts yet", color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = onSignOut, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB83B4B)), shape = RoundedCornerShape(16.dp)) {
                    Text("Sign out", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    if (editDialog) AlertDialog(
        onDismissRequest = { editDialog = false }, containerColor = Panel,
        title = { Text("Edit profile") }, text = { Text("Profile editing will be available soon.", color = SecondaryText) },
        confirmButton = { TextButton(onClick = { editDialog = false }) { Text("Okay") } },
    )
}

@Composable
private fun ProfileCard(title: String, content: @Composable () -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(9.dp)); content()
        }
    }
}
