package com.louzada.lingobot

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class GeminiRepository(private val apiKey: String) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val modelId = "gemini-3.5-flash-lite"

    private data class TutorResponseDto(
        val messagePt: String? = null,
        val englishFocus: String? = null,
        val englishMeaningPt: String? = null,
        val hasError: Boolean? = null,
        val correctedText: String? = null,
        val explanationPt: String? = null,
        val mood: String? = null,
        val quickReplies: List<String>? = null
    )

    private data class VocabPairDto(
        val en: String? = null,
        val pt: String? = null,
        val pronunciationHint: String? = null
    )

    private data class ExerciseDto(
        val type: String? = null,
        val instructionPt: String? = null,
        val promptText: String? = null,
        val expectedEnglish: String? = null,
        val pairs: List<VocabPairDto>? = null,
        val options: List<String>? = null,
        val wordBank: List<String>? = null,
        val hintPt: String? = null,
        val audioEnglish: String? = null
    )

    private data class ExercisesWrapperDto(
        val exercises: List<ExerciseDto>? = null
    )

    private data class WriteCheckDto(
        val isCorrect: Boolean? = null,
        val feedbackPt: String? = null,
        val betterAnswerEn: String? = null
    )

    suspend fun sendMessage(
        userText: String,
        level: EnglishLevel,
        history: List<ChatMessage>
    ): Result<TutorResponse> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Chave GEMINI_API_KEY não encontrada no local.properties.")
            )
        }

        try {
            val systemPrompt = """
                Você é o LingoBot, um robozinho professor de inglês brasileiro, simpático, paciente e didático.
                Nível atual do aluno: ${level.code} (${level.label}).
                Regra do nível: ${level.promptRule}

                REGRAS IMPORTANTES:
                1. A conversa principal com o aluno acontece no campo "messagePt" (em português claro e amigável nos níveis A1 a B2).
                2. Ensine 1 palavra, verbo ou frase prática em inglês por turno no campo "englishFocus" e peça para o aluno repetir ou testar em uma frase curta.
                3. Se o aluno escrever ou falar em português pedindo um assunto, atenda explicando em português e já traga o primeiro exemplo em "englishFocus".
                4. Se o aluno tentar escrever ou falar em inglês: elogie o esforço em "messagePt". Se houver erro de gramática ou grafia, marque "hasError": true, coloque a frase certa em "correctedText" e explique o motivo de forma simples em "explanationPt".

                Responda SEMPRE e EXCLUSIVAMENTE com um JSON válido com estes campos exatos:
                {
                  "messagePt": "Sua conversa, elogio, explicação ou desafio em português.",
                  "englishFocus": "Palavra, verbo ou frase curta em inglês para praticar (ou null).",
                  "englishMeaningPt": "Tradução e dica curta de pronúncia em português.",
                  "hasError": true ou false,
                  "correctedText": "Frase corrigida em inglês (ou null se hasError for false).",
                  "explanationPt": "Explicação curta em português do ajuste (ou null se hasError for false).",
                  "mood": "HAPPY, CURIOUS ou ENCOURAGING",
                  "quickReplies": ["sugestão 1", "sugestão 2", "sugestão 3"]
                }
            """.trimIndent()

            val contentsArray = JsonArray()
            val validHistory = history
                .filter { it.includeInApiHistory }
                .takeLast(8)
                .dropWhile { !it.isUser }

            for (msg in validHistory) {
                val role = if (msg.isUser) "user" else "model"
                val contentText = if (!msg.isUser && !msg.englishFocus.isNullOrBlank()) {
                    "${msg.textMain} [Treino em inglês: ${msg.englishFocus}]"
                } else {
                    msg.textMain
                }
                contentsArray.add(createContentTurn(role, contentText))
            }
            contentsArray.add(createContentTurn("user", userText))

            val cleanJson = executeGeminiJsonRequest(systemPrompt, contentsArray)
                ?: return@withContext Result.failure(Exception("Resposta vazia da IA."))

            val dto = gson.fromJson(cleanJson, TutorResponseDto::class.java)
            val parsedMood = runCatching {
                RobotMood.valueOf((dto.mood ?: "HAPPY").uppercase())
            }.getOrDefault(RobotMood.HAPPY)

            Result.success(
                TutorResponse(
                    messagePt = dto.messagePt ?: "Não consegui entender direitinho. Pode tentar de novo?",
                    englishFocus = dto.englishFocus?.takeIf { it.isNotBlank() },
                    englishMeaningPt = dto.englishMeaningPt?.takeIf { it.isNotBlank() },
                    hasError = dto.hasError ?: false,
                    correctedText = dto.correctedText?.takeIf { it.isNotBlank() },
                    explanationPt = dto.explanationPt?.takeIf { it.isNotBlank() },
                    mood = parsedMood,
                    quickReplies = dto.quickReplies.orEmpty()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generatePhaseExercises(phase: LessonPhase): Result<List<ExerciseItem>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.success(LessonCurriculum.getFallbackExercises(phase))
        }

        try {
            val isBeginner = phase.id <= 3
            val writingRule = if (isBeginner) {
                "No exercício 6 (TRANSLATE_WRITE), peça uma frase MUITO CURTA (apenas 2 a 4 palavras) usando EXATAMENTE as palavras ensinadas no exercício 1."
            } else {
                "No exercício 6 (TRANSLATE_WRITE), peça uma frase natural do nível ${phase.level.code} usando o vocabulário ensinado no exercício 1."
            }

            val systemPrompt = """
                Você é o designer pedagógico do LingoBot. O aluno PRECISA APRENDER PRIMEIRO com jogos antes de escrever!
                Crie EXATAMENTE 6 passos conectados (todos usando o MESMO conjunto de 4 palavras/verbos/frases) para esta fase:
                - Fase ${phase.id}:${phase.title}
                - Nível: ${phase.level.code} (${phase.difficultyLabel})
                - Tema: ${phase.focusTopic}

                REGRA DE OURO: Os exercícios 2, 3, 4, 5 e 6 DEVEM testar EXCLUSIVAMENTE as palavras/verbos/frases apresentados no exercício 1 (TEACH_CARD), nunca palavras surpresa!

                Ordem obrigatória dos 6 exercícios:
                1. type = "TEACH_CARD": Ensina 4 palavras, verbos ou frases curtas essenciais do tema. Preencha "pairs" com 4 objetos { "en", "pt", "pronunciationHint" (como se lê em português, ex: 'Uónt') }.
                2. type = "MATCH_PAIRS": Jogo de ligar os 4 pares que acabou de ensinar! Preencha "pairs" com os 4 pares { "en", "pt" }.
                3. type = "MULTIPLE_CHOICE": Quiz fácil! Coloque em "promptText" um termo em português e em "options" exatamente 4 alternativas em inglês (sendo 1 igual a "expectedEnglish").
                4. type = "WORD_BANK": Montar frase curta em inglês tocando nos blocos! Coloque a frase em português em "promptText", a frase em inglês em "expectedEnglish", e em "wordBank" TODAS as palavras de "expectedEnglish" embaralhadas + 2 palavras extras.
                5. type = "FILL_BLANK": Primeira escrita fácil! Coloque uma frase em inglês com "____" em "promptText" e em "expectedEnglish" APENAS 1 palavra ensinada no passo 1.
                6. type = "TRANSLATE_WRITE": $writingRule

                Responda SEMPRE e EXCLUSIVAMENTE com JSON válido neste formato:
                {
                  "exercises": [
                    {
                      "type": "TEACH_CARD",
                      "instructionPt": "Instrução amigável em português",
                      "promptText": "Título curto ou desafio",
                      "expectedEnglish": "Palavra ou frase correta em inglês",
                      "pairs": [
                        { "en": "Want", "pt": "Querer", "pronunciationHint": "Uónt" }
                      ],
                      "options": [],
                      "wordBank": [],
                      "hintPt": "Dica amigável em português",
                      "audioEnglish": "Frase ou palavras em inglês para ouvir (ou null no quiz/tradução)"
                    }
                  ]
                }
            """.trimIndent()

            val contentsArray = JsonArray().apply {
                add(createContentTurn("user", "Gere os 6 passos progressivos da Fase ${phase.id}:${phase.title}."))
            }

            val cleanJson = executeGeminiJsonRequest(systemPrompt, contentsArray)
                ?: return@withContext Result.success(LessonCurriculum.getFallbackExercises(phase))

            val wrapper = gson.fromJson(cleanJson, ExercisesWrapperDto::class.java)
            val parsedList = wrapper.exercises.orEmpty().mapIndexedNotNull { idx, dto ->
                val type = runCatching {
                    ExerciseType.valueOf((dto.type ?: "MULTIPLE_CHOICE").uppercase())
                }.getOrDefault(ExerciseType.MULTIPLE_CHOICE)

                val prompt = dto.promptText?.trim().orEmpty()
                val expected = dto.expectedEnglish?.trim().orEmpty()

                val parsedPairs = dto.pairs.orEmpty().mapNotNull { p ->
                    val en = p.en?.trim().orEmpty()
                    val pt = p.pt?.trim().orEmpty()
                    if (en.isBlank() || pt.isBlank()) null
                    else VocabPair(en = en, pt = pt, pronunciationHint = p.pronunciationHint?.trim().orEmpty())
                }

                if (type == ExerciseType.TEACH_CARD || type == ExerciseType.MATCH_PAIRS) {
                    if (parsedPairs.size < 2) return@mapIndexedNotNull null
                } else if (prompt.isBlank() || expected.isBlank()) {
                    return@mapIndexedNotNull null
                }

                val parsedOptions = if (type == ExerciseType.MULTIPLE_CHOICE) {
                    val raw = dto.options.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.distinct().toMutableList()
                    if (raw.none { it.equals(expected, ignoreCase = true) }) {
                        raw.add(expected)
                    }
                    raw.shuffled()
                } else {
                    emptyList()
                }

                val parsedBank = if (type == ExerciseType.WORD_BANK) {
                    val raw = dto.wordBank.orEmpty().map { it.trim() }.filter { it.isNotBlank() }
                    if (raw.size >= expected.split(" ").size) {
                        raw.shuffled()
                    } else {
                        expected.replace(Regex("[.?!,]"), "")
                            .split(" ")
                            .filter { it.isNotBlank() }
                            .shuffled()
                    }
                } else {
                    emptyList()
                }

                ExerciseItem(
                    id = idx + 1,
                    type = type,
                    instructionPt = dto.instructionPt?.takeIf { it.isNotBlank() } ?: type.badge,
                    promptText = prompt.ifBlank { phase.title },
                    expectedEnglish = expected.ifBlank { parsedPairs.firstOrNull()?.en.orEmpty() },
                    pairs = parsedPairs,
                    options = parsedOptions,
                    wordBank = parsedBank,
                    hintPt = dto.hintPt?.trim().orEmpty(),
                    audioEnglish = dto.audioEnglish?.takeIf { it.isNotBlank() }
                )
            }

            if (parsedList.size >= 4 && parsedList.any { it.type == ExerciseType.TEACH_CARD }) {
                Result.success(parsedList)
            } else {
                Result.success(LessonCurriculum.getFallbackExercises(phase))
            }
        } catch (e: Exception) {
            Result.success(LessonCurriculum.getFallbackExercises(phase))
        }
    }

    suspend fun evaluateWrittenAnswer(
        exercise: ExerciseItem,
        userAnswer: String,
        level: EnglishLevel
    ): Result<WriteCheckResult> = withContext(Dispatchers.IO) {
        val cleanUser = normalizeForCompare(userAnswer)
        val cleanExpected = normalizeForCompare(exercise.expectedEnglish)

        if (cleanUser == cleanExpected) {
            return@withContext Result.success(
                WriteCheckResult(
                    isCorrect = true,
                    feedbackPt = "Mandou muito bem! Você acertou em cheio!",
                    betterAnswerEn = exercise.expectedEnglish
                )
            )
        }

        if (exercise.type == ExerciseType.WORD_BANK ||
            exercise.type == ExerciseType.MULTIPLE_CHOICE ||
            apiKey.isBlank()
        ) {
            return@withContext Result.success(
                WriteCheckResult(
                    isCorrect = false,
                    feedbackPt = "Quase lá! Veja abaixo como fica em inglês para guardar na memória.",
                    betterAnswerEn = exercise.expectedEnglish
                )
            )
        }

        try {
            val systemPrompt = """
                Você é o corretor paciente do LingoBot (nível ${level.code}).
                Avalie a resposta escrita do aluno brasileiro com carinho:
                - Aceite contrações equivalentes (ex: "I'm" e "I am", "thanks" e "thank you") e sinônimos naturais corretos.
                - Ignore maiúsculas e pontuação final, MAS sinalize erros de ortografia ou gramática com explicação muito simples.

                Responda SEMPRE e EXCLUSIVAMENTE com JSON válido:
                {
                  "isCorrect": true ou false,
                  "feedbackPt": "Explicação curta e encorajadora em português (máximo 2 frases).",
                  "betterAnswerEn": "Melhor forma de escrever em inglês."
                }
            """.trimIndent()

            val checkPrompt = """
                Tipo: ${exercise.type.name}
                Desafio: ${exercise.promptText}
                Referência: ${exercise.expectedEnglish}
                Resposta do aluno: $userAnswer
            """.trimIndent()

            val contentsArray = JsonArray().apply {
                add(createContentTurn("user", checkPrompt))
            }

            val cleanJson = executeGeminiJsonRequest(systemPrompt, contentsArray)
                ?: return@withContext Result.success(
                    WriteCheckResult(
                        isCorrect = false,
                        feedbackPt = "Quase lá! Confira a escrita certinha abaixo.",
                        betterAnswerEn = exercise.expectedEnglish
                    )
                )

            val dto = gson.fromJson(cleanJson, WriteCheckDto::class.java)
            Result.success(
                WriteCheckResult(
                    isCorrect = dto.isCorrect ?: false,
                    feedbackPt = dto.feedbackPt?.takeIf { it.isNotBlank() }
                        ?: if (dto.isCorrect == true) "Excelente resposta!" else "Quase lá! Veja a escrita recomendada abaixo.",
                    betterAnswerEn = dto.betterAnswerEn?.takeIf { it.isNotBlank() } ?: exercise.expectedEnglish
                )
            )
        } catch (e: Exception) {
            Result.success(
                WriteCheckResult(
                    isCorrect = false,
                    feedbackPt = "Confira a escrita correta abaixo para fixar!",
                    betterAnswerEn = exercise.expectedEnglish
                )
            )
        }
    }

    private fun normalizeForCompare(text: String): String {
        return text
            .lowercase()
            .replace(Regex("[^a-z0-9'\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun executeGeminiJsonRequest(systemPrompt: String, contentsArray: JsonArray): String? {
        val bodyJson = JsonObject().apply {
            add("systemInstruction", JsonObject().apply {
                add("parts", JsonArray().apply {
                    add(JsonObject().apply { addProperty("text", systemPrompt) })
                })
            })
            add("contents", contentsArray)
            add("generationConfig", JsonObject().apply {
                addProperty("responseMimeType", "application/json")
            })
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
        val requestBody = bodyJson.toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw Exception("Erro HTTP ${response.code}:$rawBody")
            }

            val root = JsonParser.parseString(rawBody).asJsonObject
            val textPayload = root
                .getAsJsonArray("candidates")
                ?.get(0)?.asJsonObject
                ?.getAsJsonObject("content")
                ?.getAsJsonArray("parts")
                ?.get(0)?.asJsonObject
                ?.get("text")?.asString
                ?: return null

            return textPayload
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
        }
    }

    private fun createContentTurn(role: String, text: String): JsonObject {
        return JsonObject().apply {
            addProperty("role", role)
            add("parts", JsonArray().apply {
                add(JsonObject().apply { addProperty("text", text) })
            })
        }
    }
}