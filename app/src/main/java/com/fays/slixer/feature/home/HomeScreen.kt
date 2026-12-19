package com.fays.slixer.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.GroupAdd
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
import androidx.compose.material3.OutlinedTextField
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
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

private val AppBackground = Color(0xFF313338)
private val Panel = Color(0xFF2B2D31)
private val RaisedPanel = Color(0xFF383A40)
private val AccentBlue = Color(0xFF5865F2)
private val SecondaryText = Color(0xFF949BA4)

private enum class AppTab { Messages, Friends, Notifications, You }
private data class ConversationPreview(val title: String, val subtitle: String, val time: String, val color: Color)
private data class ChatMessage(val author: String, val time: String, val body: String, val mine: Boolean = false)

private val conversations = listOf(ConversationPreview("Slixer Global Chat", "Shared live chat", "", Color(0xFF34A9FF)))

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel(), onSignOut: () -> Unit = {}) {
    val live by viewModel.state.collectAsState()
    val tabBackStack = remember { mutableStateListOf(AppTab.Messages) }
    val tab = tabBackStack.last()
    fun navigateToTab(destination: AppTab, clearToRoot: Boolean = false) {
        if (clearToRoot) {
            tabBackStack.clear()
            tabBackStack.add(destination)
        } else if (tab != destination) tabBackStack.add(destination)
    }
    var openConversation by rememberSaveable { mutableStateOf<String?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }
    var callMode by rememberSaveable { mutableStateOf<String?>(null) }
    var showNewMessage by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showNewMessage || callMode != null || openConversation != null || tabBackStack.size > 1) {
        when {
            showNewMessage -> showNewMessage = false
            callMode != null -> callMode = null
            openConversation != null -> openConversation = null
            tabBackStack.size > 1 -> tabBackStack.removeAt(tabBackStack.lastIndex)
        }
    }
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
            if (openConversation == null && callMode == null && tab != AppTab.Friends) {
                NavigationBar(containerColor = Color(0xFF18191F), contentColor = SecondaryText) {
                    NavigationBarItem(selected = tab == AppTab.Messages, onClick = { navigateToTab(AppTab.Messages, clearToRoot = true); openConversation = null },
                        icon = { Icon(Icons.Default.ChatBubbleOutline, null) }, label = { Text("Home") })
                    NavigationBarItem(selected = tab == AppTab.Notifications, onClick = { navigateToTab(AppTab.Notifications, clearToRoot = true); openConversation = null },
                        icon = { Icon(Icons.Default.Notifications, null) }, label = { Text("Notifications") })
                    NavigationBarItem(selected = tab == AppTab.You, onClick = { navigateToTab(AppTab.You, clearToRoot = true); openConversation = null },
                        icon = { Icon(Icons.Default.Person, null) }, label = { Text("You") })
                }
            }
        },
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding).background(AppBackground)) {
            if (tab != AppTab.You && callMode == null && openConversation == null) {
                ServerRail(
                    selected = tab == AppTab.Messages,
                    profileName = live.profile?.displayName ?: live.email?.substringBefore('@')?.takeIf(String::isNotBlank) ?: "Your profile",
                    profileSubtitle = if (live.accountId != null) "Online" else "Not signed in",
                    profileOnline = live.accountId != null,
                    onMessages = { navigateToTab(AppTab.Messages, clearToRoot = true); openConversation = null },
                    onFriends = { navigateToTab(AppTab.Friends); openConversation = null },
                    onProfile = { navigateToTab(AppTab.You); openConversation = null },
                )
            }
            Box(Modifier.weight(1f).fillMaxSize().background(AppBackground)) {
            when {
                live.accountId != null && live.profile == null && !live.loading -> ProfileSetupScreen(
                    saving = live.profileSaving,
                    error = live.profileError,
                    suggestedDisplayName = live.email?.substringBefore('@').orEmpty(),
                    onSave = viewModel::saveProfile,
                )
                tab == AppTab.You -> ProfileScreen(email = live.email, displayName = live.profile?.displayName, username = live.profile?.username, onSignOut = {
                    viewModel.signOut { result -> if (result.isSuccess) onSignOut() }
                })
                tab == AppTab.Notifications -> NotificationsScreen()
                tab == AppTab.Friends -> FriendsScreen(onBack = { if (tabBackStack.size > 1) tabBackStack.removeAt(tabBackStack.lastIndex) else navigateToTab(AppTab.Messages, clearToRoot = true) })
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
                else -> MessagesScreen(selectedTab = tab, error = live.error, loading = live.loading, onTab = { navigateToTab(it) }, onOpen = { openConversation = it }, onNewMessage = { showNewMessage = true }, onRetry = viewModel::retry)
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
}

@Composable
private fun ServerRail(selected: Boolean, profileName: String, profileSubtitle: String, profileOnline: Boolean, onMessages: () -> Unit, onFriends: () -> Unit, onProfile: () -> Unit) {
    // Keep the fixed rail width before height filling. fillMaxSize here would
    // claim the whole Row width and leave the messages pane with zero space.
    Column(Modifier.width(82.dp).fillMaxHeight().background(Color(0xFF111216)), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 8.dp, bottom = 10.dp).size(52.dp).clip(RoundedCornerShape(17.dp)).background(AccentBlue).clickable(onClick = onMessages), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.ChatBubbleOutline, "Messages", tint = Color.White, modifier = Modifier.size(27.dp))
            }
            Box(Modifier.width(56.dp).height(1.dp).background(Color(0xFF303036)))
            Spacer(Modifier.height(13.dp))
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF24252B)).clickable(onClick = onFriends), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.GroupAdd, "Friends and groups", tint = Color(0xFF58D68D))
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth().background(Color(0xFF1A1B20)).clickable(onClick = onProfile).padding(horizontal = 8.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(AccentBlue), contentAlignment = Alignment.Center) {
                Text(profileName.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                if (profileOnline) Box(Modifier.align(Alignment.BottomEnd).padding(1.dp).size(12.dp).clip(CircleShape).background(Color(0xFF23A55A)))
            }
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f)) {
                Text(profileName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(profileSubtitle, style = MaterialTheme.typography.labelSmall, color = SecondaryText, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MessagesScreen(selectedTab: AppTab, error: String?, loading: Boolean, onTab: (AppTab) -> Unit, onOpen: (String) -> Unit, onNewMessage: () -> Unit, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Panel)) {
    Column(Modifier.fillMaxSize().background(Panel)) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 26.dp, bottom = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (selectedTab == AppTab.Notifications) "Notifications" else "Messages", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onNewMessage) { Icon(Icons.Default.Settings, "Settings", tint = SecondaryText) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(15.dp), color = RaisedPanel, modifier = Modifier.size(54.dp).clickable { }) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Search, "Search messages", tint = Color.White, modifier = Modifier.size(26.dp)) }
            }
            Surface(shape = RoundedCornerShape(15.dp), color = RaisedPanel, modifier = Modifier.height(54.dp).clickable { onTab(AppTab.Notifications) }) {
                Row(Modifier.padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ChatBubbleOutline, null, tint = Color.White, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(9.dp))
                    Text("2", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Box(Modifier.padding(start = 10.dp).size(10.dp).clip(CircleShape).background(AccentBlue))
                }
            }
            Surface(shape = RoundedCornerShape(15.dp), color = RaisedPanel, modifier = Modifier.weight(1f).height(54.dp).clickable(onClick = onNewMessage)) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.GroupAdd, null, tint = Color.White, modifier = Modifier.size(23.dp)); Spacer(Modifier.width(8.dp))
                    Text("Add Friends", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            Surface(shape = RoundedCornerShape(15.dp), color = AccentBlue, modifier = Modifier.size(54.dp).clickable(onClick = onNewMessage)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, "New message", tint = Color.White, modifier = Modifier.size(31.dp)) }
            }
        }
        Text("ALL MESSAGES", Modifier.padding(start = 18.dp, top = 7.dp, bottom = 5.dp), style = MaterialTheme.typography.labelSmall, color = SecondaryText, fontWeight = FontWeight.SemiBold)
        if (error != null) {
            Surface(color = Color(0xFF492B33), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("Chat couldn't connect", fontWeight = FontWeight.SemiBold, color = Color.White)
                    Spacer(Modifier.height(4.dp)); Text(error, color = Color(0xFFFFCFD5), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onRetry) { Text("Try again", color = Color.White) }
                }
            }
        }
        if (loading && error == null) Text("Connecting to chat…", Modifier.padding(18.dp), color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        LazyColumn(Modifier.fillMaxSize().padding(top = 2.dp, bottom = 4.dp)) {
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
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(item.color), contentAlignment = Alignment.Center) {
            Text(if (item.title == "Slixer Global Chat") "#" else item.title.take(1), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(item.time, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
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
            Text(message.body, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFDBDEE1))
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
private fun FriendsScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Panel)) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 22.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back to messages") }
            Text("Friends", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            listOf("Online", "All", "Pending", "Blocked", "Add Friend").forEachIndexed { index, label ->
                Surface(color = if (index == 0) Color(0xFF3BA55D) else RaisedPanel, shape = RoundedCornerShape(11.dp)) {
                    Text(label, Modifier.padding(horizontal = 13.dp, vertical = 9.dp), style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Surface(color = RaisedPanel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("No friends online yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text("Your friends will show up here when they join Slixer.", color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ProfileSetupScreen(saving: Boolean, error: String?, suggestedDisplayName: String, onSave: (String, String) -> Unit) {
    var username by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf(suggestedDisplayName) }
    val usernameValid = username.removePrefix("@").matches(Regex("^[a-zA-Z0-9_.]{3,24}$"))
    val displayNameValid = displayName.trim().isNotEmpty() && displayName.trim().length <= 48
    Column(Modifier.fillMaxSize().background(AppBackground).padding(horizontal = 24.dp), verticalArrangement = Arrangement.Center) {
        Text("Set up your profile", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Choose a unique username and the display name people will see.", color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = username, onValueChange = { username = it.removePrefix("@") },
            label = { Text("Username") }, prefix = { Text("@", color = SecondaryText) },
            supportingText = { Text("3–24 characters: letters, numbers, _ or .") },
            isError = username.isNotEmpty() && !usernameValid,
            modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = displayName, onValueChange = { displayName = it },
            label = { Text("Display name") },
            supportingText = { Text("This can be any name, up to 48 characters.") },
            isError = displayName.isNotEmpty() && !displayNameValid,
            modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp)); Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = { onSave(username.removePrefix("@").lowercase(), displayName.trim()) }, enabled = usernameValid && displayNameValid && !saving, modifier = Modifier.fillMaxWidth()) {
            Text(if (saving) "Saving…" else "Continue")
        }
    }
}

@Composable
private fun ProfileScreen(email: String?, displayName: String?, username: String?, onSignOut: () -> Unit) {
    var editDialog by rememberSaveable { mutableStateOf(false) }
    val profileName = displayName?.takeIf(String::isNotBlank) ?: email?.substringBefore('@')?.takeIf(String::isNotBlank) ?: "Your profile"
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
                    Text(profileName.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text(profileName, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (!username.isNullOrBlank()) Text("@$username", color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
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
