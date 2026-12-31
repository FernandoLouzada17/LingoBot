package com.louzada.lingobot

import android.content.Context
import androidx.compose.ui.graphics.Color

enum class StageTheme(
    val label: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val bgTopHex: Long,
    val bgMidHex: Long,
    val bgBottomHex: Long
) {
    CYBER_NEXUS(
        label = "Estação Orbital",
        accentHex = 0xFF38BDF8,
        secondaryHex = 0xFF6366F1,
        bgTopHex = 0xFF040914,
        bgMidHex = 0xFF0B1938,
        bgBottomHex = 0xFF060E20
    ),
    SOLAR_DOME(
        label = "Bio-Domo Solar",
        accentHex = 0xFFFB923C,
        secondaryHex = 0xFFF43F5E,
        bgTopHex = 0xFF160818,
        bgMidHex = 0xFF3B132A,
        bgBottomHex = 0xFF140912
    ),
    EMERALD_LAB(
        label = "Floresta Biônica",
        accentHex = 0xFF34D399,
        secondaryHex = 0xFF2DD4BF,
        bgTopHex = 0xFF041411,
        bgMidHex = 0xFF082F26,
        bgBottomHex = 0xFF041210
    ),
    NEON_METROPOLIS(
        label = "Metrópole Neon",
        accentHex = 0xFFF472B6,
        secondaryHex = 0xFF22D3EE,
        bgTopHex = 0xFF0B071C,
        bgMidHex = 0xFF241046,
        bgBottomHex = 0xFF0C0920
    ),
    QUANTUM_GALAXY(
        label = "Galáxia Quântica",
        accentHex = 0xFFA78BFA,
        secondaryHex = 0xFF38BDF8,
        bgTopHex = 0xFF070518,
        bgMidHex = 0xFF1D134A,
        bgBottomHex = 0xFF09061D
    ),
    AQUA_COLONY(
        label = "Base Submarina",
        accentHex = 0xFF22D3EE,
        secondaryHex = 0xFF0EA5E9,
        bgTopHex = 0xFF03101C,
        bgMidHex = 0xFF082C46,
        bgBottomHex = 0xFF03121E
    ),
    CRYSTAL_CORE(
        label = "Núcleo Cristal",
        accentHex = 0xFF60A5FA,
        secondaryHex = 0xFFC084FC,
        bgTopHex = 0xFF070D21,
        bgMidHex = 0xFF132454,
        bgBottomHex = 0xFF070D1F
    ),
    SUPERNOVA_HORIZON(
        label = "Horizonte Estelar",
        accentHex = 0xFFFACC15,
        secondaryHex = 0xFFFB7185,
        bgTopHex = 0xFF120614,
        bgMidHex = 0xFF331026,
        bgBottomHex = 0xFF100612
    );

    val accentColor: Color get() = Color(accentHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val bgTop: Color get() = Color(bgTopHex)
    val bgMid: Color get() = Color(bgMidHex)
    val bgBottom: Color get() = Color(bgBottomHex)
}

enum class ExerciseType(val badge: String) {
    TEACH_CARD("Aprenda Primeiro"),
    MATCH_PAIRS("Jogo dos Pares"),
    MULTIPLE_CHOICE("Quiz Rápido"),
    WORD_BANK("Monte a Frase"),
    FILL_BLANK("Complete 1 Palavra"),
    TRANSLATE_WRITE("Desafio de Escrita")
}

data class VocabPair(
    val en: String,
    val pt: String,
    val pronunciationHint: String = ""
)

data class LessonPhase(
    val id: Int,
    val title: String,
    val subtitle: String,
    val level: EnglishLevel,
    val difficultyLabel: String,
    val focusTopic: String,
    val xpReward: Int,
    val theme: StageTheme
)

data class ExerciseItem(
    val id: Int,
    val type: ExerciseType,
    val instructionPt: String,
    val promptText: String,
    val expectedEnglish: String,
    val pairs: List<VocabPair> = emptyList(),
    val options: List<String> = emptyList(),
    val wordBank: List<String> = emptyList(),
    val hintPt: String = "",
    val audioEnglish: String? = null
)

data class WriteCheckResult(
    val isCorrect: Boolean,
    val feedbackPt: String,
    val betterAnswerEn: String? = null
)

object LessonCurriculum {
    val phases = listOf(
        LessonPhase(
            id = 1,
            title = "Primeiras Palavras",
            subtitle = "Oi, obrigado, bom dia e eu sou",
            level = EnglishLevel.A1,
            difficultyLabel = "Iniciante Zero",
            focusTopic = "Cumprimentos e palavras essenciais: Hello, Good morning, Thank you, Please, I am",
            xpReward = 50,
            theme = StageTheme.CYBER_NEXUS
        ),
        LessonPhase(
            id = 2,
            title = "Verbos Mais Usados",
            subtitle = "Want, need, like, have",
            level = EnglishLevel.A1,
            difficultyLabel = "Muito Fácil",
            focusTopic = "4 verbos mais usados em inglês: want (querer), need (precisar), like (gostar), have (ter)",
            xpReward = 60,
            theme = StageTheme.SOLAR_DOME
        ),
        LessonPhase(
            id = 3,
            title = "Ações do Dia a Dia",
            subtitle = "Go, work, study, eat, drink",
            level = EnglishLevel.A1,
            difficultyLabel = "Fácil",
            focusTopic = "Verbos de rotina: go (ir), work (trabalhar), study (estudar), eat (comer), drink (beber)",
            xpReward = 70,
            theme = StageTheme.EMERALD_LAB
        ),
        LessonPhase(
            id = 4,
            title = "Perguntas Rápidas",
            subtitle = "What, where, how, do you...",
            level = EnglishLevel.A2,
            difficultyLabel = "Fácil+",
            focusTopic = "Perguntas essenciais: What is..., Where is..., How are you, Do you like..., Can you help me",
            xpReward = 80,
            theme = StageTheme.NEON_METROPOLIS
        ),
        LessonPhase(
            id = 5,
            title = "Falando do Passado",
            subtitle = "Went, worked, saw, did",
            level = EnglishLevel.A2,
            difficultyLabel = "Médio",
            focusTopic = "Passado simples com verbos comuns: went (fui), worked (trabalhei), studied (estudei), saw (vi)",
            xpReward = 90,
            theme = StageTheme.QUANTUM_GALAXY
        ),
        LessonPhase(
            id = 6,
            title = "Viagens e Pedidos",
            subtitle = "Restaurante, hotel e direções",
            level = EnglishLevel.B1,
            difficultyLabel = "Médio+",
            focusTopic = "Frases prontas de viagem: I would like, How much is it, Where is the airport, Check-in",
            xpReward = 100,
            theme = StageTheme.AQUA_COLONY
        ),
        LessonPhase(
            id = 7,
            title = "Inglês no Trabalho",
            subtitle = "Reuniões, e-mails e tecnologia",
            level = EnglishLevel.B2,
            difficultyLabel = "Intermediário",
            focusTopic = "Vocabulário de trabalho e TI: deadline, meeting, update, figure out, send the report",
            xpReward = 120,
            theme = StageTheme.CRYSTAL_CORE
        ),
        LessonPhase(
            id = 8,
            title = "Expressões e Fluência",
            subtitle = "Frases naturais de nível avançado",
            level = EnglishLevel.C1,
            difficultyLabel = "Avançado",
            focusTopic = "Expressões naturais e conectivos: makes sense, on the other hand, as soon as possible, even though",
            xpReward = 150,
            theme = StageTheme.SUPERNOVA_HORIZON
        )
    )

    fun getFallbackExercises(phase: LessonPhase): List<ExerciseItem> {
        return when (phase.id) {
            1 -> listOf(
                ExerciseItem(
                    id = 1,
                    type = ExerciseType.TEACH_CARD,
                    instructionPt = "Antes de jogar, toque em cada cartão para ouvir e memorizar estas 4 expressões!",
                    promptText = "4 Expressões Essenciais",
                    expectedEnglish = "Hello",
                    pairs = listOf(
                        VocabPair("Hello", "Olá", "Rê-lôu"),
                        VocabPair("Good morning", "Bom dia", "Gúd mór-nin"),
                        VocabPair("Thank you", "Obrigado(a)", "Thênk iu"),
                        VocabPair("Please", "Por favor", "Plíiz")
                    ),
                    hintPt = "Toque no ícone de som de cada cartão quantas vezes quiser!",
                    audioEnglish = "Hello! Good morning! Thank you! Please!"
                ),
                ExerciseItem(
                    id = 2,
                    type = ExerciseType.MATCH_PAIRS,
                    instructionPt = "Hora do jogo! Ligue cada expressão em inglês ao significado em português:",
                    promptText = "Ligue os 4 pares",
                    expectedEnglish = "Hello",
                    pairs = listOf(
                        VocabPair("Hello", "Olá"),
                        VocabPair("Good morning", "Bom dia"),
                        VocabPair("Thank you", "Obrigado"),
                        VocabPair("Please", "Por favor")
                    ),
                    hintPt = "Toque primeiro na palavra em inglês e depois na tradução dela."
                ),
                ExerciseItem(
                    id = 3,
                    type = ExerciseType.MULTIPLE_CHOICE,
                    instructionPt = "Quiz rápido! Como se diz 'Obrigado' em inglês?",
                    promptText = "Obrigado",
                    expectedEnglish = "Thank you",
                    options = listOf("Good morning", "Thank you", "Please", "Hello"),
                    hintPt = "Você acabou de ligar esse par no jogo anterior!"
                ),
                ExerciseItem(
                    id = 4,
                    type = ExerciseType.WORD_BANK,
                    instructionPt = "Monte a frase tocando nos blocos: 'Olá, bom dia'",
                    promptText = "Olá, bom dia",
                    expectedEnglish = "Hello good morning",
                    wordBank = listOf("morning", "Hello", "good", "please", "thanks"),
                    hintPt = "Comece com 'Hello'."
                ),
                ExerciseItem(
                    id = 5,
                    type = ExerciseType.FILL_BLANK,
                    instructionPt = "Sua primeira escrita! Digite apenas a palavra que falta para 'Bom dia':",
                    promptText = "____ morning!",
                    expectedEnglish = "Good",
                    hintPt = "Lembra de 'Good morning'? Escreva só a primeira palavra."
                ),
                ExerciseItem(
                    id = 6,
                    type = ExerciseType.TRANSLATE_WRITE,
                    instructionPt = "Desafio final curtinho! Escreva 'Obrigado' em inglês:",
                    promptText = "Obrigado",
                    expectedEnglish = "Thank you",
                    hintPt = "São duas palavras: Thank ..."
                )
            )
            2 -> listOf(
                ExerciseItem(
                    id = 1,
                    type = ExerciseType.TEACH_CARD,
                    instructionPt = "Conheça os 4 verbos campeões do inglês! Toque neles para ouvir:",
                    promptText = "Verbos que você usa todo dia",
                    expectedEnglish = "I want",
                    pairs = listOf(
                        VocabPair("Want", "Querer (I want = Eu quero)", "Uónt"),
                        VocabPair("Need", "Precisar (I need = Eu preciso)", "Níid"),
                        VocabPair("Like", "Gostar (I like = Eu gosto)", "Láik"),
                        VocabPair("Have", "Ter (I have = Eu tenho)", "Rév")
                    ),
                    hintPt = "Basta colocar 'I' (Eu) na frente de qualquer um deles!",
                    audioEnglish = "I want. I need. I like. I have."
                ),
                ExerciseItem(
                    id = 2,
                    type = ExerciseType.MATCH_PAIRS,
                    instructionPt = "Ligue cada verbo em inglês ao seu significado!",
                    promptText = "Jogo dos Verbos",
                    expectedEnglish = "Want",
                    pairs = listOf(
                        VocabPair("Want", "Querer"),
                        VocabPair("Need", "Precisar"),
                        VocabPair("Like", "Gostar"),
                        VocabPair("Have", "Ter")
                    )
                ),
                ExerciseItem(
                    id = 3,
                    type = ExerciseType.MULTIPLE_CHOICE,
                    instructionPt = "Qual frase significa 'Eu gosto de café'?",
                    promptText = "Eu gosto de café",
                    expectedEnglish = "I like coffee",
                    options = listOf("I have coffee", "I like coffee", "I need water", "I want work"),
                    hintPt = "Gostar = like."
                ),
                ExerciseItem(
                    id = 4,
                    type = ExerciseType.WORD_BANK,
                    instructionPt = "Monte a frase: 'Eu quero água'",
                    promptText = "Eu quero água",
                    expectedEnglish = "I want water",
                    wordBank = listOf("water", "I", "want", "have", "coffee"),
                    hintPt = "Eu = I, quero = want, água = water."
                ),
                ExerciseItem(
                    id = 5,
                    type = ExerciseType.FILL_BLANK,
                    instructionPt = "Complete digitando apenas o verbo 'precisar':",
                    promptText = "I ____ water, please.",
                    expectedEnglish = "need",
                    hintPt = "Escreve-se com dois 'e': n _ _ d."
                ),
                ExerciseItem(
                    id = 6,
                    type = ExerciseType.TRANSLATE_WRITE,
                    instructionPt = "Escreva esta frase curtinha em inglês:",
                    promptText = "Eu gosto de café",
                    expectedEnglish = "I like coffee",
                    hintPt = "Use 'I' + o verbo de gostar + 'coffee'."
                )
            )
            else -> listOf(
                ExerciseItem(
                    id = 1,
                    type = ExerciseType.TEACH_CARD,
                    instructionPt = "Veja as palavras e verbos desta fase antes de jogar! Toque para ouvir:",
                    promptText = phase.title,
                    expectedEnglish = "I work",
                    pairs = listOf(
                        VocabPair("Work", "Trabalhar", "Uôrk"),
                        VocabPair("Study", "Estudar", "Stâ-di"),
                        VocabPair("Go", "Ir", "Gôu"),
                        VocabPair("Every day", "Todos os dias", "Év-ri dei")
                    ),
                    audioEnglish = "Work. Study. Go. Every day."
                ),
                ExerciseItem(
                    id = 2,
                    type = ExerciseType.MATCH_PAIRS,
                    instructionPt = "Ligue os pares que você acabou de aprender!",
                    promptText = "Ligue os Pares",
                    expectedEnglish = "Work",
                    pairs = listOf(
                        VocabPair("Work", "Trabalhar"),
                        VocabPair("Study", "Estudar"),
                        VocabPair("Go", "Ir"),
                        VocabPair("Every day", "Todos os dias")
                    )
                ),
                ExerciseItem(
                    id = 3,
                    type = ExerciseType.MULTIPLE_CHOICE,
                    instructionPt = "Escolha a frase certa para 'Eu estudo inglês':",
                    promptText = "Eu estudo inglês",
                    expectedEnglish = "I study English",
                    options = listOf("I go English", "I study English", "I work water", "I every day"),
                    hintPt = "Estudar = study."
                ),
                ExerciseItem(
                    id = 4,
                    type = ExerciseType.WORD_BANK,
                    instructionPt = "Monte: 'Eu trabalho todos os dias'",
                    promptText = "Eu trabalho todos os dias",
                    expectedEnglish = "I work every day",
                    wordBank = listOf("day", "work", "I", "every", "study"),
                    hintPt = "Todos os dias = every day."
                ),
                ExerciseItem(
                    id = 5,
                    type = ExerciseType.FILL_BLANK,
                    instructionPt = "Complete digitando o verbo 'estudar':",
                    promptText = "I ____ English every day.",
                    expectedEnglish = "study",
                    hintPt = "Começa com 'st...'."
                ),
                ExerciseItem(
                    id = 6,
                    type = ExerciseType.TRANSLATE_WRITE,
                    instructionPt = "Agora escreva a frase completa em inglês:",
                    promptText = "Eu trabalho todos os dias",
                    expectedEnglish = "I work every day",
                    hintPt = "Você acabou de montar essa frase com blocos!"
                )
            )
        }
    }
}

class ProgressManager(context: Context) {
    private val prefs = context.getSharedPreferences("lingobot_progress", Context.MODE_PRIVATE)

    fun getTotalXp(): Int = prefs.getInt("total_xp", 0)

    fun getCompletedPhaseIds(): Set<Int> {
        val raw = prefs.getStringSet("completed_phases", emptySet()).orEmpty()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun isPhaseUnlocked(phaseId: Int): Boolean {
        if (phaseId <= 1) return true
        return getCompletedPhaseIds().contains(phaseId - 1)
    }

    fun completePhase(phaseId: Int, xpEarned: Int) {
        val currentDone = getCompletedPhaseIds().toMutableSet()
        currentDone.add(phaseId)
        val newXp = getTotalXp() + xpEarned
        prefs.edit()
            .putInt("total_xp", newXp)
            .putStringSet("completed_phases", currentDone.map { it.toString() }.toSet())
            .apply()
    }
}