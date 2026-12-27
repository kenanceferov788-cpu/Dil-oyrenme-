package az.diloyren.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import az.diloyren.app.data.LessonModule
import az.diloyren.app.data.LessonRepository
import az.diloyren.app.data.ProgressStore
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var progressStore: ProgressStore
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeak: String? = null

    private val primaryBlue = Color.parseColor("#1A73E8")
    private val successGreen = Color.parseColor("#0F9D58")
    private val successLight = Color.parseColor("#E6F4EA")
    private val errorRed = Color.parseColor("#C5221F")
    private val errorLight = Color.parseColor("#FCE8E6")
    private val bgGray = Color.parseColor("#F4F6FB")
    private val textDark = Color.parseColor("#1B1F24")
    private val textMuted = Color.parseColor("#5F6368")
    private val blueLight = Color.parseColor("#E8F0FE")

        override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            progressStore = ProgressStore(this)
            showHomeScreen()
        } catch (e: Throwable) {
            val tv = TextView(this).apply {
                text = "XETA:\n" + e.stackTraceToString()
                textSize = 12f
                setTextColor(Color.RED)
                setPadding(32, 64, 32, 64)
                setTextIsSelectable(true)
            }
            setContentView(ScrollView(this).apply { addView(tv) })
        }
    }


    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun roundedBg(color: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeColor != 0 && strokeDp > 0) {
                setStroke(dp(strokeDp), strokeColor)
            }
        }
    }

    private fun makeRootScroll(): Pair<ScrollView, LinearLayout> {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(bgGray)
            isFillViewport = true
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }
        scroll.addView(content)
        return Pair(scroll, content)
    }

    private fun makeText(
        str: String,
        sizeSp: Float,
        color: Int = textDark,
        bold: Boolean = false,
        center: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = str
            textSize = sizeSp
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            if (center) gravity = Gravity.CENTER
        }
    }

    private fun makeButton(
        label: String,
        bgColor: Int,
        txtColor: Int = Color.WHITE,
        onClick: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            setTextColor(txtColor)
            background = roundedBg(bgColor, 12)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener { onClick() }
        }
    }

    private fun space(heightDp: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp))
        }
    }

    private fun showHomeScreen() {
        val (scroll, content) = makeRootScroll()
        val modules = LessonRepository.modules
        val xp = progressStore.getXp()
        val completed = progressStore.getCompletedModuleIds()

        // Top Bar
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(
            makeText("DilÖyrən • 0-dan", 22f, textDark, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
        )
        topRow.addView(
            makeButton("Sıfırla", Color.WHITE, primaryBlue) {
                progressStore.resetProgress()
                showHomeScreen()
            }
        )
        content.addView(topRow)
        content.addView(space(14))

        // Summary Card
        val heroCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(primaryBlue, 16)
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        val totalWords = modules.sumOf { it.words.size }
        heroCard.addView(makeText("Hədəf dil: ${LessonRepository.targetLanguageName} ($totalWords söz)", 13f, Color.parseColor("#DCE8FC")))
        heroCard.addView(space(6))
        heroCard.addView(makeText("$xp XP  •  ${completed.size}/${modules.size} dərs bitib", 21f, Color.WHITE, bold = true))
        heroCard.addView(space(12))

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = if (modules.isEmpty()) 1 else modules.size
            progress = completed.size
        }
        heroCard.addView(progressBar)
        content.addView(heroCard)
        content.addView(space(18))

        content.addView(makeText("Başlanğıc Dərslər (${modules.size} dərs)", 16f, textDark, bold = true))
        content.addView(space(10))

        for (module in modules) {
            val isDone = completed.contains(module.id)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundedBg(Color.WHITE, 14, Color.parseColor("#E3E8F0"), 1)
                setPadding(dp(14), dp(14), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
                setOnClickListener { showFlashcardScreen(module, 0, false) }
            }

            val badge = makeText(
                if (isDone) "✓" else "${module.number}",
                16f,
                if (isDone) successGreen else primaryBlue,
                bold = true,
                center = true
            ).apply {
                background = roundedBg(if (isDone) successLight else blueLight, 12)
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply {
                    rightMargin = dp(12)
                }
            }

            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            info.addView(makeText("Dərs ${module.number}: ${module.title}", 15f, textDark, bold = true))
            info.addView(space(2))
            info.addView(makeText(module.subtitle, 13f, textMuted))
            info.addView(space(4))
            info.addView(makeText("${module.words.size} söz • +${module.xpReward} XP", 12f, primaryBlue, bold = true))

            card.addView(badge)
            card.addView(info)
            content.addView(card)
        }

        setContentView(scroll)
    }

    private fun showFlashcardScreen(module: LessonModule, index: Int, showMeaning: Boolean) {
        val word = module.words[index]
        val (scroll, content) = makeRootScroll()

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(makeButton("← Geri", Color.WHITE, primaryBlue) { showHomeScreen() })
        header.addView(
            makeText("  ${module.title}", 17f, textDark, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
        )
        content.addView(header)
        content.addView(space(14))

        content.addView(makeText("Kart ${index + 1} / ${module.words.size}", 14f, textMuted, center = true))
        content.addView(space(8))

        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = module.words.size
            progress = index + 1
        }
        content.addView(bar)
        content.addView(space(18))

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = roundedBg(Color.WHITE, 20, Color.parseColor("#DDE3EE"), 1)
            setPadding(dp(22), dp(34), dp(22), dp(34))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                minimumHeight = dp(320)
            }
            setOnClickListener { showFlashcardScreen(module, index, !showMeaning) }
        }

        card.addView(makeText(word.targetWord, 30f, textDark, bold = true, center = true))
        card.addView(space(8))
        card.addView(makeText("[ ${word.pronunciation} ]", 17f, primaryBlue, center = true))
        card.addView(space(16))
        card.addView(
            makeButton("🔊  Dinlə", blueLight, primaryBlue) {
                speak(word.targetWord)
            }
        )
        card.addView(space(24))

        if (showMeaning) {
            val divider = View(this).apply {
                setBackgroundColor(Color.parseColor("#E3E8F0"))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
            }
            card.addView(divider)
            card.addView(space(18))
            card.addView(makeText(word.meaningAz, 24f, successGreen, bold = true, center = true))
            card.addView(space(12))
            card.addView(makeText(word.exampleEn, 15f, textDark, bold = true, center = true))
            card.addView(space(4))
            card.addView(makeText(word.exampleAz, 14f, textMuted, center = true))
        } else {
            card.addView(makeText("Tərcüməni görmək üçün karta toxun", 14f, textMuted, center = true))
        }

        content.addView(card)
        content.addView(space(20))

        val navRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val prevBtn = makeButton("Əvvəlki", Color.WHITE, if (index > 0) primaryBlue else textMuted) {
            if (index > 0) showFlashcardScreen(module, index - 1, false)
        }.apply {
            isEnabled = index > 0
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(8)
            }
        }
        val nextBtn = if (index < module.words.size - 1) {
            makeButton("Növbəti", primaryBlue, Color.WHITE) {
                showFlashcardScreen(module, index + 1, false)
            }
        } else {
            makeButton("Testə Başla", successGreen, Color.WHITE) {
                showQuizScreen(module, 0, 0, null)
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(8)
            }
        }
        navRow.addView(prevBtn)
        navRow.addView(nextBtn)
        content.addView(navRow)

        setContentView(scroll)
    }

    private var cachedOptionsForIndex = -1
    private var cachedModuleId = ""
    private var cachedOptions: List<String> = emptyList()

    private fun showQuizScreen(module: LessonModule, index: Int, score: Int, selectedAnswer: String?) {
        val currentWord = module.words[index]
        if (cachedModuleId != module.id || cachedOptionsForIndex != index) {
            val allMeanings = module.words.map { it.meaningAz }.distinct()
            val wrong = allMeanings.filter { it != currentWord.meaningAz }.shuffled().take(3)
            cachedOptions = (wrong + currentWord.meaningAz).shuffled()
            cachedModuleId = module.id
            cachedOptionsForIndex = index
        }

        val (scroll, content) = makeRootScroll()
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(makeButton("← Kartlar", Color.WHITE, primaryBlue) { showFlashcardScreen(module, 0, false) })
        header.addView(
            makeText("  Test: ${module.title}", 16f, textDark, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
        )
        content.addView(header)
        content.addView(space(14))

        content.addView(makeText("Sual ${index + 1} / ${module.words.size}  •  Doğru: $score", 14f, textMuted))
        content.addView(space(12))

        val qCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = roundedBg(Color.WHITE, 16, Color.parseColor("#DDE3EE"), 1)
            setPadding(dp(18), dp(22), dp(18), dp(22))
        }
        qCard.addView(makeText("Bu sözün mənası nədir?", 13f, textMuted, center = true))
        qCard.addView(space(8))
        qCard.addView(makeText(currentWord.targetWord, 26f, textDark, bold = true, center = true))
        qCard.addView(space(10))
        qCard.addView(makeButton("🔊  Tələffüzü dinlə", blueLight, primaryBlue) { speak(currentWord.targetWord) })
        content.addView(qCard)
        content.addView(space(14))

        for (opt in cachedOptions) {
            val isSelected = selectedAnswer == opt
            val isCorrect = opt == currentWord.meaningAz
            val bgColor = when {
                selectedAnswer == null -> Color.WHITE
                isCorrect -> successLight
                isSelected -> errorLight
                else -> Color.WHITE
            }
            val txtColor = when {
                selectedAnswer == null -> textDark
                isCorrect -> successGreen
                isSelected -> errorRed
                else -> textMuted
            }

            val optView = makeText(opt, 16f, txtColor, bold = isSelected || (selectedAnswer != null && isCorrect)).apply {
                background = roundedBg(bgColor, 12, Color.parseColor("#E3E8F0"), 1)
                setPadding(dp(16), dp(15), dp(16), dp(15))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
                if (selectedAnswer == null) {
                    setOnClickListener {
                        val newScore = if (opt == currentWord.meaningAz) score + 1 else score
                        showQuizScreen(module, index, newScore, opt)
                    }
                }
            }
            content.addView(optView)
        }

        if (selectedAnswer != null) {
            content.addView(space(10))
            val btnLabel = if (index < module.words.size - 1) "Növbəti Sual" else "Nəticəni Gör"
            content.addView(
                makeButton(btnLabel, primaryBlue, Color.WHITE) {
                    if (index < module.words.size - 1) {
                        showQuizScreen(module, index + 1, score, null)
                    } else {
                        val total = module.words.size
                        if (score >= (total * 2) / 3) {
                            progressStore.markModuleCompleted(module.id, module.xpReward)
                        }
                        showResultScreen(module, score, total)
                    }
                }
            )
        }

        setContentView(scroll)
    }

    private fun showResultScreen(module: LessonModule, score: Int, total: Int) {
        val passed = score >= (total * 2) / 3
        val (scroll, content) = makeRootScroll()
        content.gravity = Gravity.CENTER

        content.addView(
            makeText(
                if (passed) "Əla nəticə! 🎉" else "Bir daha sınayaq",
                26f,
                if (passed) successGreen else primaryBlue,
                bold = true,
                center = true
            )
        )
        content.addView(space(12))
        content.addView(makeText("$score / $total doğru cavab", 20f, textDark, bold = true, center = true))
        content.addView(space(8))
        content.addView(
            makeText(
                if (passed) "\"${module.title}\" dərsini tamamladın və +${module.xpReward} XP qazandın!"
                else "Dərsi keçmək üçün azı ${(total * 2) / 3} doğru cavab lazımdır.",
                15f,
                textMuted,
                center = true
            )
        )
        content.addView(space(28))
        content.addView(
            makeButton("Dərslərə Qayıt", primaryBlue, Color.WHITE) { showHomeScreen() }.apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
        )
        content.addView(space(10))
        content.addView(
            makeButton("Testi Yenidən İşlə", Color.WHITE, primaryBlue) {
                cachedOptionsForIndex = -1
                showQuizScreen(module, 0, 0, null)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
        )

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
                                val q = pendingSpeak
                                if (ttsReady && !q.isNullOrBlank()) {
                                    pendingSpeak = null
                                    tts?.speak(q, TextToSpeech.QUEUE_FLUSH, null, "word_tts")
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
