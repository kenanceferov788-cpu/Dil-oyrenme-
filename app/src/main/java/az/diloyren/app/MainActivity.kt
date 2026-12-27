package az.diloyren.app

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.diloyren.app.data.LessonModule
import az.diloyren.app.data.LessonRepository
import az.diloyren.app.data.ProgressStore
import az.diloyren.app.data.WordCard
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeak: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val crashPrefs = getSharedPreferences("diloyren_crash", Context.MODE_PRIVATE)
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                crashPrefs.edit().putString("last_crash", throwable.stackTraceToString()).commit()
            } catch (_: Throwable) {
            }
            previousHandler?.uncaughtException(thread, throwable)
        }

        val lastCrash = crashPrefs.getString("last_crash", null)
        if (!lastCrash.isNullOrBlank()) {
            showErrorScreen(lastCrash) {
                crashPrefs.edit().remove("last_crash").apply()
                recreate()
            }
            return
        }

        try {
            val progressStore = ProgressStore(this)
            setContent {
                DilOyrenTheme {
                    DilOyrenApp(
                        progressStore = progressStore,
                        onSpeak = { text -> speak(text) }
                    )
                }
            }
        } catch (e: Throwable) {
            showErrorScreen(e.stackTraceToString()) {
                crashPrefs.edit().remove("last_crash").apply()
                recreate()
            }
        }
    }

    private fun showErrorScreen(message: String, onRetry: () -> Unit) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 72, 36, 48)
        }
        val title = TextView(this).apply {
            text = "Xəta tapıldı (şəklini göndərin):"
            textSize = 16f
            setPadding(0, 0, 0, 24)
        }
        val retryBtn = Button(this).apply {
            text = "Xətanı sil və yenidən aç"
            setOnClickListener { onRetry() }
        }
        val tv = TextView(this).apply {
            text = message
            textSize = 12f
            setPadding(0, 24, 0, 24)
            setTextIsSelectable(true)
        }
        container.addView(title)
        container.addView(retryBtn)
        container.addView(tv)
        val scroll = ScrollView(this).apply { addView(container) }
        setContentView(scroll)
    }

    private fun speak(text: String) {
        try {
            if (ttsReady && tts != null) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "word_tts")
            } else {
                pendingSpeak = text
                if (tts == null) {
                    tts = TextToSpeech(applicationContext) { status ->
                        try {
                            if (status == TextToSpeech.SUCCESS) {
                                val res = tts?.setLanguage(Locale.US)
                                ttsReady = res != TextToSpeech.LANG_MISSING_DATA &&
                                    res != TextToSpeech.LANG_NOT_SUPPORTED
                                val queued = pendingSpeak
                                if (ttsReady && !queued.isNullOrBlank()) {
                                    pendingSpeak = null
                                    tts?.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "word_tts")
                                }
                            }
                        } catch (_: Throwable) {
                        }
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }
}

@Composable
fun DilOyrenTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Color(0xFF1A73E8),
        onPrimary = Color.White,
        secondary = Color(0xFF0F9D58),
        background = Color(0xFFF6F8FC),
        surface = Color.White,
        onBackground = Color(0xFF1B1F24),
        onSurface = Color(0xFF1B1F24)
    )
    MaterialTheme(colorScheme = colors, content = content)
}

sealed interface Screen {
    data object Home : Screen
    data class Flashcards(val module: LessonModule) : Screen
    data class Quiz(val module: LessonModule) : Screen
    data class Result(val module: LessonModule, val score: Int, val total: Int) : Screen
}

@Composable
fun DilOyrenApp(
    progressStore: ProgressStore,
    onSpeak: (String) -> Unit
) {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
    var xp by remember { mutableIntStateOf(progressStore.getXp()) }
    var completedModules by remember { mutableStateOf(progressStore.getCompletedModuleIds()) }

    fun refreshProgress() {
        xp = progressStore.getXp()
        completedModules = progressStore.getCompletedModuleIds()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val screen = currentScreen) {
            is Screen.Home -> HomeScreen(
                xp = xp,
                completedModules = completedModules,
                onSelectModule = { currentScreen = Screen.Flashcards(it) },
                onReset = {
                    progressStore.resetProgress()
                    refreshProgress()
                }
            )
            is Screen.Flashcards -> FlashcardScreen(
                module = screen.module,
                onSpeak = onSpeak,
                onBack = { currentScreen = Screen.Home },
                onStartQuiz = { currentScreen = Screen.Quiz(screen.module) }
            )
            is Screen.Quiz -> QuizScreen(
                module = screen.module,
                onSpeak = onSpeak,
                onBack = { currentScreen = Screen.Flashcards(screen.module) },
                onFinish = { score, total ->
                    if (score >= (total * 2) / 3) {
                        progressStore.markModuleCompleted(screen.module.id, screen.module.xpReward)
                        refreshProgress()
                    }
                    currentScreen = Screen.Result(screen.module, score, total)
                }
            )
            is Screen.Result -> ResultScreen(
                module = screen.module,
                score = screen.score,
                total = screen.total,
                onHome = { currentScreen = Screen.Home },
                onRetry = { currentScreen = Screen.Quiz(screen.module) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    xp: Int,
    completedModules: Set<String>,
    onSelectModule: (LessonModule) -> Unit,
    onReset: () -> Unit
) {
    val modules = LessonRepository.modules
    val progressRatio = if (modules.isEmpty()) 0f else completedModules.size.toFloat() / modules.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("DilÖyrən • 0-dan", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onReset) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sıfırla")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Hədəf dil: ${LessonRepository.targetLanguageName}",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$xp XP  •  ${completedModules.size}/${modules.size} dərs bitib",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFFFFD54F),
                            trackColor = Color.White.copy(alpha = 0.25f)
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Başlanğıc Dərslər (${modules.size} dərs)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(modules) { module ->
                val isDone = completedModules.contains(module.id)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectModule(module) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isDone) Color(0xFFE6F4EA) else Color(0xFFE8F0FE)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDone) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Bitdi",
                                    tint = Color(0xFF0F9D58)
                                )
                            } else {
                                Icon(
                                    Icons.Default.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dərs ${module.number}: ${module.title}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = module.subtitle,
                                color = Color(0xFF5F6368),
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${module.words.size} söz • +${module.xpReward} XP",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardScreen(
    module: LessonModule,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit,
    onStartQuiz: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var showMeaning by remember { mutableStateOf(false) }
    val word: WordCard = module.words[index]

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(module.title, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Kart ${index + 1} / ${module.words.size}",
                color = Color(0xFF5F6368),
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / module.words.size },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable { showMeaning = !showMeaning },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = word.targetWord,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "[ ${word.pronunciation} ]",
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    FilledTonalButton(onClick = { onSpeak(word.targetWord) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Dinlə",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dinlə")
                    }
                    Spacer(modifier = Modifier.height(28.dp))

                    if (showMeaning) {
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = word.meaningAz,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F9D58),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = word.exampleEn,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = word.exampleAz,
                            fontSize = 14.sp,
                            color = Color(0xFF5F6368),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = "Tərcüməni görmək üçün karta toxun",
                            fontSize = 14.sp,
                            color = Color(0xFF80868B)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (index > 0) {
                            index--
                            showMeaning = false
                        }
                    },
                    enabled = index > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Əvvəlki")
                }

                if (index < module.words.size - 1) {
                    Button(
                        onClick = {
                            index++
                            showMeaning = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Növbəti")
                    }
                } else {
                    Button(
                        onClick = onStartQuiz,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F9D58))
                    ) {
                        Text("Testə Başla")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    module: LessonModule,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit,
    onFinish: (Int, Int) -> Unit
) {
    val allMeanings = remember(module) { module.words.map { it.meaningAz } }
    var currentIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableStateOf<String?>(null) }

    val currentWord = module.words[currentIndex]
    val options = remember(currentIndex) {
        val wrong = allMeanings.filter { it != currentWord.meaningAz }.shuffled().take(3)
        (wrong + currentWord.meaningAz).shuffled()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Test: ${module.title}", fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Sual ${currentIndex + 1} / ${module.words.size}",
                color = Color(0xFF5F6368),
                fontSize = 14.sp
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Bu sözün mənası nədir?", color = Color(0xFF5F6368), fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(currentWord.targetWord, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(onClick = { onSpeak(currentWord.targetWord) }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Dinlə")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tələffüzü dinlə")
                    }
                }
            }

            options.forEach { option ->
                val isSelected = selectedAnswer == option
                val isCorrect = option == currentWord.meaningAz
                val bgColor = when {
                    selectedAnswer == null -> MaterialTheme.colorScheme.surface
                    isCorrect -> Color(0xFFE6F4EA)
                    isSelected -> Color(0xFFFCE8E6)
                    else -> MaterialTheme.colorScheme.surface
                }
                val textColor = when {
                    selectedAnswer == null -> MaterialTheme.colorScheme.onSurface
                    isCorrect -> Color(0xFF0F9D58)
                    isSelected -> Color(0xFFC5221F)
                    else -> Color(0xFF5F6368)
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = selectedAnswer == null) {
                            selectedAnswer = option
                            if (option == currentWord.meaningAz) {
                                score++
                            }
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Text(
                        text = option,
                        color = textColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            if (selectedAnswer != null) {
                Button(
                    onClick = {
                        if (currentIndex < module.words.size - 1) {
                            currentIndex++
                            selectedAnswer = null
                        } else {
                            onFinish(score, module.words.size)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (currentIndex < module.words.size - 1) "Növbəti Sual" else "Nəticəni Gör")
                }
            }
        }
    }
}

@Composable
fun ResultScreen(
    module: LessonModule,
    score: Int,
    total: Int,
    onHome: () -> Unit,
    onRetry: () -> Unit
) {
    val passed = score >= (total * 2) / 3
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (passed) "Əla nəticə!" else "Bir daha sınayaq",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = if (passed) Color(0xFF0F9D58) else MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "$score / $total doğru cavab",
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (passed) {
                "\"${module.title}\" dərsini tamamladın və +${module.xpReward} XP qazandın!"
            } else {
                "Dərsi keçmək üçün azı ${(total * 2) / 3} doğru cavab lazımdır."
            },
            fontSize = 15.sp,
            color = Color(0xFF5F6368),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onHome,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Dərslərə Qayıt")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Testi Yenidən İşlə")
        }
    }
}
