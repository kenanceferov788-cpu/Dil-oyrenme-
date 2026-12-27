package az.diloyren.app.data

data class WordCard(
    val id: String,
    val targetWord: String,
    val pronunciation: String,
    val meaningAz: String,
    val exampleEn: String,
    val exampleAz: String
)

data class LessonModule(
    val id: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val xpReward: Int,
    val words: List<WordCard>
)

object LessonRepository {
    val targetLanguageName = "İngilis dili"

    val modules: List<LessonModule> = listOf(
        LessonModule(
            id = "m1_greetings",
            number = 1,
            title = "Salamlaşma və Tanışlıq",
            subtitle = "0-dan ilk addımlar: salam vermək və hal-əhval",
            xpReward = 20,
            words = listOf(
                WordCard("w1", "Hello", "he-lo", "Salam", "Hello, how are you?", "Salam, necəsən?"),
                WordCard("w2", "Good morning", "qud mor-ninq", "Sabahınız xeyir", "Good morning, my friend!", "Sabahın xeyir, dostum!"),
                WordCard("w3", "Thank you", "sənk yu", "Təşəkkür edirəm", "Thank you very much.", "Çox təşəkkür edirəm."),
                WordCard("w4", "Please", "pliz", "Zəhmət olmasa", "Water, please.", "Zəhmət olmasa, su."),
                WordCard("w5", "Goodbye", "qud-bay", "Sağ olun / Xudahafiz", "Goodbye, see you tomorrow!", "Sağ olun, sabah görüşərik!"),
                WordCard("w6", "My name is...", "may neym iz...", "Mənim adım...", "My name is Aysel.", "Mənim adım Ayseldir.")
            )
        ),
        LessonModule(
            id = "m2_numbers",
            number = 2,
            title = "Rəqəmlər (1-10)",
            subtitle = "Əsas sayları öyrən və tələffüz et",
            xpReward = 20,
            words = listOf(
                WordCard("n1", "One", "van", "Bir (1)", "I have one book.", "Mənim bir kitabım var."),
                WordCard("n2", "Two", "tu", "İki (2)", "Two cups of tea.", "İki fincan çay."),
                WordCard("n3", "Three", "sri", "Üç (3)", "Three apples.", "Üç alma."),
                WordCard("n4", "Four", "for", "Dörd (4)", "Four days.", "Dörd gün."),
                WordCard("n5", "Five", "fayv", "Beş (5)", "Five minutes.", "Beş dəqiqə."),
                WordCard("n6", "Ten", "ten", "On (10)", "Ten students.", "On tələbə.")
            )
        ),
        LessonModule(
            id = "m3_daily",
            number = 3,
            title = "Gündəlik Sözlər",
            subtitle = "Hər gün lazım olan sadə sözlər",
            xpReward = 25,
            words = listOf(
                WordCard("d1", "Water", "vo-tər", "Su", "I want water.", "Mən su istəyirəm."),
                WordCard("d2", "Food", "fud", "Yemək", "The food is good.", "Yemək dadlıdır."),
                WordCard("d3", "House", "haus", "Ev", "This is my house.", "Bu mənim evimdir."),
                WordCard("d4", "Book", "buk", "Kitab", "I read a book.", "Mən kitab oxuyuram."),
                WordCard("d5", "Friend", "frend", "Dost", "He is my friend.", "O, mənim dostumdur."),
                WordCard("d6", "Today", "tu-dey", "Bu gün", "Today is sunny.", "Bu gün hava günəşlidir.")
            )
        ),
        LessonModule(
            id = "m4_sentences",
            number = 4,
            title = "İlk Sadə Cümlələr",
            subtitle = "Özünü ifadə etmək üçün qısa cümlələr",
            xpReward = 30,
            words = listOf(
                WordCard("s1", "Yes", "yes", "Bəli", "Yes, I understand.", "Bəli, başa düşürəm."),
                WordCard("s2", "No", "no", "Xeyr", "No, thank you.", "Xeyr, təşəkkür edirəm."),
                WordCard("s3", "I do not know", "ay du not no", "Bilmirəm", "Sorry, I do not know.", "Bağışlayın, bilmirəm."),
                WordCard("s4", "Excuse me", "iks-kyuz mi", "Bağışlayın / Üzr istəyirəm", "Excuse me, where is the bus?", "Bağışlayın, avtobus haradadır?"),
                WordCard("s5", "How much is this?", "hau maç iz dis?", "Bu neçəyədir?", "How much is this coffee?", "Bu qəhvə neçəyədir?"),
                WordCard("s6", "I am learning", "ay əm lör-ninq", "Mən öyrənirəm", "I am learning English.", "Mən ingilis dili öyrənirəm.")
            )
        )
    )
}
