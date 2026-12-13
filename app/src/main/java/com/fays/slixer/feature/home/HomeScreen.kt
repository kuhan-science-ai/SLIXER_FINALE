package com.fays.slixer.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel
import com.fays.slixer.domain.model.Message
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class Sandbox { General, Anonymous }
private data class Destination(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private val generalDestinations = listOf(
    Destination("Direct messages", Icons.Default.ChatBubbleOutline), Destination("Global Chat", Icons.Default.Public),
    Destination("Groups", Icons.Default.Groups), Destination("Servers", Icons.Default.Forum),
)
private val anonymousDestinations = listOf(
    Destination("Discover", Icons.Default.PersonSearch), Destination("Anonymous chats", Icons.Default.ChatBubbleOutline),
    Destination("My profile", Icons.Default.Groups), Destination("Safety & privacy", Icons.Default.Settings),
)
private val previews = listOf(
    PreviewConversation("Mira", "That sounds like a plan!", "now", "M", true),
    PreviewConversation("Design crew", "Ari: added a new sketch", "4m", "D", true),
    PreviewConversation("Weekend makers", "You: see you Saturday", "18m", "W", false),
)
private data class PreviewConversation(val title: String, val preview: String, val time: String, val avatar: String, val unread: Boolean)
private data class PreviewMessage(val author: String, val time: String, val content: String, val avatar: String)

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val liveState by viewModel.state.collectAsState()
    var sandbox by rememberSaveable { mutableStateOf(Sandbox.General) }
    var destination by rememberSaveable { mutableStateOf("Direct messages") }
    var selectedConversation by rememberSaveable { mutableStateOf("Slixer Global Chat") }
    var draft by rememberSaveable { mutableStateOf("") }
    val liveMessages = liveState.messages.map { message -> PreviewMessage(if (message.senderId == liveState.accountId) "You" else message.senderLabel, if (message.pendingSend) "sending…" else java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(message.createdAtEpochMillis)), message.body, if (message.senderId == liveState.accountId) "Y" else message.senderLabel) }

    Scaffold(bottomBar = {
        NavigationBar {
            NavigationBarItem(selected = sandbox == Sandbox.General, onClick = { sandbox = Sandbox.General; destination = "Direct messages" },
                icon = { Icon(Icons.Default.Forum, null) }, label = { Text("General") })
            NavigationBarItem(selected = sandbox == Sandbox.Anonymous, onClick = { sandbox = Sandbox.Anonymous; destination = "Discover" },
                icon = { Icon(Icons.Default.PersonSearch, null) }, label = { Text("Anonymous") })
            NavigationBarItem(selected = false, onClick = { destination = "Settings" }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Settings") })
        }
    }) { insets ->
        Row(Modifier.fillMaxSize().padding(insets)) {
            Sidebar(sandbox, destination) { destination = it }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Header(sandbox, destination)
                if (sandbox == Sandbox.Anonymous) {
                    AnonymousPane(destination) { selectedConversation = it; destination = "Anonymous chats" }
                } else if (destination == "Direct messages" || destination == "Groups") {
                    Row(Modifier.fillMaxSize()) {
                        ConversationList(selectedConversation, onSelect = { selectedConversation = it }, modifier = Modifier.width(132.dp))
                        ChatPane(selectedConversation, liveMessages, draft, onDraft = { draft = it }, error = liveState.error, onSend = {
                            if (draft.isNotBlank()) { viewModel.send(draft); draft = "" }
                        }, modifier = Modifier.weight(1f))
                    }
                } else if (destination == "Voice rooms" || destination == "Video rooms") {
                    LiveCallPane(video = destination == "Video rooms", conversationId = liveState.conversationId)
                } else {
                    GeneralDestinationPane(destination)
                }
            }
        }
    }
}

@Composable
private fun Sidebar(sandbox: Sandbox, selected: String, onSelect: (String) -> Unit) {
    val destinations = if (sandbox == Sandbox.General) generalDestinations else anonymousDestinations
    Column(Modifier.width(76.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceVariant).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
            Text("S", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(18.dp))
        destinations.forEach { item ->
            val active = item.label == selected
            Column(Modifier.fillMaxWidth().clickable { onSelect(item.label) }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(if (active) 15.dp else 23.dp))
                    .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = .24f) else MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                    Icon(item.icon, item.label, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(item.label.substringBefore(' '), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = { onSelect("Voice rooms") }) { Icon(Icons.Default.Headphones, "Voice rooms") }
        IconButton(onClick = { onSelect("Video rooms") }) { Icon(Icons.Default.Videocam, "Video rooms") }
    }
}

@Composable
private fun Header(sandbox: Sandbox, destination: String) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = 12.dp, vertical = 12.dp)) {
        Text(if (sandbox == Sandbox.General) "GENERAL SPACE" else "ANONYMOUS SPACE", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(destination, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ConversationList(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxHeight().background(MaterialTheme.colorScheme.surface).padding(top = 4.dp)) {
        Text("MESSAGES", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        listOf(PreviewConversation("Slixer Global Chat", "Shared live room", "live", "#", false)).forEach { item ->
            Row(Modifier.fillMaxWidth().clickable { onSelect(item.title) }
                .background(if (selected == item.title) MaterialTheme.colorScheme.primary.copy(alpha = .12f) else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(item.avatar, 32)
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                        if (item.unread) BadgedBox(badge = { Badge() }) { Spacer(Modifier.size(4.dp)) }
                    }
                    Text(item.preview, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(item.time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text("PREVIEW DATA", Modifier.padding(10.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun ChatPane(
    title: String, messages: List<PreviewMessage>, draft: String,
    onDraft: (String) -> Unit, error: String?, onSend: () -> Unit, modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxHeight().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(title.take(1), 36); Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Text(if (error == null) "Live Supabase chat" else "Connecting…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text("⋯", style = MaterialTheme.typography.titleLarge)
        }
        Surface(Modifier.padding(horizontal = 10.dp).fillMaxWidth(), color = MaterialTheme.colorScheme.secondary.copy(alpha = .12f), shape = RoundedCornerShape(10.dp)) {
            Text(error ?: "Messages are shared with signed-in members.", Modifier.padding(9.dp), style = MaterialTheme.typography.labelSmall, color = if (error == null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp), verticalArrangement = Arrangement.Bottom) {
            items(messages) { message -> MessageRow(message) }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {}) { Icon(Icons.Default.Add, "Add attachment (preview)") }
            OutlinedTextField(value = draft, onValueChange = onDraft, modifier = Modifier.weight(1f),
                placeholder = { Text("Message $title") }, maxLines = 3, shape = RoundedCornerShape(18.dp))
            TextButton(onClick = onSend, enabled = draft.isNotBlank()) { Text("Send") }
        }
        Text("Realtime messages are enabled. Reply, reaction, and attachment tools are still in progress.", Modifier.padding(start = 12.dp, bottom = 8.dp),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MessageRow(message: PreviewMessage) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.Top) {
        Avatar(message.avatar, 36)
        Spacer(Modifier.width(9.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(message.author, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(8.dp)); Text(message.time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(message.content, style = MaterialTheme.typography.bodyMedium)
            Row {
                TextButton(onClick = {}) { Text("↩ Reply", style = MaterialTheme.typography.labelSmall) }
                TextButton(onClick = {}) { Text("☺ React", style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

@Composable
private fun Avatar(label: String, size: Int) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = .22f)), contentAlignment = Alignment.Center) {
        Text(label.take(1), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GeneralDestinationPane(destination: String) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        val items = when (destination) {
            "Global Chat" -> listOf("# lobby", "# introductions", "# share")
            "Servers" -> listOf("The Workshop", "Study Hall", "Little Garden")
            "Voice rooms", "Video rooms" -> listOf("Open room interface", "Permission and call provider required")
            else -> listOf("# general", "# announcements", "◖ voice lounge")
        }
        Text(destination, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        items.forEach { Text("•  $it", Modifier.fillMaxWidth().padding(vertical = 8.dp), style = MaterialTheme.typography.bodyLarge) }
        Text("Preview navigation. Server permissions and live conversations require a backend.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AnonymousPane(destination: String, onOpen: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text(if (destination == "Discover") "Find your kind of conversation" else destination, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text("Anonymous identity is kept separate from the General space. Profiles here never show real account details.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        when (destination) {
            "Discover" -> listOf("Curious minds", "Creative energy", "Quiet company").forEachIndexed { index, style ->
                Surface(Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onOpen("Anonymous ${index + 1}") }, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar((index + 1).toString(), 42); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) {
                            Text("Anonymous ${index + 1}", fontWeight = FontWeight.SemiBold); Text(style, style = MaterialTheme.typography.bodySmall)
                        }; Text("Connect")
                    }
                }
            }
            "Anonymous chats" -> listOf("Anonymous 1", "Anonymous 2").forEach { name -> TextButton(onClick = { onOpen(name) }) { Text("◉   $name       Open conversation") } }
            "Safety & privacy" -> listOf("Blocked profiles", "Report a concern", "Identity privacy").forEach { Text("•  $it", Modifier.padding(vertical = 10.dp)) }
            else -> Text("Your anonymous profile\n\nDisplay identity: Anonymous\nInterests and personality prompts are private until shared.")
        }
        Spacer(Modifier.weight(1f))
        Text("Matching is preview-only. No profile is real and no connection is made.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    }
}
