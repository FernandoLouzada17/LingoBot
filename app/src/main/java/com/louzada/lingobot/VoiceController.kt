package com.louzada.lingobot

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Base64
import android.util.Log
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.sin

enum class RobotVoiceMode(val label: String) {
    HUMAN_ROBOT("Robô Natural"),
    FAST_OFFLINE("Robô Rápido"),
    CLASSIC_ROBOT("Robô Clássico"),
    PURE_HUMAN("100% Humano")
}

class VoiceController(
    private val context: Context,
    private val apiKey: String = ""
) {

    private data class VoiceClip(
        val text: String,
        val stylePrompt: String,
        val playbackSpeed: Float,
        val isEnglish: Boolean
    )

    private data class TtsAttemptResult(
        val success: Boolean,
        val httpCode: Int? = null
    )

    private val client = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(4, 5, TimeUnit.MINUTES))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val primaryTtsModel = "gemini-3.8-flash-lite-tts"
    private val backupTtsModel = "gemini-3.8-flash-tts"
    private val voiceName = "Puck"

    private val playbackExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val playGeneration = AtomicInteger(0)

    private val cacheDir = File(context.cacheDir, "lingobot_voice_v5").apply { mkdirs() }
    private val ptBrLocale = Locale.forLanguageTag("pt-BR")

    // Motor local para síntese em arquivo WAV + filtro DSP de robô (sem 429 e ~100ms)
    private var localTts: TextToSpeech? = null
    private val localTtsInitLatch = CountDownLatch(1)
    private val localTtsLock = Any()
    private val synthLatches = ConcurrentHashMap<String, CountDownLatch>()
    private val synthErrors = ConcurrentHashMap<String, Boolean>()

    @Volatile
    private var isLocalTtsReady = false

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var activeCall: Call? = null

    @Volatile
    private var geminiCooldownUntil: Long = 0L

    @Volatile
    var voiceMode: RobotVoiceMode = RobotVoiceMode.HUMAN_ROBOT

    private var speechRecognizer: SpeechRecognizer? = null
    private var onSpeakingChanged: ((Boolean) -> Unit)? = null
    private var onVoiceStatusChanged: ((String?) -> Unit)? = null

    private val memoryCache = object : LinkedHashMap<String, ByteArray>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean {
            return size > 60
        }
    }

    companion object {
        private const val TAG = "LingoBotVoice"
        private const val STYLE_PT = "warm natural young male Brazilian Portuguese friend"
        private const val STYLE_EN = "clear natural friendly American English male tutor"
        private const val QUICK_SUCCESS_PT = "Mandou bem!"
        private const val QUICK_RETRY_PT = "Quase lá!"

        // Vozes masculinas conhecidas no motor Google TTS do Android
        private val KNOWN_EN_MALE_HINTS = listOf("iol", "iom", "tpd", "iob", "iog", "male")
        private val KNOWN_PT_MALE_HINTS = listOf("ptd", "pte", "ptb", "male")
        private val KNOWN_PT_FEMALE_HINTS = listOf("afs", "ptc", "ptf", "female")
    }

    init {
        localTts = TextToSpeech(context) { status ->
            isLocalTtsReady = (status == TextToSpeech.SUCCESS)
            if (isLocalTtsReady) {
                localTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId != null) {
                            synthLatches.remove(utteranceId)?.countDown()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId != null) {
                            synthErrors[utteranceId] = true
                            synthLatches.remove(utteranceId)?.countDown()
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId != null) {
                            synthErrors[utteranceId] = true
                            synthLatches.remove(utteranceId)?.countDown()
                        }
                    }
                })
            }
            localTtsInitLatch.countDown()
        }
    }

    fun setOnSpeakingStateChanged(listener: ((Boolean) -> Unit)?) {
        onSpeakingChanged = listener
    }

    fun setOnVoiceStatusChanged(listener: ((String?) -> Unit)?) {
        onVoiceStatusChanged = listener
    }

    private fun notifySpeaking(speaking: Boolean) {
        mainHandler.post { onSpeakingChanged?.invoke(speaking) }
    }

    private fun notifyStatus(status: String?) {
        mainHandler.post { onVoiceStatusChanged?.invoke(status) }
    }

    fun preloadLesson(exercises: List<ExerciseItem>, englishRate: Float) {
        // Sem rajadas em segundo plano para preservar a cota da API.
    }

    fun speakPortuguese(text: String, rate: Float = 1.0f) {
        val clean = text.trim()
        if (clean.isBlank()) return
        speakClips(
            listOf(VoiceClip(clean, STYLE_PT, rate.coerceIn(0.82f, 1.25f), isEnglish = false))
        )
    }

    fun speakEnglish(text: String, rate: Float = 0.9f) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val trackSpeed = if (rate <= 0.72f) 0.72f else rate.coerceIn(0.85f, 1.15f)
        speakClips(
            listOf(VoiceClip(clean, STYLE_EN, trackSpeed, isEnglish = true))
        )
    }

    fun speakQuickFeedback(isCorrect: Boolean, englishAnswer: String?, englishRate: Float) {
        val reaction = if (isCorrect) QUICK_SUCCESS_PT else QUICK_RETRY_PT
        val cleanEn = englishAnswer?.trim().orEmpty()
        val speed = if (englishRate <= 0.72f) 0.72f else englishRate.coerceIn(0.85f, 1.12f)

        val clips = mutableListOf(VoiceClip(reaction, STYLE_PT, 1.04f, isEnglish = false))
        if (cleanEn.isNotBlank()) {
            clips.add(VoiceClip(cleanEn, STYLE_EN, speed, isEnglish = true))
        }
        speakClips(clips)
    }

    fun speakLesson(portugueseText: String, englishText: String?, englishRate: Float) {
        val cleanPt = portugueseText.trim()
        val cleanEn = englishText?.trim().orEmpty()
        if (cleanPt.isBlank() && cleanEn.isBlank()) return

        val clips = mutableListOf<VoiceClip>()
        if (cleanPt.isNotBlank()) {
            clips.add(VoiceClip(cleanPt, STYLE_PT, 1.03f, isEnglish = false))
        }
        if (cleanEn.isNotBlank()) {
            val speed = if (englishRate <= 0.72f) 0.72f else englishRate.coerceIn(0.85f, 1.12f)
            clips.add(VoiceClip(cleanEn, STYLE_EN, speed, isEnglish = true))
        }
        speakClips(clips)
    }

    private fun speakClips(clips: List<VoiceClip>) {
        stopSpeaking()
        val currentGen = playGeneration.incrementAndGet()
        val selectedMode = voiceMode

        playbackExecutor.execute {
            var startedSpeaking = false
            try {
                for (clip in clips) {
                    if (playGeneration.get() != currentGen) return@execute

                    // 1. Se já existir áudio do Gemini em cache, toca instantaneamente (0 ms)
                    val geminiCacheKey = buildCacheKey("gemini", clip.text, clip.stylePrompt)
                    val cachedGemini = readAudioCache(geminiCacheKey)
                    if (selectedMode != RobotVoiceMode.FAST_OFFLINE && cachedGemini != null && cachedGemini.isNotEmpty()) {
                        notifyStatus(null)
                        val (pcm, sampleRate) = extractPcmFromAudio(cachedGemini)
                        if (pcm.isNotEmpty()) {
                            if (!startedSpeaking) {
                                startedSpeaking = true
                                notifySpeaking(true)
                            }
                            val filter = StatefulRobotFilter(sampleRate, selectedMode)
                            playFullPcm(filter.process(pcm), sampleRate, selectedMode, clip.playbackSpeed, pitchOverride = null, generation = currentGen)
                        }
                        continue
                    }

                    // 2. Tenta voz neural do Gemini se estiver habilitada e fora de cooldown de 429
                    val canTryGemini = selectedMode != RobotVoiceMode.FAST_OFFLINE &&
                            apiKey.isNotBlank() &&
                            System.currentTimeMillis() >= geminiCooldownUntil

                    if (canTryGemini) {
                        if (!startedSpeaking) notifyStatus("Conectando voz IA...")

                        var attempt = streamAndPlayTts(
                            modelId = primaryTtsModel,
                            text = clip.text,
                            stylePrompt = clip.stylePrompt,
                            cacheKey = geminiCacheKey,
                            mode = selectedMode,
                            playbackSpeed = clip.playbackSpeed,
                            generation = currentGen,
                            onAudioStarted = {
                                if (!startedSpeaking) {
                                    startedSpeaking = true
                                    notifySpeaking(true)
                                }
                            }
                        )

                        if (attempt.success || playGeneration.get() != currentGen) continue

                        // Tenta o segundo modelo apenas se o primeiro não estourou cota geral
                        if (attempt.httpCode != 403) {
                            attempt = streamAndPlayTts(
                                modelId = backupTtsModel,
                                text = clip.text,
                                stylePrompt = clip.stylePrompt,
                                cacheKey = geminiCacheKey,
                                mode = selectedMode,
                                playbackSpeed = clip.playbackSpeed,
                                generation = currentGen,
                                onAudioStarted = {
                                    if (!startedSpeaking) {
                                        startedSpeaking = true
                                        notifySpeaking(true)
                                    }
                                }
                            )
                            if (attempt.success || playGeneration.get() != currentGen) continue
                        }

                        if (attempt.httpCode == 429) {
                            // Evita atrasos repetidos de 429 por 15 minutos e ativa o Robô Rápido automaticamente
                            geminiCooldownUntil = System.currentTimeMillis() + 15 * 60_000L
                            notifyStatus("Cota IA (429) • usando Robô Rápido local")
                        }
                    }

                    // 3. Motor Robô Local (WAV via synthesizeToFile + filtro DSP de robô + voz masculina)
                    if (playGeneration.get() != currentGen) return@execute
                    val localOk = speakWithLocalRobotEngine(
                        clip = clip,
                        mode = selectedMode,
                        generation = currentGen,
                        onAudioStarted = {
                            if (!startedSpeaking) {
                                startedSpeaking = true
                                notifySpeaking(true)
                            }
                        }
                    )

                    if (!localOk && playGeneration.get() == currentGen) {
                        notifyStatus("Voz indisponível neste momento.")
                    }
                }
            } catch (e: Exception) {
                if (playGeneration.get() == currentGen) {
                    Log.w(TAG, "Erro ao reproduzir voz: ${e.message}")
                }
            } finally {
                if (playGeneration.get() == currentGen) {
                    notifySpeaking(false)
                }
            }
        }
    }

    /**
     * Gera o áudio localmente (~100 ms, sem limite de cota), escolhe voz masculina quando disponível
     * e aplica o filtro DSP de robô para nunca soar como a voz feminina padrão do Google.
     */
    private fun speakWithLocalRobotEngine(
        clip: VoiceClip,
        mode: RobotVoiceMode,
        generation: Int,
        onAudioStarted: () -> Unit
    ): Boolean {
        runCatching { localTtsInitLatch.await(2, TimeUnit.SECONDS) }
        val engine = localTts ?: return false
        if (!isLocalTtsReady) return false

        val locale = if (clip.isEnglish) Locale.US else ptBrLocale
        val (selectedVoice, isConfirmedMale) = selectBestLocalMaleVoice(engine, locale, clip.isEnglish)
        val voiceTag = selectedVoice?.name ?: locale.toLanguageTag()

        val localCacheKey = buildCacheKey("local_$voiceTag", clip.text, "")
        var pcmPair = readAudioCache(localCacheKey)?.let { extractPcmFromAudio(it) }

        if (pcmPair == null) {
            val wavBytes = synthesizeLocalWav(engine, locale, selectedVoice, clip.text) ?: return false
            if (playGeneration.get() != generation) return false

            val extracted = extractPcmFromAudio(wavBytes)
            if (extracted.first.isEmpty()) return false
            saveAudioCache(localCacheKey, shortsToBytes(extracted.first))
            pcmPair = extracted
        }

        if (playGeneration.get() != generation) return false

        val (pcm, sampleRate) = pcmPair
        val filterMode = if (mode == RobotVoiceMode.CLASSIC_ROBOT) {
            RobotVoiceMode.CLASSIC_ROBOT
        } else {
            RobotVoiceMode.HUMAN_ROBOT
        }

        // Se o aparelho só tiver a voz feminina instalada no idioma, ajusta o timbre para masculino/robô
        val targetPitch = when {
            !isConfirmedMale && filterMode == RobotVoiceMode.CLASSIC_ROBOT -> 0.80f
            !isConfirmedMale -> 0.77f
            filterMode == RobotVoiceMode.CLASSIC_ROBOT -> 1.06f
            else -> 0.98f
        }

        if (System.currentTimeMillis() >= geminiCooldownUntil) {
            notifyStatus(null)
        }
        onAudioStarted()

        val filter = StatefulRobotFilter(sampleRate, filterMode)
        playFullPcm(
            pcm = filter.process(pcm),
            sampleRate = sampleRate,
            mode = filterMode,
            playbackSpeed = clip.playbackSpeed,
            pitchOverride = targetPitch,
            generation = generation
        )
        return true
    }

    private fun selectBestLocalMaleVoice(
        engine: TextToSpeech,
        locale: Locale,
        isEnglish: Boolean
    ): Pair<Voice?, Boolean> {
        val allVoices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val langVoices = allVoices.filter { v ->
            v.locale.language.equals(locale.language, ignoreCase = true) &&
                    !v.isNetworkConnectionRequired
        }
        if (langVoices.isEmpty()) return null to false

        val maleHints = if (isEnglish) KNOWN_EN_MALE_HINTS else KNOWN_PT_MALE_HINTS

        // 1. Procura voz masculina confirmada do país certo (en-US ou pt-BR)
        val maleVoice = langVoices
            .filter { v ->
                val name = v.name.lowercase()
                maleHints.any { hint -> name.contains(hint) }
            }
            .maxWithOrNull(
                compareBy<Voice> { it.locale.country.equals(locale.country, ignoreCase = true) }
                    .thenBy { it.quality }
            )

        if (maleVoice != null) {
            return maleVoice to true
        }

        // 2. Em português, tenta qualquer voz que não seja a feminina padrão (afs/ptc/ptf)
        if (!isEnglish) {
            val altPtVoice = langVoices
                .filter { v ->
                    val name = v.name.lowercase()
                    KNOWN_PT_FEMALE_HINTS.none { hint -> name.contains(hint) }
                }
                .maxWithOrNull(
                    compareBy<Voice> { it.locale.country.equals(locale.country, ignoreCase = true) }
                        .thenBy { it.quality }
                )
            if (altPtVoice != null) {
                return altPtVoice to false
            }
        }

        // 3. Melhor voz local disponível (o ajuste de pitch garante o timbre de robô)
        val fallbackVoice = langVoices.maxWithOrNull(
            compareBy<Voice> { it.locale.country.equals(locale.country, ignoreCase = true) }
                .thenBy { it.quality }
        )
        return fallbackVoice to false
    }

    private fun synthesizeLocalWav(
        engine: TextToSpeech,
        locale: Locale,
        voice: Voice?,
        text: String
    ): ByteArray? {
        synchronized(localTtsLock) {
            val uttId = "local_${System.nanoTime()}"
            val outFile = File(cacheDir, "$uttId.wav")
            val latch = CountDownLatch(1)
            synthLatches[uttId] = latch
            synthErrors.remove(uttId)

            try {
                if (voice != null) {
                    engine.voice = voice
                } else {
                    engine.language = locale
                }
                engine.setPitch(1.0f)
                engine.setSpeechRate(1.0f)

                val queued = engine.synthesizeToFile(text, Bundle(), outFile, uttId)
                if (queued != TextToSpeech.SUCCESS) {
                    synthLatches.remove(uttId)
                    return null
                }

                val finished = latch.await(6, TimeUnit.SECONDS)
                if (!finished || synthErrors.remove(uttId) == true || !outFile.exists() || outFile.length() < 44L) {
                    return null
                }
                return outFile.readBytes()
            } catch (e: Exception) {
                Log.w(TAG, "Falha no synthesizeToFile: ${e.message}")
                return null
            } finally {
                synthLatches.remove(uttId)
                synthErrors.remove(uttId)
                runCatching { outFile.delete() }
            }
        }
    }

    private fun streamAndPlayTts(
        modelId: String,
        text: String,
        stylePrompt: String,
        cacheKey: String,
        mode: RobotVoiceMode,
        playbackSpeed: Float,
        generation: Int,
        onAudioStarted: () -> Unit
    ): TtsAttemptResult {
        val bodyJson = buildTtsRequestJson(text, stylePrompt)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:streamGenerateContent?alt=sse"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val call = client.newCall(request)
        activeCall = call

        var track: AudioTrack? = null
        var filter: StatefulRobotFilter? = null
        var sampleRate = 24000
        var isFirstChunk = true
        var leftoverByte: Byte? = null
        var playedAnyAudio = false
        var responseCode: Int? = null
        val rawPcmCache = ByteArrayOutputStream()

        try {
            call.execute().use { response ->
                responseCode = response.code
                if (!response.isSuccessful) {
                    val errBody = runCatching { response.body?.string().orEmpty().take(240) }.getOrDefault("")
                    Log.w(TAG, "Stream TTS ($modelId) HTTP ${response.code}: $errBody")
                    return TtsAttemptResult(false, response.code)
                }

                val stream = response.body?.byteStream() ?: return TtsAttemptResult(false, response.code)
                val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))

                while (playGeneration.get() == generation) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isEmpty() || payload == "[DONE]") continue

                    val chunkInfo = extractChunkFromEvent(payload) ?: continue
                    val rawChunk = chunkInfo.first
                    if (rawChunk.isEmpty()) continue

                    var pcmBytes = rawChunk
                    if (isFirstChunk) {
                        isFirstChunk = false
                        sampleRate = chunkInfo.second
                        if (pcmBytes.size >= 44 && isWavHeader(pcmBytes)) {
                            val (headerShorts, wavRate) = extractPcmFromAudio(pcmBytes)
                            sampleRate = wavRate
                            pcmBytes = shortsToBytes(headerShorts)
                        }
                        filter = StatefulRobotFilter(sampleRate, mode)
                        track = createAudioTrack(sampleRate, mode, playbackSpeed, pitchOverride = null)
                        activeTrack = track
                        notifyStatus(null)
                        onAudioStarted()
                        track.play()
                    }

                    val alignedBytes = if (leftoverByte != null) {
                        val combined = ByteArray(1 + pcmBytes.size)
                        combined[0] = leftoverByte!!
                        System.arraycopy(pcmBytes, 0, combined, 1, pcmBytes.size)
                        leftoverByte = null
                        combined
                    } else {
                        pcmBytes
                    }

                    val evenLen = alignedBytes.size and 1.inv()
                    if (alignedBytes.size > evenLen) {
                        leftoverByte = alignedBytes[evenLen]
                    }
                    if (evenLen <= 0) continue

                    if (rawPcmCache.size() < 2_500_000) {
                        rawPcmCache.write(alignedBytes, 0, evenLen)
                    }

                    val shorts = bytesToShorts(alignedBytes, evenLen)
                    val processed = filter?.process(shorts) ?: shorts
                    val audioOut = track ?: continue

                    var offset = 0
                    while (offset < processed.size && playGeneration.get() == generation) {
                        val count = minOf(1024, processed.size - offset)
                        val written = audioOut.write(processed, offset, count, AudioTrack.WRITE_BLOCKING)
                        if (written <= 0) break
                        offset += written
                        playedAnyAudio = true
                    }
                }
            }

            if (playedAnyAudio && playGeneration.get() == generation) {
                val tail = ShortArray((sampleRate * 0.10f).toInt())
                track?.write(tail, 0, tail.size, AudioTrack.WRITE_BLOCKING)

                val cached = rawPcmCache.toByteArray()
                if (cached.isNotEmpty()) {
                    saveAudioCache(cacheKey, cached)
                }
            }

            return TtsAttemptResult(playedAnyAudio, responseCode)
        } catch (e: Exception) {
            if (playGeneration.get() == generation) {
                Log.w(TAG, "Stream interrompido ($modelId): ${e.message}")
            }
            return TtsAttemptResult(playedAnyAudio, responseCode)
        } finally {
            if (activeCall === call) activeCall = null
            track?.let { t ->
                runCatching { t.stop() }
                runCatching { t.release() }
                if (activeTrack === t) activeTrack = null
            }
        }
    }

    private fun buildTtsRequestJson(text: String, stylePrompt: String): JsonObject {
        val partObj = JsonObject().apply {
            addProperty("text", text)
            if (stylePrompt.isNotBlank()) {
                add("speechMetadata", JsonObject().apply {
                    addProperty("style", stylePrompt)
                })
            }
        }

        return JsonObject().apply {
            add("contents", JsonArray().apply {
                add(JsonObject().apply {
                    addProperty("role", "user")
                    add("parts", JsonArray().apply { add(partObj) })
                })
            })
            add("generationConfig", JsonObject().apply {
                add("responseModalities", JsonArray().apply { add("AUDIO") })
                add("speechConfig", JsonObject().apply {
                    add("voiceConfig", JsonObject().apply {
                        add("prebuiltVoiceConfig", JsonObject().apply {
                            addProperty("voiceName", voiceName)
                        })
                    })
                })
            })
        }
    }

    private fun extractChunkFromEvent(jsonText: String): Pair<ByteArray, Int>? {
        return try {
            val root = JsonParser.parseString(jsonText).asJsonObject
            val parts = root
                .getAsJsonArray("candidates")
                ?.get(0)?.asJsonObject
                ?.getAsJsonObject("content")
                ?.getAsJsonArray("parts")
                ?: return null

            for (i in 0 until parts.size()) {
                val part = parts.get(i).asJsonObject
                val inlineData = part.getAsJsonObject("inlineData")
                    ?: part.getAsJsonObject("inline_data")
                    ?: continue
                val base64Audio = inlineData.get("data")?.asString
                if (!base64Audio.isNullOrBlank()) {
                    val mime = inlineData.get("mimeType")?.asString
                        ?: inlineData.get("mime_type")?.asString
                        ?: ""
                    val rateMatch = Regex("rate=(\\d+)").find(mime)
                    val parsedRate = rateMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
                    val rate = if (parsedRate != null && parsedRate in 8000..48000) parsedRate else 24000
                    return Base64.decode(base64Audio, Base64.DEFAULT) to rate
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun createAudioTrack(
        sampleRate: Int,
        mode: RobotVoiceMode,
        playbackSpeed: Float,
        pitchOverride: Float?
    ): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3072)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        val pitch = pitchOverride ?: when (mode) {
            RobotVoiceMode.HUMAN_ROBOT -> 1.03f
            RobotVoiceMode.CLASSIC_ROBOT -> 1.11f
            RobotVoiceMode.FAST_OFFLINE -> 0.98f
            RobotVoiceMode.PURE_HUMAN -> 1.0f
        }
        runCatching {
            track.playbackParams = PlaybackParams()
                .setPitch(pitch.coerceIn(0.65f, 1.35f))
                .setSpeed(playbackSpeed.coerceIn(0.65f, 1.35f))
        }
        return track
    }

    private fun playFullPcm(
        pcm: ShortArray,
        sampleRate: Int,
        mode: RobotVoiceMode,
        playbackSpeed: Float,
        pitchOverride: Float?,
        generation: Int
    ) {
        val track = createAudioTrack(sampleRate, mode, playbackSpeed, pitchOverride)
        activeTrack = track

        try {
            if (playGeneration.get() != generation) return
            track.play()

            val chunkSize = 1024
            var offset = 0
            while (offset < pcm.size && playGeneration.get() == generation) {
                val count = minOf(chunkSize, pcm.size - offset)
                val written = track.write(pcm, offset, count, AudioTrack.WRITE_BLOCKING)
                if (written <= 0) break
                offset += written
            }

            if (playGeneration.get() == generation) {
                val tail = ShortArray((sampleRate * 0.10f).toInt())
                track.write(tail, 0, tail.size, AudioTrack.WRITE_BLOCKING)
            }
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
            if (activeTrack === track) activeTrack = null
        }
    }

    private class StatefulRobotFilter(
        private val sampleRate: Int,
        private val mode: RobotVoiceMode
    ) {
        private val delaySec = if (mode == RobotVoiceMode.CLASSIC_ROBOT) 0.0052f else 0.0036f
        private val feedback = if (mode == RobotVoiceMode.CLASSIC_ROBOT) 0.46f else 0.24f
        private val wetMix = if (mode == RobotVoiceMode.CLASSIC_ROBOT) 0.40f else 0.19f
        private val ringMix = if (mode == RobotVoiceMode.CLASSIC_ROBOT) 0.10f else 0.0f
        private val delaySamples = (sampleRate * delaySec).toInt().coerceAtLeast(1)
        private val delayBuffer = FloatArray(delaySamples)
        private var delayIdx = 0
        private var sampleIndex = 0L

        fun process(input: ShortArray): ShortArray {
            if (mode == RobotVoiceMode.PURE_HUMAN) return input
            val output = ShortArray(input.size)
            for (i in input.indices) {
                val dry = input[i].toFloat()
                val delayed = delayBuffer[delayIdx]
                val combOut = (dry + delayed * feedback).coerceIn(-32767f, 32767f)
                delayBuffer[delayIdx] = combOut
                delayIdx++
                if (delayIdx >= delaySamples) delayIdx = 0

                var mixed = dry * (1f - wetMix) + combOut * wetMix
                if (ringMix > 0f) {
                    val carrier = sin(2.0 * PI * 90.0 * sampleIndex / sampleRate).toFloat()
                    mixed = mixed * (1f - ringMix) + (mixed * carrier) * ringMix
                }
                sampleIndex++
                output[i] = (mixed * 0.90f).toInt().coerceIn(-32767, 32767).toShort()
            }
            return output
        }
    }

    private fun isWavHeader(bytes: ByteArray): Boolean {
        return bytes.size >= 44 &&
                bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte()
    }

    private fun extractPcmFromAudio(bytes: ByteArray): Pair<ShortArray, Int> {
        var sampleRate = 24000
        var numChannels = 1
        var dataOffset = 0
        var dataLength = bytes.size

        if (isWavHeader(bytes)) {
            val headerChannels = (bytes[22].toInt() and 0xFF) or ((bytes[23].toInt() and 0xFF) shl 8)
            if (headerChannels in 1..2) numChannels = headerChannels

            val headerRate = (bytes[24].toInt() and 0xFF) or
                    ((bytes[25].toInt() and 0xFF) shl 8) or
                    ((bytes[26].toInt() and 0xFF) shl 16) or
                    ((bytes[27].toInt() and 0xFF) shl 24)
            if (headerRate in 8000..48000) sampleRate = headerRate

            var pos = 12
            while (pos + 8 <= bytes.size) {
                val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
                val chunkSize = (bytes[pos + 4].toInt() and 0xFF) or
                        ((bytes[pos + 5].toInt() and 0xFF) shl 8) or
                        ((bytes[pos + 6].toInt() and 0xFF) shl 16) or
                        ((bytes[pos + 7].toInt() and 0xFF) shl 24)
                if (chunkId == "data") {
                    dataOffset = pos + 8
                    dataLength = chunkSize.coerceIn(0, bytes.size - dataOffset)
                    break
                }
                if (chunkSize <= 0) break
                pos += 8 + chunkSize
            }
        }

        if (numChannels == 2) {
            val frameCount = dataLength / 4
            val mono = ShortArray(frameCount)
            var idx = dataOffset
            for (i in 0 until frameCount) {
                val lLo = bytes[idx].toInt() and 0xFF
                val lHi = bytes[idx + 1].toInt()
                val left = ((lHi shl 8) or lLo).toShort().toInt()
                val rLo = bytes[idx + 2].toInt() and 0xFF
                val rHi = bytes[idx + 3].toInt()
                val right = ((rHi shl 8) or rLo).toShort().toInt()
                mono[i] = ((left + right) / 2).toShort()
                idx += 4
            }
            return mono to sampleRate
        }

        val sampleCount = dataLength / 2
        val pcm = ShortArray(sampleCount)
        var idx = dataOffset
        for (i in 0 until sampleCount) {
            val lo = bytes[idx].toInt() and 0xFF
            val hi = bytes[idx + 1].toInt()
            pcm[i] = ((hi shl 8) or lo).toShort()
            idx += 2
        }
        return pcm to sampleRate
    }

    private fun bytesToShorts(bytes: ByteArray, length: Int): ShortArray {
        val count = length / 2
        val out = ShortArray(count)
        var idx = 0
        for (i in 0 until count) {
            val lo = bytes[idx].toInt() and 0xFF
            val hi = bytes[idx + 1].toInt()
            out[i] = ((hi shl 8) or lo).toShort()
            idx += 2
        }
        return out
    }

    private fun shortsToBytes(shorts: ShortArray): ByteArray {
        val out = ByteArray(shorts.size * 2)
        var idx = 0
        for (s in shorts) {
            val v = s.toInt()
            out[idx++] = (v and 0xFF).toByte()
            out[idx++] = ((v shr 8) and 0xFF).toByte()
        }
        return out
    }

    private fun buildCacheKey(prefix: String, text: String, stylePrompt: String): String {
        val raw = listOf(prefix, voiceName, stylePrompt, text).joinToString("_")
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    private fun readAudioCache(key: String): ByteArray? {
        synchronized(memoryCache) {
            memoryCache[key]?.let { return it }
        }
        val file = File(cacheDir, "$key.pcm")
        if (file.exists() && file.length() > 64L) {
            val bytes = runCatching { file.readBytes() }.getOrNull()
            if (bytes != null) {
                synchronized(memoryCache) { memoryCache[key] = bytes }
                return bytes
            }
        }
        return null
    }

    private fun saveAudioCache(key: String, bytes: ByteArray) {
        synchronized(memoryCache) { memoryCache[key] = bytes }
        runCatching { File(cacheDir, "$key.pcm").writeBytes(bytes) }
    }

    fun stopSpeaking() {
        playGeneration.incrementAndGet()
        runCatching { activeCall?.cancel() }
        activeCall = null
        runCatching {
            activeTrack?.pause()
            activeTrack?.flush()
            activeTrack?.stop()
        }
        notifySpeaking(false)
    }

    fun startListening(
        languageTag: String = "en-US",
        onStart: () -> Unit,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Reconhecimento de voz indisponível neste aparelho.")
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = onStart()
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Não entendi o que foi falado. Tente novamente."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Nenhuma fala detectada."
                        SpeechRecognizer.ERROR_AUDIO -> "Erro ao capturar áudio do microfone."
                        else -> "Erro no microfone (código $error)."
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spokenText = matches?.firstOrNull().orEmpty()
                    if (spokenText.isNotBlank()) onResult(spokenText)
                    else onError("Não foi possível transcrever a fala.")
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val prompt = if (languageTag.startsWith("pt")) "Fale em português..." else "Speak in English..."
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }

        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
    }

    fun destroy() {
        stopSpeaking()
        onSpeakingChanged = null
        onVoiceStatusChanged = null
        playbackExecutor.shutdownNow()
        synthLatches.values.forEach { it.countDown() }
        synthLatches.clear()
        runCatching { localTts?.shutdown() }
        speechRecognizer?.destroy()
    }
}