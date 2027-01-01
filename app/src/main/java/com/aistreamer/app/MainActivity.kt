package com.aistreamer.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private val Night = Color(0xFF100D1B)
private val Panel = Color(0xFF1D1830)
private val Purple = Color(0xFFB99AFF)
private val Mint = Color(0xFF75E2BD)
private val Muted = Color(0xFFBEB7D0)

private enum class Difficulty(val title: String, val seconds: Int, val tint: Color) {
    EASY("ЛЁГКОЕ", 7, Mint),
    MEDIUM("СРЕДНЕЕ", 15, Color(0xFFFFC56E)),
    HARD("СЛОЖНОЕ", 20, Color(0xFFFF8297))
}

private data class BrandQuestion(
    val answer: String,
    val category: String,
    val difficulty: Difficulty,
    val artwork: String,
    val hint: String
)

private val questionBank = listOf(
    BrandQuestion("NIKE", "Спорт", Difficulty.EASY, "👟", "Спортивная одежда и обувь"),
    BrandQuestion("APPLE", "Технологии", Difficulty.EASY, "📱", "Техника и смартфоны"),
    BrandQuestion("ADIDAS", "Спорт", Difficulty.MEDIUM, "🏃", "Спортивная одежда и обувь"),
    BrandQuestion("SAMSUNG", "Технологии", Difficulty.MEDIUM, "📺", "Электроника и смартфоны"),
    BrandQuestion("MERCEDES", "Автомобили", Difficulty.HARD, "🚘", "Немецкие автомобили"),
    BrandQuestion("INSTAGRAM", "Технологии", Difficulty.HARD, "📸", "Социальная сеть")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AIStreamerApp() }
    }
}

@Composable
private fun AIStreamerApp() {
    var tab by remember { mutableIntStateOf(0) }
    var category by remember { mutableStateOf("Все") }
    var round by remember { mutableIntStateOf(0) }
    var question by remember { mutableStateOf(questionBank.first()) }
    var secondsLeft by remember { mutableIntStateOf(Difficulty.EASY.seconds) }
    var running by remember { mutableStateOf(false) }
    var answerShown by remember { mutableStateOf(false) }
    var winner by remember { mutableStateOf<String?>(null) }
    var nickname by remember { mutableStateOf("@viewer") }
    var guess by remember { mutableStateOf("") }
    var autoDifficulty by remember { mutableStateOf(true) }
    val revealed = remember { mutableStateListOf<Int>() }
    val scores = remember { mutableStateMapOf<String, Int>() }
    val chat = remember { mutableStateListOf<String>() }

    LaunchedEffect(running, secondsLeft) {
        if (running) {
            if (secondsLeft > 0) {
                delay(1_000)
                secondsLeft -= 1
            } else {
                running = false
                answerShown = true
                chat.add(0, "AI Streamer: Время вышло! Ответ — ${question.answer}")
            }
        }
    }

    fun nextRound() {
        val level = if (autoDifficulty) Difficulty.entries[round % Difficulty.entries.size] else question.difficulty
        val pool = questionBank.filter {
            it.difficulty == level && (category == "Все" || it.category == category)
        }.ifEmpty { questionBank.filter { it.difficulty == level } }
        question = pool[Random.nextInt(pool.size)]
        round += 1
        secondsLeft = question.difficulty.seconds
        revealed.clear()
        winner = null
        answerShown = false
        guess = ""
        running = true
        chat.add(0, "AI Streamer: Раунд $round — ${question.difficulty.title.lowercase()}")
    }

    fun submitGuess() {
        val player = nickname.trim().ifBlank { "@viewer" }
        val normalizedGuess = guess.trim().uppercase().replace("Ё", "Е").replace(" ", "")
        val normalizedAnswer = question.answer.uppercase().replace("Ё", "Е").replace(" ", "")
        if (normalizedGuess.isBlank()) return
        chat.add(0, "$player: ${guess.trim()}")
        if (running && !answerShown && winner == null && normalizedGuess == normalizedAnswer) {
            scores[player] = (scores[player] ?: 0) + 1
            winner = player
            running = false
            answerShown = true
            chat.add(0, "AI Streamer: 🏆 $player угадал первым! +1 очко")
        }
        guess = ""
    }


    fun acceptLiveComment(playerName: String, message: String) {
        val player = playerName.ifBlank { "Зритель" }.let { if (it.startsWith("@")) it else "@$it" }
        chat.add(0, "$player: $message")
        if (chat.size > 100) chat.removeAt(chat.lastIndex)
        val guessText = message.trim().uppercase().replace("Ё", "Е").replace(" ", "")
        val answerText = question.answer.uppercase().replace("Ё", "Е").replace(" ", "")
        if (running && !answerShown && winner == null && guessText == answerText) {
            scores[player] = (scores[player] ?: 0) + 1
            winner = player
            running = false
            answerShown = true
            chat.add(0, "🏆 $player угадал первым! +1 очко")
        }
    }

    fun acceptLiveRose(playerName: String) {
        val player = playerName.ifBlank { "Зритель" }
        chat.add(0, "🌹 $player отправил розочку")
        if (running && !answerShown && revealed.size < question.answer.length) {
            val hidden = question.answer.indices.filter { it !in revealed }
            if (hidden.isNotEmpty()) {
                revealed.add(hidden.random())
                chat.add(0, "Открыта случайная буква")
            }
        }
    }

    val maskedAnswer = question.answer.mapIndexed { index, char ->
        if (answerShown || index in revealed) char.toString() else "_"
    }.joinToString(" ")

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            secondary = Mint,
            background = Night,
            surface = Panel,
            onPrimary = Night,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Night,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    val tabs = listOf("Студия", "Игра", "Лидеры", "Настройки")
                    tabs.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Text(listOf("◉", "⚡", "🏆", "⚙")[index], fontSize = 18.sp) },
                            label = { Text(label, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { insets ->
            when (tab) {
                0 -> Column(
                    Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("AI STREAMER", fontSize = 24.sp, fontWeight = FontWeight.Black)
                            Text("Твоя студия прямых эфиров", color = Muted, fontSize = 13.sp)
                        }
                        StatusPill("ПРОТОТИП", Purple)
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(112.dp).background(Color(0xFF29213F), CircleShape), contentAlignment = Alignment.Center) {
                                Text("AI", color = Purple, fontSize = 42.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("Виртуальный ведущий", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("Голос и аватар — следующий этап", color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(18.dp))
                            Button(onClick = { nextRound(); tab = 1 }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                                Text("Запустить пробный раунд", color = Night, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = { tab = 1 }, modifier = Modifier.fillMaxWidth()) {
                                Text("Открыть Brand Battle")
                            }
                        }
                    }
                    Text("ПОДКЛЮЧЕНИЯ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("TikTok LIVE", fontWeight = FontWeight.Bold)
                            Text("Аккаунт: @Look_tech4", color = Muted, fontSize = 12.sp)
                            Text(liveStatus, color = if (liveConnected) Mint else Color(0xFFFFC56E), fontSize = 12.sp)
                            Button(
                                onClick = {
                                    if (liveBridge == null) {
                                        liveStatus = "Подключаемся к @Look_tech4…"
                                        val bridge = TikTokLiveBridge(
                                            onStatus = { status ->
                                                liveStatus = status
                                                liveConnected = status.startsWith("Подключено")
                                            },
                                            onComment = { user, message -> acceptLiveComment(user, message) },
                                            onRose = { user -> acceptLiveRose(user) }
                                        )
                                        liveBridge = bridge
                                        bridge.connect("Look_tech4")
                                    } else {
                                        liveBridge?.disconnect()
                                        liveBridge = null
                                        liveConnected = false
                                        liveStatus = "Отключено"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = if (liveBridge == null) Purple else Color(0xFF9B557B))
                            ) {
                                Text(if (liveBridge == null) "Подключить LIVE" else "Отключить LIVE", color = Night, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    ConnectionRow("Подарки и розочки", "Розочка открывает случайную букву активного раунда")
                    ConnectionRow("ИИ-голос и аватар", "Пока не подключены — следующий этап")
                }
                1 -> Column(
                    Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("BRAND BATTLE", fontSize = 22.sp, fontWeight = FontWeight.Black)
                            Text("Мини-игра для эфира", color = Muted, fontSize = 12.sp)
                        }
                        StatusPill(if (running) "РАУНД ИДЁТ" else "ПАУЗА", if (running) Mint else Color(0xFFFFC56E))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("Все", "Технологии", "Спорт", "Автомобили").forEach { item ->
                            FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item, fontSize = 10.sp) })
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(11.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(question.difficulty.title, color = question.difficulty.tint, fontWeight = FontWeight.Bold)
                                Text("${question.difficulty.seconds} СЕКУНД", color = Muted, fontSize = 10.sp)
                            }
                            Text("00:${secondsLeft.toString().padStart(2, '0')}", fontSize = 34.sp, fontWeight = FontWeight.Black)
                            Text(question.artwork, fontSize = 76.sp)
                            Text("УГАДАЙ БРЕНД", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            Text(maskedAnswer, fontSize = 28.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Black)
                            Text("Пиши ответ в комментариях", color = Muted, fontSize = 12.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val hidden = question.answer.indices.filter { it !in revealed }
                                        if (hidden.isNotEmpty()) {
                                            revealed.add(hidden.random())
                                            chat.add(0, "AI Streamer: 🌹 Открыта случайная буква")
                                        }
                                    },
                                    enabled = running && !answerShown && revealed.size < question.answer.length,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9B557B))
                                ) { Text("🌹 Розочка") }
                                OutlinedButton(
                                    onClick = { running = false; answerShown = true },
                                    enabled = running,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Стоп") }
                            }
                            if (winner != null) Text("🏆 $winner угадал первым!", color = Mint, fontWeight = FontWeight.Bold)
                            else if (answerShown) Text("Ответ: ${question.answer}", color = Purple, fontWeight = FontWeight.Bold)
                            Button(onClick = { nextRound() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                                Text(if (running) "Следующий раунд" else "Начать раунд", color = Night, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("КОММЕНТАРИИ LIVE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(if (liveConnected) "Получаем сообщения от @Look_tech4" else "Сначала подключи эфир во вкладке «Студия»", color = Muted, fontSize = 11.sp)
                            chat.take(12).forEach { line -> Text(line, fontSize = 11.sp, color = Muted) }
                        }
                    }
                }
                2 -> Column(
                    Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("ТАБЛИЦА ЛИДЕРОВ", fontSize = 23.sp, fontWeight = FontWeight.Black)
                    Text("Очки за правильные ответы в этой сессии", color = Muted, fontSize = 12.sp)
                    if (scores.isEmpty()) {
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                            Text("Пока нет победителей. Запусти раунд и угадай бренд первым.", Modifier.fillMaxWidth().padding(22.dp), textAlign = TextAlign.Center, color = Muted)
                        }
                    } else {
                        scores.entries.sortedByDescending { it.value }.forEachIndexed { index, entry ->
                            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(listOf("🥇", "🥈", "🥉").getOrElse(index) { "🏅" }, fontSize = 22.sp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(entry.key, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                    Text("${entry.value} очк.", color = Mint, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                else -> Column(
                    Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("НАСТРОЙКИ", fontSize = 23.sp, fontWeight = FontWeight.Black)
                    SettingRow("Автоматическая сложность", "Лёгкое → среднее → сложное", autoDifficulty) { autoDifficulty = it }
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Время раундов", fontWeight = FontWeight.Bold)
                            Text("Лёгкое — 7 секунд", color = Mint)
                            Text("Среднее — 15 секунд", color = Color(0xFFFFC56E))
                            Text("Сложное — 20 секунд", color = Color(0xFFFF8297))
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Статус интеграций", fontWeight = FontWeight.Bold)
                            Text("TikTok LIVE: $liveStatus", color = if (liveConnected) Mint else Muted, fontSize = 12.sp)
                            Text("ИИ-голос и аватар: не подключены", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, tint: Color) {
    Box(Modifier.background(tint.copy(alpha = 0.14f), CircleShape).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(text, color = tint, fontSize = 9.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun ConnectionRow(title: String, subtitle: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, fontSize = 11.sp)
            }
            Switch(checked = checked, onCheckedChange = onChecked)
        }
    }
}
