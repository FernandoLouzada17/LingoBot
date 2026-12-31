package com.louzada.lingobot

enum class EnglishLevel(
    val code: String,
    val label: String,
    val speechRate: Float,
    val promptRule: String
) {
    A1(
        code = "A1",
        label = "Básico 1",
        speechRate = 0.78f,
        promptRule = "Converse 100% em português com o aluno no campo messagePt. Ensine 1 palavra, verbo comum ou frase muito curta em inglês por vez no campo englishFocus, coloque o significado e uma dica simples de como se lê em português no englishMeaningPt, e convide o aluno a repetir ou montar uma frase parecida."
    ),
    A2(
        code = "A2",
        label = "Básico 2",
        speechRate = 0.85f,
        promptRule = "Converse em português no campo messagePt explicando verbos, frases do dia a dia e pequenos diálogos. Coloque a frase de prática em inglês no englishFocus com tradução e dica de pronúncia em englishMeaningPt."
    ),
    B1(
        code = "B1",
        label = "Interm. 1",
        speechRate = 0.95f,
        promptRule = "Explique e conduza a aula em português no messagePt, mas proponha respostas um pouco maiores em inglês (presente, passado e futuro) no englishFocus."
    ),
    B2(
        code = "B2",
        label = "Interm. 2",
        speechRate = 1.0f,
        promptRule = "Use português curto nas orientações de messagePt e foque em frases naturais, phrasal verbs e diálogos reais no englishFocus."
    ),
    C1(
        code = "C1",
        label = "Avançado 1",
        speechRate = 1.05f,
        promptRule = "Converse quase tudo em inglês, usando português em messagePt apenas para explicar expressões idiomáticas, tom formal/informal e nuances difíceis."
    ),
    C2(
        code = "C2",
        label = "Avançado 2",
        speechRate = 1.1f,
        promptRule = "Imersão avançada em inglês para debates técnicos e fluência nativa, usando messagePt apenas para comentários pontuais de precisão vocabular."
    )
}

enum class RobotMood {
    IDLE, LISTENING, THINKING, HAPPY, CURIOUS, ENCOURAGING
}

data class TutorResponse(
    val messagePt: String,
    val englishFocus: String?,
    val englishMeaningPt: String?,
    val hasError: Boolean,
    val correctedText: String?,
    val explanationPt: String?,
    val mood: RobotMood,
    val quickReplies: List<String>
)

data class ChatMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val textMain: String,
    val englishFocus: String? = null,
    val englishMeaningPt: String? = null,
    val hasError: Boolean = false,
    val correctedText: String? = null,
    val explanationPt: String? = null,
    val quickReplies: List<String> = emptyList(),
    val includeInApiHistory: Boolean = true
)