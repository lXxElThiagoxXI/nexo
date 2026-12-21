package com.nexo.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// =====================================================================
//  NEXO — una super app: chats + historias + red social + videos
//  cortos + billetera/mini apps + canales. Todo en memoria (demo).
// =====================================================================

private val Brand = Color(0xFF5B4BFF)
private val Accent = Color(0xFF00C2A8)
private val AvatarBrush = Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFF00C2A8)))
private val RingBrush = Brush.sweepGradient(
    listOf(Color(0xFFFFC107), Color(0xFFF107A3), Color(0xFF7B2FF7), Color(0xFFFFC107))
)

private var idCounter = 1000L
private fun uid(): Long = idCounter++
private fun now(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
private fun fmt(d: Double): String = String.format(Locale.US, "%.2f", d)
private fun fmtSecs(s: Int): String = "%d:%02d".format(s / 60, s % 60)

private fun shareText(ctx: Context, text: String) {
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "$text — vía Nexo")
    }
    ctx.startActivity(Intent.createChooser(i, "Compartir"))
}

// ---------------------------------------------------------------------
//  Modelos
// ---------------------------------------------------------------------
class Msg(
    val text: String,
    val fromMe: Boolean,
    val kind: Kind = Kind.TEXT,
    val replyTo: String? = null,
    val time: String = now()
) {
    enum class Kind { TEXT, VOICE, POLL, LOCATION, STICKER }

    val id = uid()
    var reaction by mutableStateOf<String?>(null)
    var deleted by mutableStateOf(false)
    val votes = mutableStateListOf(0, 0, 0)
    var choice by mutableIntStateOf(-1)
}

fun Msg.preview(): String = if (deleted) "🚫 Mensaje eliminado" else when (kind) {
    Msg.Kind.TEXT -> text
    Msg.Kind.VOICE -> "🎤 Nota de voz $text"
    Msg.Kind.POLL -> "📊 $text"
    Msg.Kind.LOCATION -> "📍 Ubicación"
    Msg.Kind.STICKER -> text
}

class Chat(
    val id: Int,
    val name: String,
    val emoji: String,
    val isGroup: Boolean = false,
    msgs: List<Msg> = emptyList(),
    unread0: Int = 0,
    pinned0: Boolean = false
) {
    val messages = mutableStateListOf<Msg>().apply { addAll(msgs) }
    var unread by mutableIntStateOf(unread0)
    var pinned by mutableStateOf(pinned0)
    var muted by mutableStateOf(false)
    var typing by mutableStateOf(false)
    val last: Msg? get() = messages.lastOrNull()
}

class Story(
    val name: String,
    val emoji: String,
    val colors: List<Color>,
    val slides: List<Pair<String, String>>
) {
    var seen by mutableStateOf(false)
}

class Post(
    val author: String,
    val emoji: String,
    val caption: String,
    val art: List<Color>,
    val artEmoji: String,
    likes0: Int,
    val mine: Boolean = false
) {
    var liked by mutableStateOf(false)
    var likes by mutableIntStateOf(likes0)
    var saved by mutableStateOf(false)
    val comments = mutableStateListOf<String>()
    fun toggleLike() {
        liked = !liked
        likes += if (liked) 1 else -1
    }
}

class Reel(
    val user: String,
    val avatar: String,
    val caption: String,
    val music: String,
    val colors: List<Color>,
    val emoji: String,
    likes0: Int
) {
    var liked by mutableStateOf(false)
    var likes by mutableIntStateOf(likes0)
    var following by mutableStateOf(false)
    val comments = mutableStateListOf<String>()
    fun toggleLike() {
        liked = !liked
        likes += if (liked) 1 else -1
    }
}

class Channel(val name: String, val emoji: String, val subs: String) {
    var joined by mutableStateOf(false)
}

class MarketItem(val emoji: String, val name: String, val price: Double)

class Wallet {
    var balance by mutableDoubleStateOf(250.0)
    val history = mutableStateListOf("🎁 Bono de bienvenida  +\$250.00")
}

// ---------------------------------------------------------------------
//  Datos de ejemplo
// ---------------------------------------------------------------------
private val autoReplies = listOf(
    "Jaja, ok 😄", "Perfecto", "Te llamo en un rato", "Dale, de acuerdo 👍",
    "¿En serio? 😮", "Luego te cuento", "Genial!", "Estoy en una reunión, te escribo luego"
)

private val emojis = listOf(
    "😀", "😂", "🥰", "😎", "🤔", "😢", "😡", "👍", "👎", "🙏", "👏", "🔥",
    "🎉", "❤️", "💔", "🤝", "🙌", "😴", "🤯", "🥳", "😇", "🤩", "😭", "🙄",
    "🍕", "🍔", "☕", "⚽", "🎮", "🎧", "🚀", "🌈"
)

private fun sampleChats() = listOf(
    Chat(1, "Mamá", "👩", msgs = listOf(Msg("¿Ya comiste, hijo?", false, time = "09:12")), unread0 = 2, pinned0 = true),
    Chat(2, "Carlos", "⚽", msgs = listOf(Msg("¿Vamos al fútbol hoy?", false, time = "18:01"), Msg("Dale, a las 8", true, time = "18:03"))),
    Chat(3, "Equipo Trabajo", "💼", isGroup = true, msgs = listOf(Msg("Reunión mañana a las 10", false, time = "17:45")), unread0 = 5),
    Chat(4, "Ana", "🌸", msgs = listOf(Msg("Gracias por la ayuda 🙌", false, time = "Ayer"))),
    Chat(5, "Familia", "🏡", isGroup = true, msgs = listOf(Msg("Foto del domingo 📸", false, time = "Ayer")), unread0 = 1),
    Chat(6, "Pedro", "🎸", msgs = listOf(Msg("Te mando la canción luego", false, time = "Lun")))
)

private val stories = listOf(
    Story("Tu historia", "🙂", listOf(Color(0xFF5B4BFF), Color(0xFF00C2A8)), listOf("✨" to "Mi primer estado en Nexo")),
    Story("Carlos", "⚽", listOf(Color(0xFF11998E), Color(0xFF38EF7D)), listOf("⚽" to "Partido de hoy", "🏆" to "¡Ganamos!")),
    Story("Ana", "🌸", listOf(Color(0xFFFF9A9E), Color(0xFFFAD0C4)), listOf("🌸" to "Primavera", "☕" to "Café de la tarde", "📚" to "Leyendo")),
    Story("Pedro", "🎸", listOf(Color(0xFF4568DC), Color(0xFFB06AB3)), listOf("🎸" to "Ensayo", "🎶" to "Nueva canción")),
    Story("Lucía", "✈️", listOf(Color(0xFFFF8008), Color(0xFFFFC837)), listOf("✈️" to "Rumbo a Cartagena", "🏖️" to "Playa"))
)

private fun samplePosts() = listOf(
    Post("Lucía", "✈️", "Atardecer en el Caribe 🌅", listOf(Color(0xFFFF8008), Color(0xFFFFC837)), "🌅", 128),
    Post("Carlos", "⚽", "Domingo de fútbol con los parceros", listOf(Color(0xFF11998E), Color(0xFF38EF7D)), "⚽", 76),
    Post("Ana", "🌸", "Mi nuevo rincón de lectura 📚", listOf(Color(0xFFFF9A9E), Color(0xFFFAD0C4)), "📚", 203)
)

private fun sampleReels() = listOf(
    Reel("chef_sofi", "👩‍🍳", "Pasta en 5 minutos 🍝 #cocina", "Sonido original - chef_sofi", listOf(Color(0xFFFF512F), Color(0xFFDD2476)), "🍝", 12400),
    Reel("gamer_leo", "🎮", "Clutch imposible 😱 #gaming", "Beat Épico - Nexo Music", listOf(Color(0xFF1D2B64), Color(0xFFF8CDDA)), "🎮", 8800),
    Reel("viajera", "🌍", "Mejor playa de Colombia 🏝️", "Verano Eterno - DJ Mar", listOf(Color(0xFF00B4DB), Color(0xFF0083B0)), "🏝️", 25100),
    Reel("gatito_tv", "🐱", "Mi gato tiene su propio ritmo 😹", "Miau Remix", listOf(Color(0xFF834D9B), Color(0xFFD04ED6)), "🐱", 40200)
)

private val channelList = listOf(
    Channel("Noticias Tech", "📰", "120K"),
    Channel("Memes del Día", "😂", "980K"),
    Channel("Recetas Express", "🍳", "45K"),
    Channel("Fútbol en Vivo", "⚽", "310K")
)

private val market = listOf(
    MarketItem("🎧", "Audífonos", 35.0),
    MarketItem("📱", "Funda", 12.5),
    MarketItem("🧢", "Gorra", 18.0),
    MarketItem("☕", "Termo", 22.0)
)

// ---------------------------------------------------------------------
//  Tema
// ---------------------------------------------------------------------
@Composable
fun NexoTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) darkColorScheme(
        primary = Color(0xFF8C82FF),
        background = Color(0xFF0F0F14),
        surface = Color(0xFF1E1E26),
        surfaceVariant = Color(0xFF2A2A35),
        primaryContainer = Color(0xFF3B3699),
        onPrimaryContainer = Color.White
    ) else lightColorScheme(
        primary = Brand,
        background = Color(0xFFF4F4FA),
        surface = Color.White,
        surfaceVariant = Color(0xFFEAEAF3),
        primaryContainer = Color(0xFFE3E0FF),
        onPrimaryContainer = Color(0xFF1B1B1F)
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

// ---------------------------------------------------------------------
//  Activity y raíz de la app
// ---------------------------------------------------------------------
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent { NexoApp() }
    }
}

@Composable
fun NexoApp() {
    var dark by remember { mutableStateOf(false) }
    val chats = remember { sampleChats() }
    val posts = remember { mutableStateListOf<Post>().apply { addAll(samplePosts()) } }
    val reels = remember { sampleReels() }
    val wallet = remember { Wallet() }
    var tab by remember { mutableIntStateOf(0) }
    var openChatId by remember { mutableStateOf<Int?>(null) }
    var story by remember { mutableStateOf<Story?>(null) }
    var profileName by remember { mutableStateOf("Tú") }

    NexoTheme(dark) {
        val openChat = chats.firstOrNull { it.id == openChatId }

        BackHandler(enabled = story != null || openChat != null) {
            if (story != null) story = null else openChatId = null
        }

        Box(Modifier.fillMaxSize()) {
            if (openChat != null) {
                ChatScreen(openChat) { openChatId = null }
            } else {
                val totalUnread = chats.sumOf { it.unread }
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        NavigationBar {
                            val items: List<Pair<String, ImageVector>> = listOf(
                                "Chats" to Icons.Default.Email,
                                "Social" to Icons.Default.Home,
                                "Videos" to Icons.Default.PlayArrow,
                                "Descubrir" to Icons.Default.Star,
                                "Perfil" to Icons.Default.Person
                            )
                            items.forEachIndexed { i, (label, icon) ->
                                NavigationBarItem(
                                    selected = tab == i,
                                    onClick = { tab = i },
                                    label = { Text(label, fontSize = 11.sp) },
                                    icon = {
                                        if (i == 0 && totalUnread > 0) {
                                            BadgedBox(badge = { Badge { Text("$totalUnread") } }) {
                                                Icon(icon, label)
                                            }
                                        } else Icon(icon, label)
                                    }
                                )
                            }
                        }
                    }
                ) { pad ->
                    Box(Modifier.padding(pad).fillMaxSize()) {
                        when (tab) {
                            0 -> ChatListScreen(chats) { openChatId = it.id }
                            1 -> FeedScreen(posts, profileName) { story = it }
                            2 -> ReelsScreen(reels)
                            3 -> DiscoverScreen(wallet, chats)
                            else -> ProfileScreen(
                                profileName, { profileName = it }, dark, { dark = it }, chats, posts
                            )
                        }
                    }
                }
            }
            story?.let { StoryViewer(it) { story = null } }
        }
    }
}

// ---------------------------------------------------------------------
//  Componentes comunes
// ---------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexoTopBar(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Brand,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        ),
        actions = actions
    )
}

@Composable
fun Avatar(emoji: String, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(AvatarBrush),
        contentAlignment = Alignment.Center
    ) { Text(emoji, fontSize = (size.value * 0.5f).sp) }
}

@Composable
fun StoryBubble(story: Story, onClick: () -> Unit) {
    val ring: Brush = if (story.seen) SolidColor(Color.Gray) else RingBrush
    Column(
        Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(68.dp).border(3.dp, ring, CircleShape).padding(5.dp)) {
            Avatar(story.emoji, 58.dp)
        }
        Text(story.name, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
    }
}

// ---------------------------------------------------------------------
//  CHATS (estilo WhatsApp/Telegram: fijar, silenciar, carpetas, búsqueda)
// ---------------------------------------------------------------------
@Composable
fun ChatListScreen(chats: List<Chat>, onOpen: (Chat) -> Unit) {
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var filter by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        NexoTopBar("Nexo") {
            IconButton(onClick = { searching = !searching; query = "" }) {
                Icon(Icons.Default.Search, "Buscar")
            }
        }
        if (searching) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar chats…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            )
        }
        Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todos", "No leídos", "Grupos").forEachIndexed { i, label ->
                FilterChip(selected = filter == i, onClick = { filter = i }, label = { Text(label) })
            }
        }
        val shown = chats.filter { c ->
            (query.isBlank() || c.name.contains(query, ignoreCase = true)) &&
                when (filter) {
                    1 -> c.unread > 0
                    2 -> c.isGroup
                    else -> true
                }
        }.sortedByDescending { it.pinned }

        LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.id }) { chat ->
                ChatRow(chat) { onOpen(chat) }
                HorizontalDivider(Modifier.padding(start = 80.dp), color = Color.Gray.copy(alpha = 0.2f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatRow(chat: Chat, onClick: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(chat.emoji, 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row {
                    Text(chat.name, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Text(
                        chat.last?.time ?: "", fontSize = 12.sp,
                        color = if (chat.unread > 0) Accent else Color.Gray
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (chat.typing) {
                        Text("escribiendo…", color = Accent, modifier = Modifier.weight(1f))
                    } else {
                        Text(
                            chat.last?.preview() ?: "", color = Color.Gray, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                        )
                    }
                    if (chat.pinned) Text("📌", fontSize = 12.sp)
                    if (chat.muted) Text("🔕", fontSize = 12.sp)
                    if (chat.unread > 0) Badge(containerColor = Accent) { Text("${chat.unread}") }
                }
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(if (chat.pinned) "Desfijar" else "Fijar") },
                onClick = { chat.pinned = !chat.pinned; menu = false }
            )
            DropdownMenuItem(
                text = { Text(if (chat.muted) "Activar sonido" else "Silenciar") },
                onClick = { chat.muted = !chat.muted; menu = false }
            )
            DropdownMenuItem(
                text = { Text(if (chat.unread > 0) "Marcar como leído" else "Marcar como no leído") },
                onClick = { chat.unread = if (chat.unread > 0) 0 else 1; menu = false }
            )
        }
    }
}

// ---------------------------------------------------------------------
//  Conversación (reacciones, responder, voz, encuestas, ubicación,
//  stickers, emojis, escribiendo…, llamadas)
// ---------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(chat: Chat, onBack: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<Msg?>(null) }
    var showEmoji by remember { mutableStateOf(false) }
    var attach by remember { mutableStateOf(false) }
    var topMenu by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var secs by remember { mutableIntStateOf(0) }
    var calling by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { chat.unread = 0 }
    LaunchedEffect(chat.messages.size, chat.typing) {
        if (chat.messages.isNotEmpty()) listState.animateScrollToItem(chat.messages.lastIndex)
    }
    LaunchedEffect(recording) {
        secs = 0
        while (recording) {
            delay(1000)
            secs++
        }
    }

    fun send(text: String, kind: Msg.Kind = Msg.Kind.TEXT) {
        chat.messages.add(Msg(text, true, kind, replyTo?.preview()))
        replyTo = null
        scope.launch {
            delay(700)
            chat.typing = true
            delay(1600)
            chat.typing = false
            val reply = when (kind) {
                Msg.Kind.POLL -> "Voto por el Sí 😄"
                Msg.Kind.LOCATION -> "Ya voy para allá 🚶"
                Msg.Kind.VOICE -> "Jaja, escuché tu audio 😂"
                else -> autoReplies.random()
            }
            chat.messages.add(Msg(reply, false))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás", tint = Color.White)
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(chat.emoji, 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(chat.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                when {
                                    chat.typing -> "escribiendo…"
                                    chat.isGroup -> "Grupo • 5 miembros"
                                    else -> "en línea"
                                },
                                color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { calling = true }) {
                        Icon(Icons.Default.Phone, "Llamar", tint = Color.White)
                    }
                    Box {
                        IconButton(onClick = { topMenu = true }) {
                            Icon(Icons.Default.MoreVert, "Más", tint = Color.White)
                        }
                        DropdownMenu(expanded = topMenu, onDismissRequest = { topMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (chat.muted) "Activar sonido" else "Silenciar") },
                                onClick = { chat.muted = !chat.muted; topMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Vaciar chat") },
                                onClick = { chat.messages.clear(); topMenu = false }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Brand)
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).consumeWindowInsets(pad).imePadding().fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(chat.messages, key = { it.id }) { m ->
                    Bubble(m, onReply = { msg -> replyTo = msg }, onDelete = { msg -> msg.deleted = true })
                }
                if (chat.typing) {
                    item { Text("escribiendo…", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(4.dp)) }
                }
            }

            replyTo?.let { r ->
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("↩️ ${r.preview()}", maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("✕", modifier = Modifier.clickable { replyTo = null }.padding(8.dp))
                }
            }

            if (recording) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🔴 Grabando ${fmtSecs(secs)}", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { recording = false }) { Text("Cancelar") }
                    Button(onClick = {
                        send(fmtSecs(secs), Msg.Kind.VOICE)
                        recording = false
                    }) { Text("Enviar") }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showEmoji = !showEmoji }) { Text("😊", fontSize = 22.sp) }
                            TextField(
                                value = input,
                                onValueChange = { input = it },
                                placeholder = { Text("Mensaje") },
                                modifier = Modifier.weight(1f),
                                maxLines = 4,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                )
                            )
                            Box {
                                IconButton(onClick = { attach = true }) { Icon(Icons.Default.Add, "Adjuntar") }
                                DropdownMenu(expanded = attach, onDismissRequest = { attach = false }) {
                                    DropdownMenuItem(text = { Text("📍 Ubicación") }, onClick = {
                                        send("Mi ubicación", Msg.Kind.LOCATION); attach = false
                                    })
                                    DropdownMenuItem(text = { Text("📊 Encuesta") }, onClick = {
                                        send("¿Pizza esta noche?", Msg.Kind.POLL); attach = false
                                    })
                                    DropdownMenuItem(text = { Text("😎 Sticker") }, onClick = {
                                        send(listOf("😎", "🥳", "🔥", "🐱", "🤖").random(), Msg.Kind.STICKER); attach = false
                                    })
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    FloatingActionButton(
                        onClick = {
                            if (input.isNotBlank()) {
                                send(input.trim())
                                input = ""
                            } else recording = true
                        },
                        containerColor = Brand,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.size(50.dp)
                    ) {
                        if (input.isBlank()) Text("🎤", fontSize = 22.sp)
                        else Icon(Icons.AutoMirrored.Filled.Send, "Enviar")
                    }
                }
            }

            if (showEmoji) {
                LazyVerticalGrid(columns = GridCells.Fixed(8), modifier = Modifier.height(170.dp)) {
                    items(emojis) { e ->
                        Text(
                            e, fontSize = 26.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.clickable { input += e }.padding(6.dp)
                        )
                    }
                }
            }
        }
    }

    if (calling) {
        AlertDialog(
            onDismissRequest = { calling = false },
            title = { Text("📞 Llamando a ${chat.name}…") },
            text = { Text("Esperando respuesta") },
            confirmButton = { TextButton(onClick = { calling = false }) { Text("Colgar") } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Bubble(msg: Msg, onReply: (Msg) -> Unit, onDelete: (Msg) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.fromMe) Alignment.End else Alignment.Start
    ) {
        Box {
            Surface(
                color = if (msg.fromMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(
                    topStart = 14.dp, topEnd = 14.dp,
                    bottomStart = if (msg.fromMe) 14.dp else 3.dp,
                    bottomEnd = if (msg.fromMe) 3.dp else 14.dp
                ),
                shadowElevation = 1.dp,
                modifier = Modifier.widthIn(max = 290.dp)
                    .combinedClickable(onClick = {}, onLongClick = { menu = true })
            ) {
                Column(Modifier.padding(8.dp)) {
                    msg.replyTo?.let { q ->
                        Box(
                            Modifier.padding(bottom = 4.dp)
                                .background(Accent.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                                .padding(6.dp)
                        ) { Text(q, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    }
                    if (msg.deleted) {
                        Text("🚫 Mensaje eliminado", fontStyle = FontStyle.Italic, color = Color.Gray)
                    } else {
                        when (msg.kind) {
                            Msg.Kind.TEXT -> Text(msg.text, fontSize = 16.sp)
                            Msg.Kind.STICKER -> Text(msg.text, fontSize = 64.sp)
                            Msg.Kind.LOCATION -> Column {
                                Box(
                                    Modifier.size(width = 200.dp, height = 100.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFCFE8CF)),
                                    contentAlignment = Alignment.Center
                                ) { Text("📍", fontSize = 36.sp) }
                                Text("Mi ubicación actual", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                            }
                            Msg.Kind.VOICE -> {
                                var playing by remember { mutableStateOf(false) }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (playing) "⏸️" else "▶️", fontSize = 22.sp,
                                        modifier = Modifier.clickable { playing = !playing }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        listOf(8, 14, 20, 12, 24, 16, 10, 18, 22, 12, 8, 14).forEach { h ->
                                            Box(
                                                Modifier.padding(horizontal = 1.dp).width(3.dp).height(h.dp)
                                                    .clip(CircleShape)
                                                    .background(if (playing) Accent else Color.Gray)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(msg.text, fontSize = 12.sp)
                                }
                            }
                            Msg.Kind.POLL -> Column(Modifier.widthIn(min = 220.dp)) {
                                Text("📊 ${msg.text}", fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                val total = msg.votes.sum().coerceAtLeast(1)
                                listOf("Sí", "No", "Tal vez").forEachIndexed { i, option ->
                                    Column(
                                        Modifier.padding(vertical = 3.dp).clickable {
                                            if (msg.choice == -1) {
                                                msg.votes[i] = msg.votes[i] + 1
                                                msg.choice = i
                                            }
                                        }
                                    ) {
                                        Row {
                                            Text(option + if (msg.choice == i) " ✓" else "", modifier = Modifier.weight(1f))
                                            Text("${msg.votes[i]}")
                                        }
                                        LinearProgressIndicator(
                                            progress = { msg.votes[i] / total.toFloat() },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                        Text(msg.time, fontSize = 11.sp, color = Color.Gray)
                        if (msg.fromMe) Text(" ✓✓", fontSize = 11.sp, color = Color(0xFF34B7F1))
                    }
                }
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                Row {
                    listOf("👍", "❤️", "😂", "😮", "😢", "🙏").forEach { e ->
                        Text(
                            e, fontSize = 26.sp,
                            modifier = Modifier.clickable { msg.reaction = e; menu = false }.padding(6.dp)
                        )
                    }
                }
                DropdownMenuItem(text = { Text("↩️ Responder") }, onClick = { onReply(msg); menu = false })
                DropdownMenuItem(text = { Text("📋 Copiar") }, onClick = {
                    clipboard.setText(AnnotatedString(msg.text)); menu = false
                })
                if (msg.fromMe) {
                    DropdownMenuItem(text = { Text("🗑️ Eliminar") }, onClick = { onDelete(msg); menu = false })
                }
            }
        }
        msg.reaction?.let { r ->
            Surface(
                shape = CircleShape, shadowElevation = 2.dp,
                modifier = Modifier.offset(y = (-6).dp).padding(horizontal = 8.dp)
            ) { Text(r, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) }
        }
    }
}

// ---------------------------------------------------------------------
//  SOCIAL (estilo Instagram/Facebook): historias, publicaciones, likes,
//  comentarios, guardar, compartir
// ---------------------------------------------------------------------
@Composable
fun FeedScreen(posts: SnapshotStateList<Post>, myName: String, onStory: (Story) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    var commentsFor by remember { mutableStateOf<Post?>(null) }

    Column(Modifier.fillMaxSize()) {
        NexoTopBar("Social") {
            IconButton(onClick = { creating = true }) { Icon(Icons.Default.Add, "Publicar") }
            IconButton(onClick = {}) { Icon(Icons.Default.Notifications, "Notificaciones") }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(stories) { s ->
                        StoryBubble(s) { s.seen = true; onStory(s) }
                    }
                }
            }
            items(posts) { p -> PostCard(p) { commentsFor = p } }
        }
    }

    if (creating) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("Nueva publicación") },
            text = {
                OutlinedTextField(text, { text = it }, placeholder = { Text("¿Qué estás pensando?") })
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) {
                        posts.add(
                            0,
                            Post(
                                myName, "🙂", text.trim(),
                                listOf(Color(0xFF7B2FF7), Color(0xFF00C2A8)), "✨", 0, mine = true
                            )
                        )
                        creating = false
                    }
                }) { Text("Publicar") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Cancelar") } }
        )
    }
    commentsFor?.let { p -> CommentsSheet(p.comments) { commentsFor = null } }
}

@Composable
fun PostCard(p: Post, onComments: () -> Unit) {
    var showHeart by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    LaunchedEffect(showHeart) {
        if (showHeart) {
            delay(700)
            showHeart = false
        }
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(p.emoji, 36.dp)
            Spacer(Modifier.width(10.dp))
            Text(p.author, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("⋯", fontSize = 20.sp)
        }
        Box(
            Modifier.fillMaxWidth().height(300.dp)
                .background(Brush.linearGradient(p.art))
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        if (!p.liked) p.toggleLike()
                        showHeart = true
                    })
                },
            contentAlignment = Alignment.Center
        ) {
            Text(p.artEmoji, fontSize = 120.sp)
            AnimatedVisibility(showHeart, enter = scaleIn() + fadeIn(), exit = fadeOut()) {
                Text("❤️", fontSize = 90.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { p.toggleLike() }) {
                Icon(
                    if (p.liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Me gusta",
                    tint = if (p.liked) Color.Red else LocalContentColor.current
                )
            }
            IconButton(onClick = onComments) { Text("💬", fontSize = 22.sp) }
            IconButton(onClick = { shareText(ctx, "${p.author}: ${p.caption}") }) {
                Icon(Icons.Default.Share, "Compartir")
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { p.saved = !p.saved }) { Text(if (p.saved) "🔖" else "📑", fontSize = 22.sp) }
        }
        Text("${p.likes} Me gusta", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
        Text("${p.author}  ${p.caption}", modifier = Modifier.padding(horizontal = 12.dp))
        Text(
            "Ver ${p.comments.size} comentarios", color = Color.Gray,
            modifier = Modifier.clickable(onClick = onComments).padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(comments: SnapshotStateList<String>, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text("Comentarios", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 16.dp))
        LazyColumn(Modifier.heightIn(max = 300.dp).padding(16.dp)) {
            if (comments.isEmpty()) item { Text("Sé el primero en comentar", color = Color.Gray) }
            items(comments) { c -> Text("🙂 $c", modifier = Modifier.padding(vertical = 4.dp)) }
        }
        Row(
            Modifier.padding(12.dp).navigationBarsPadding().imePadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text("Añade un comentario") },
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                if (text.isNotBlank()) {
                    comments.add(text.trim())
                    text = ""
                }
            }) { Icon(Icons.AutoMirrored.Filled.Send, "Enviar", tint = Brand) }
        }
    }
}

@Composable
fun StoryViewer(story: Story, onClose: () -> Unit) {
    var idx by remember { mutableIntStateOf(0) }
    val progress = remember(idx) { Animatable(0f) }
    LaunchedEffect(idx) {
        progress.animateTo(1f, tween(3500, easing = LinearEasing))
        if (idx < story.slides.lastIndex) idx++ else onClose()
    }
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(story.colors))
            .pointerInput(idx) {
                detectTapGestures(onTap = { offset ->
                    if (offset.x < size.width / 2) {
                        if (idx > 0) idx--
                    } else {
                        if (idx < story.slides.lastIndex) idx++ else onClose()
                    }
                })
            }
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                story.slides.indices.forEach { i ->
                    LinearProgressIndicator(
                        progress = { if (i < idx) 1f else if (i == idx) progress.value else 0f },
                        modifier = Modifier.weight(1f).height(3.dp),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.35f)
                    )
                }
            }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(story.emoji, 36.dp)
                Spacer(Modifier.width(8.dp))
                Text(story.name, color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("✕", color = Color.White, fontSize = 22.sp, modifier = Modifier.clickable { onClose() }.padding(8.dp))
            }
        }
        Text(story.slides[idx].first, fontSize = 160.sp, modifier = Modifier.align(Alignment.Center))
        Text(
            story.slides[idx].second, color = Color.White, fontSize = 22.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp, start = 24.dp, end = 24.dp)
        )
    }
}

// ---------------------------------------------------------------------
//  VIDEOS CORTOS (estilo TikTok): scroll vertical, doble toque = like,
//  seguir, comentarios, compartir
// ---------------------------------------------------------------------
@Composable
fun ReelsScreen(reels: List<Reel>) {
    val pager = rememberPagerState { reels.size }
    var commentsFor by remember { mutableStateOf<Reel?>(null) }
    VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
        ReelPage(reels[page]) { commentsFor = reels[page] }
    }
    commentsFor?.let { r -> CommentsSheet(r.comments) { commentsFor = null } }
}

@Composable
fun ReelPage(r: Reel, onComments: () -> Unit) {
    var paused by remember { mutableStateOf(false) }
    var heart by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val t = rememberInfiniteTransition(label = "reel")
    val pulse by t.animateFloat(
        1f, 1.25f,
        infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val spin by t.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "spin"
    )
    LaunchedEffect(heart) {
        if (heart) {
            delay(700)
            heart = false
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(r.colors))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { paused = !paused },
                    onDoubleTap = {
                        if (!r.liked) r.toggleLike()
                        heart = true
                    }
                )
            }
    ) {
        Text(
            "Para ti", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp)
        )
        Text(
            r.emoji, fontSize = 140.sp,
            modifier = Modifier.align(Alignment.Center).scale(if (paused) 1f else pulse)
        )
        if (paused) {
            Text("⏸️", fontSize = 64.sp, modifier = Modifier.align(Alignment.Center))
        }
        AnimatedVisibility(
            heart, modifier = Modifier.align(Alignment.Center),
            enter = scaleIn() + fadeIn(), exit = fadeOut()
        ) { Text("❤️", fontSize = 110.sp) }

        Column(
            Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box {
                Avatar(r.avatar, 48.dp)
                Box(
                    Modifier.align(Alignment.BottomCenter).offset(y = 8.dp).size(20.dp)
                        .clip(CircleShape)
                        .background(if (r.following) Accent else Color.Red)
                        .clickable { r.following = !r.following },
                    contentAlignment = Alignment.Center
                ) { Text(if (r.following) "✓" else "+", color = Color.White, fontSize = 12.sp) }
            }
            Spacer(Modifier.height(4.dp))
            ReelAction(if (r.liked) "❤️" else "🤍", "${r.likes}") { r.toggleLike() }
            ReelAction("💬", "${r.comments.size}", onComments)
            ReelAction("↗️", "Compartir") { shareText(ctx, "@${r.user}: ${r.caption}") }
            Text("🎵", fontSize = 28.sp, modifier = Modifier.rotate(if (paused) 0f else spin))
        }

        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 24.dp, end = 90.dp)
        ) {
            Text("@${r.user}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(r.caption, color = Color.White)
            Text("🎵 ${r.music}", color = Color.White, fontSize = 13.sp, maxLines = 1)
        }
    }
}

@Composable
fun ReelAction(icon: String, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(icon, fontSize = 32.sp)
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

// ---------------------------------------------------------------------
//  DESCUBRIR (estilo WeChat/Telegram): billetera, mini apps, mercado,
//  canales
// ---------------------------------------------------------------------
@Composable
fun DiscoverScreen(wallet: Wallet, chats: List<Chat>) {
    var dialog by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        NexoTopBar("Descubrir")
        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Brand)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Saldo Nexo Pay", color = Color.White.copy(alpha = 0.8f))
                        Text(
                            "\$${fmt(wallet.balance)}", fontSize = 34.sp,
                            fontWeight = FontWeight.Bold, color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val btn = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.2f), contentColor = Color.White
                            )
                            Button(onClick = { dialog = "send" }, colors = btn, modifier = Modifier.weight(1f)) { Text("💸 Enviar", maxLines = 1) }
                            Button(onClick = { dialog = "scan" }, colors = btn, modifier = Modifier.weight(1f)) { Text("🔳 Mi QR", maxLines = 1) }
                            Button(onClick = {
                                wallet.balance += 50
                                wallet.history.add(0, "➕ Recarga  +\$50.00")
                            }, colors = btn, modifier = Modifier.weight(1f)) { Text("➕ \$50", maxLines = 1) }
                        }
                    }
                }
            }
            item {
                Text("Mini apps", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(
                        Triple("🎮", "Juego", "game"),
                        Triple("🔳", "Mi QR", "scan"),
                        Triple("📍", "Cerca de mí", "nearby")
                    ).forEach { (e, l, key) ->
                        Column(
                            Modifier.clickable { dialog = key }.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.size(60.dp).clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) { Text(e, fontSize = 28.sp) }
                            Text(l, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
            item {
                Text("Mercado", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(market) { m ->
                        Card(Modifier.width(130.dp)) {
                            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(m.emoji, fontSize = 40.sp)
                                Text(m.name, fontWeight = FontWeight.SemiBold)
                                Text("\$${fmt(m.price)}", color = Accent, fontWeight = FontWeight.Bold)
                                Button(onClick = {
                                    if (wallet.balance >= m.price) {
                                        wallet.balance -= m.price
                                        wallet.history.add(0, "🛍️ ${m.name}  -\$${fmt(m.price)}")
                                    } else dialog = "nofunds"
                                }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("Comprar") }
                            }
                        }
                    }
                }
            }
            item { Text("Canales", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
            items(channelList) { ch ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(ch.emoji, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ch.name, fontWeight = FontWeight.SemiBold)
                        Text("${ch.subs} suscriptores", color = Color.Gray, fontSize = 12.sp)
                    }
                    if (ch.joined) {
                        OutlinedButton(onClick = { ch.joined = false }) { Text("Suscrito ✓") }
                    } else {
                        Button(onClick = { ch.joined = true }) { Text("Unirme") }
                    }
                }
            }
            item {
                Text("Movimientos", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(6.dp))
                wallet.history.take(6).forEach { Text(it, modifier = Modifier.padding(vertical = 2.dp)) }
            }
        }
    }

    when (dialog) {
        "send" -> SendMoneyDialog(wallet, chats) { dialog = null }
        "scan" -> QrDialog { dialog = null }
        "game" -> GameDialog { dialog = null }
        "nearby" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("📍 Cerca de ti") },
            text = {
                Column {
                    listOf("🧑 Sofía · 120 m", "👨 Diego · 300 m", "👩 Valentina · 450 m").forEach {
                        Text(it, modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("Cerrar") } }
        )
        "nofunds" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Saldo insuficiente") },
            text = { Text("Recarga tu billetera para comprar.") },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("OK") } }
        )
        else -> {}
    }
}

@Composable
fun SendMoneyDialog(wallet: Wallet, chats: List<Chat>, onDismiss: () -> Unit) {
    val people = chats.filter { !it.isGroup }
    var to by remember { mutableStateOf(people.first()) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enviar dinero") },
        text = {
            Column {
                people.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clickable { to = c },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = to == c, onClick = { to = c })
                        Text("${c.emoji} ${c.name}")
                    }
                }
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("Monto") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                error?.let { Text(it, color = Color.Red) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = amount.toDoubleOrNull()
                if (a == null || a <= 0) {
                    error = "Monto inválido"
                } else if (a > wallet.balance) {
                    error = "Saldo insuficiente"
                } else {
                    wallet.balance -= a
                    wallet.history.add(0, "💸 Enviado a ${to.name}  -\$${fmt(a)}")
                    to.messages.add(Msg("💸 Te envié \$${fmt(a)}", true))
                    onDismiss()
                }
            }) { Text("Enviar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun QrDialog(onDismiss: () -> Unit) {
    val cells = remember {
        val rnd = java.util.Random(42)
        List(100) { rnd.nextBoolean() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mi código QR") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.background(Color.White).padding(8.dp)) {
                    Column {
                        repeat(10) { r ->
                            Row {
                                repeat(10) { c ->
                                    Box(
                                        Modifier.size(20.dp)
                                            .background(if (cells[r * 10 + c]) Color.Black else Color.White)
                                    )
                                }
                            }
                        }
                    }
                }
                Text("Muestra este código para recibir pagos", modifier = Modifier.padding(top = 8.dp), fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
fun GameDialog(onDismiss: () -> Unit) {
    var score by remember { mutableIntStateOf(0) }
    var time by remember { mutableIntStateOf(15) }
    var fx by remember { mutableFloatStateOf(0.5f) }
    var fy by remember { mutableFloatStateOf(0.5f) }
    LaunchedEffect(Unit) {
        while (time > 0) {
            delay(1000)
            time--
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("⭐ Atrapa la estrella") },
        text = {
            Column {
                Text("Puntos: $score    Tiempo: ${time}s", modifier = Modifier.padding(bottom = 8.dp))
                BoxWithConstraints(
                    Modifier.fillMaxWidth().height(260.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                ) {
                    if (time > 0) {
                        Text(
                            "⭐", fontSize = 36.sp,
                            modifier = Modifier
                                .offset(x = (maxWidth - 44.dp) * fx, y = (maxHeight - 44.dp) * fy)
                                .clickable {
                                    score++
                                    fx = kotlin.random.Random.nextFloat()
                                    fy = kotlin.random.Random.nextFloat()
                                }
                        )
                    } else {
                        Text(
                            "¡Fin! Puntos: $score", fontWeight = FontWeight.Bold, fontSize = 22.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

// ---------------------------------------------------------------------
//  PERFIL / AJUSTES
// ---------------------------------------------------------------------
@Composable
fun ProfileScreen(
    name: String,
    onName: (String) -> Unit,
    dark: Boolean,
    onDark: (Boolean) -> Unit,
    chats: List<Chat>,
    posts: List<Post>
) {
    var editing by remember { mutableStateOf(false) }
    var notifs by remember { mutableStateOf(true) }
    var ghost by remember { mutableStateOf(false) }
    var e2e by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        NexoTopBar("Perfil")
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar("🙂", 96.dp)
            Text(name, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            Text("Disponible • Usando Nexo 💜", color = Color.Gray)
            TextButton(onClick = { editing = true }) { Text("Editar nombre") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ProfileStat("${chats.size}", "Chats")
                ProfileStat("1.2K", "Seguidores")
                ProfileStat("${posts.count { it.mine }}", "Posts")
            }
        }
        HorizontalDivider()
        SettingRow("🌙 Modo oscuro", dark, onDark)
        SettingRow("🔔 Notificaciones", notifs) { notifs = it }
        SettingRow("👻 Modo fantasma (ocultar última vez)", ghost) { ghost = it }
        SettingRow("🔒 Cifrado de extremo a extremo", e2e) { e2e = it }
    }

    if (editing) {
        var text by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Tu nombre") },
            text = { OutlinedTextField(text, { text = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) onName(text.trim())
                    editing = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun ProfileStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(label, color = Color.Gray)
    }
}

@Composable
fun SettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
