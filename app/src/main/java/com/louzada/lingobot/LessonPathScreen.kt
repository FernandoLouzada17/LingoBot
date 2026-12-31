package com.louzada.lingobot

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val GlassCard = Color(0xCC0D162B)
private val GlassBar = Color(0xDE081022)
private val TxtMain = Color(0xFFF8FAFC)
private val TxtSub = Color(0xFFCBD5E1)

@Composable
fun LessonPathScreen(
    repository: GeminiRepository,
    voiceController: VoiceController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val progressManager = remember { ProgressManager(context) }

    var totalXp by remember { mutableIntStateOf(progressManager.getTotalXp()) }
    var completedIds by remember { mutableStateOf(progressManager.getCompletedPhaseIds()) }
    var activePhase by remember { mutableStateOf<LessonPhase?>(null) }
    var isSpeaking by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    var voiceMode by remember { mutableStateOf(voiceController.voiceMode) }
    var homeTheme by remember { mutableStateOf(StageTheme.CYBER_NEXUS) }
    var pathRobotAction by remember { mutableStateOf(RobotAction.PATROL) }

    DisposableEffect(voiceController) {
        voiceController.setOnSpeakingStateChanged { speaking -> isSpeaking = speaking }
        voiceController.setOnVoiceStatusChanged { status -> voiceStatus = status }
        onDispose {
            voiceController.setOnSpeakingStateChanged(null)
            voiceController.setOnVoiceStatusChanged(null)
        }
    }

    if (activePhase != null) {
        LessonSessionScreen(
            phase = activePhase!!,
            repository = repository,
            voiceController = voiceController,
            isSpeaking = isSpeaking,
            voiceStatus = voiceStatus,
            onExit = {
                voiceController.stopSpeaking()
                activePhase = null
            },
            onPhaseCompleted = { earnedXp ->
                progressManager.completePhase(activePhase!!.id, earnedXp)
                totalXp = progressManager.getTotalXp()
                completedIds = progressManager.getCompletedPhaseIds()
                val next = LessonCurriculum.phases.firstOrNull { !completedIds.contains(it.id) }
                if (next != null) homeTheme = next.theme
                voiceController.stopSpeaking()
                activePhase = null
            },
            modifier = modifier
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        FuturisticWorldBackground(theme = homeTheme)

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = GlassBar, shadowElevation = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Trilha LingoBot",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = TxtMain
                            )
                            Text(
                                text = voiceStatus ?: "Cada fase tem um mundo futurista exclusivo!",
                                fontSize = 12.sp,
                                color = if (voiceStatus != null) homeTheme.accentColor else TxtSub
                            )
                        }

                        Surface(
                            color = Color(0x33FACC15),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color(0xFFFACC15))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("$totalXp XP", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color(0xFFFEF08A))
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                val themes = StageTheme.entries
                                val next = themes[(themes.indexOf(homeTheme) + 1) % themes.size]
                                homeTheme = next
                                pathRobotAction = RobotAction.CELEBRATE
                                voiceController.speakPortuguese("Mudamos para ${next.label}!")
                            },
                            colors = AssistChipDefaults.assistChipColors(containerColor = Color(0xAA0F172A), labelColor = TxtMain),
                            border = BorderStroke(1.dp, homeTheme.accentColor.copy(alpha = 0.65f)),
                            leadingIcon = { Icon(Icons.Rounded.Landscape, null, modifier = Modifier.size(16.dp), tint = homeTheme.accentColor) },
                            label = { Text("Fundo: ${homeTheme.label}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )

                        AssistChip(
                            onClick = {
                                val modes = RobotVoiceMode.entries
                                val nextMode = modes[(modes.indexOf(voiceMode) + 1) % modes.size]
                                voiceMode = nextMode
                                voiceController.voiceMode = nextMode
                                voiceController.speakPortuguese("Modo de voz: ${nextMode.label}")
                            },
                            colors = AssistChipDefaults.assistChipColors(containerColor = Color(0xAA0F172A), labelColor = TxtMain),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.65f)),
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(16.dp), tint = Color(0xFF38BDF8)) },
                            label = { Text("Voz: ${voiceMode.label}", fontSize = 12.sp) }
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    InteractiveRobotStage(
                        action = pathRobotAction,
                        isSpeaking = isSpeaking,
                        theme = homeTheme,
                        stageHeight = 150.dp,
                        onRobotTapped = {
                            pathRobotAction = RobotAction.PATROL
                            if (!isSpeaking) {
                                voiceController.speakPortuguese("E aí! Qual fase vamos explorar agora?")
                            }
                        }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(LessonCurriculum.phases, key = { _, p -> p.id }) { index, phase ->
                    val isCompleted = completedIds.contains(phase.id)
                    val isUnlocked = phase.id == 1 || completedIds.contains(phase.id - 1)
                    val isCurrent = isUnlocked && !isCompleted

                    val startPad = when (index % 4) { 1 -> 24.dp; 3 -> 0.dp; else -> 10.dp }
                    val endPad = when (index % 4) { 1 -> 0.dp; 3 -> 24.dp; else -> 10.dp }

                    PhaseCardNode(
                        phase = phase,
                        isUnlocked = isUnlocked,
                        isCompleted = isCompleted,
                        isCurrent = isCurrent,
                        modifier = Modifier.padding(start = startPad, end = endPad),
                        onClick = {
                            if (isUnlocked) {
                                activePhase = phase
                            } else {
                                pathRobotAction = RobotAction.OOPS
                                voiceController.speakPortuguese("Conclua a fase ${phase.id - 1} para liberar ${phase.theme.label}!")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhaseCardNode(
    phase: LessonPhase,
    isUnlocked: Boolean,
    isCompleted: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = phase.theme.accentColor
    val bg = when {
        isCurrent -> Color(0xDD101C36)
        isCompleted -> Color(0xCC092420)
        else -> Color(0xAA0B1222)
    }
    val border = when {
        isCurrent -> accent
        isCompleted -> Color(0xFF34D399)
        else -> Color(0xFF334155)
    }
    val badge = when {
        isCurrent -> accent
        isCompleted -> Color(0xFF10B981)
        else -> Color(0xFF475569)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, border),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(badge),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isCompleted -> Icons.Rounded.CheckCircle
                        isUnlocked -> Icons.Rounded.PlayArrow
                        else -> Icons.Rounded.Lock
                    },
                    contentDescription = null,
                    tint = Color(0xFF040914),
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Surface(color = badge.copy(alpha = 0.20f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "FASE ${phase.id} • ${phase.theme.label.uppercase()}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isUnlocked) accent else Color(0xFF94A3B8),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = phase.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isUnlocked) TxtMain else Color(0xFF94A3B8)
                )
                Text(
                    text = "${phase.difficultyLabel} • ${phase.subtitle}",
                    fontSize = 12.sp,
                    color = TxtSub
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text("+${phase.xpReward} XP", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFACC15))
                if (isCurrent) {
                    Spacer(Modifier.height(4.dp))
                    Text("JOGAR", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                } else if (isCompleted) {
                    Spacer(Modifier.height(4.dp))
                    Text("REVISAR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34D399))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonSessionScreen(
    phase: LessonPhase,
    repository: GeminiRepository,
    voiceController: VoiceController,
    isSpeaking: Boolean,
    voiceStatus: String?,
    onExit: () -> Unit,
    onPhaseCompleted: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoadingLesson by remember { mutableStateOf(true) }

    // Fila de domínio: só remove o exercício quando o aluno ACERTA!
    val pendingQueue = remember { mutableStateListOf<ExerciseItem>() }
    val retryIds = remember { mutableStateListOf<Int>() }
    var totalOriginalSteps by remember { mutableIntStateOf(1) }
    var masteredCount by remember { mutableIntStateOf(0) }
    var totalAttempts by remember { mutableIntStateOf(0) }
    var totalCorrectAttempts by remember { mutableIntStateOf(0) }
    var stepInstanceKey by remember { mutableIntStateOf(0) }

    var hearts by remember { mutableIntStateOf(5) }
    var reloadTrigger by remember { mutableIntStateOf(0) }
    var currentTheme by remember { mutableStateOf(phase.theme) }

    var typedAnswer by remember { mutableStateOf("") }
    val selectedWordIndices = remember { mutableStateListOf<Int>() }
    var selectedChoice by remember { mutableStateOf<String?>(null) }

    var selectedPairEn by remember { mutableStateOf<String?>(null) }
    var selectedPairPt by remember { mutableStateOf<String?>(null) }
    var matchedEnSet by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pairWrongFlash by remember { mutableStateOf(false) }
    var pairMiniCelebrate by remember { mutableStateOf(false) }

    var showHint by remember { mutableStateOf(false) }
    var isChecking by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var micStatus by remember { mutableStateOf<String?>(null) }
    var checkResult by remember { mutableStateOf<WriteCheckResult?>(null) }
    var isFinished by remember { mutableStateOf(false) }

    fun clearExerciseInputs() {
        typedAnswer = ""
        selectedWordIndices.clear()
        selectedChoice = null
        selectedPairEn = null
        selectedPairPt = null
        matchedEnSet = emptySet()
        pairWrongFlash = false
        pairMiniCelebrate = false
        showHint = false
        checkResult = null
        micStatus = null
    }

    fun startEnglishDictation() {
        isListening = true
        micStatus = "Ouvindo você falar em inglês..."
        voiceController.startListening(
            languageTag = "en-US",
            onStart = { isListening = true },
            onResult = { spoken ->
                isListening = false
                micStatus = null
                typedAnswer = spoken
            },
            onError = { err ->
                isListening = false
                micStatus = err
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startEnglishDictation() else micStatus = "Permissão de microfone negada."
    }

    LaunchedEffect(phase.id, reloadTrigger) {
        isLoadingLesson = true
        currentTheme = phase.theme
        hearts = 5
        masteredCount = 0
        totalAttempts = 0
        totalCorrectAttempts = 0
        isFinished = false
        pendingQueue.clear()
        retryIds.clear()
        clearExerciseInputs()

        val result = repository.generatePhaseExercises(phase)
        val loaded = result.getOrDefault(LessonCurriculum.getFallbackExercises(phase))
        pendingQueue.addAll(loaded)
        totalOriginalSteps = loaded.size.coerceAtLeast(1)
        stepInstanceKey++
        isLoadingLesson = false

        // Pré-carrega os áudios da fase inteira em segundo plano para eliminar atraso!
        voiceController.preloadLesson(loaded, phase.level.speechRate)

        loaded.firstOrNull()?.let { first ->
            voiceController.speakPortuguese("Fase ${phase.id}: ${phase.title}. ${first.instructionPt}")
        }
    }

    val currentExercise = pendingQueue.firstOrNull()
    val isCurrentRetry = currentExercise != null && retryIds.contains(currentExercise.id)
    val targetProgress = if (isFinished) 1f else (masteredCount.toFloat() / totalOriginalSteps.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = targetProgress, label = "lesson_progress")

    val leftPairWords = remember(stepInstanceKey) {
        currentExercise?.pairs?.map { it.en }?.shuffled().orEmpty()
    }
    val rightPairWords = remember(stepInstanceKey) {
        currentExercise?.pairs?.map { it.pt }?.shuffled().orEmpty()
    }

    val stageAction = when {
        isChecking -> RobotAction.THINKING
        isListening -> RobotAction.LISTENING
        pairMiniCelebrate || checkResult?.isCorrect == true -> RobotAction.CELEBRATE
        pairWrongFlash || checkResult?.isCorrect == false -> RobotAction.OOPS
        typedAnswer.isNotEmpty() || selectedWordIndices.isNotEmpty() || selectedChoice != null -> RobotAction.PEEKING
        else -> RobotAction.PATROL
    }

    fun advanceAfterSuccess() {
        val finishedEx = pendingQueue.firstOrNull()
        if (finishedEx != null) {
            pendingQueue.removeAt(0)
            retryIds.remove(finishedEx.id)
            masteredCount++
        }
        clearExerciseInputs()
        stepInstanceKey++

        if (pendingQueue.isEmpty()) {
            isFinished = true
        } else {
            val nextEx = pendingQueue.first()
            val prefix = if (retryIds.contains(nextEx.id)) "Hora de acertar a questão que ficou pendente! " else ""
            voiceController.speakPortuguese("$prefix${nextEx.instructionPt}")
        }
    }

    fun requeueAfterMistake() {
        if (hearts == 0) {
            checkResult = null
            return
        }
        val failedEx = pendingQueue.firstOrNull() ?: return
        pendingQueue.removeAt(0)
        if (!retryIds.contains(failedEx.id)) {
            retryIds.add(failedEx.id)
        }
        // Coloca a questão errada no final da fila (se for a última, repete imediatamente!)
        pendingQueue.add(failedEx)

        clearExerciseInputs()
        stepInstanceKey++

        val nextEx = pendingQueue.first()
        val speech = if (pendingQueue.size == 1) {
            "Vamos tentar mais uma vez! ${nextEx.instructionPt}"
        } else if (retryIds.contains(nextEx.id)) {
            "Hora da revisão! ${nextEx.instructionPt}"
        } else {
            nextEx.instructionPt
        }
        voiceController.speakPortuguese(speech)
    }

    fun checkPairAttempt(enWord: String, ptWord: String) {
        val exercise = currentExercise ?: return
        val isMatch = exercise.pairs.any { it.en == enWord && it.pt == ptWord }
        if (isMatch) {
            val updated = matchedEnSet + enWord
            matchedEnSet = updated
            selectedPairEn = null
            selectedPairPt = null
            if (updated.size >= exercise.pairs.size) {
                totalAttempts++
                totalCorrectAttempts++
                checkResult = WriteCheckResult(
                    isCorrect = true,
                    feedbackPt = "Arrasou! Você ligou todos os pares certinho!",
                    betterAnswerEn = exercise.pairs.joinToString(", ") { it.en }
                )
                voiceController.speakQuickFeedback(
                    isCorrect = true,
                    englishAnswer = null,
                    englishRate = phase.level.speechRate
                )
            } else {
                scope.launch {
                    pairMiniCelebrate = true
                    delay(650L)
                    pairMiniCelebrate = false
                }
            }
        } else {
            scope.launch {
                pairWrongFlash = true
                delay(550L)
                pairWrongFlash = false
                selectedPairEn = null
                selectedPairPt = null
            }
        }
    }

    fun submitAnswer() {
        val exercise = currentExercise ?: return
        if (isChecking || checkResult != null) return

        val finalUserText = when (exercise.type) {
            ExerciseType.WORD_BANK -> selectedWordIndices.mapNotNull { exercise.wordBank.getOrNull(it) }.joinToString(" ")
            ExerciseType.MULTIPLE_CHOICE -> selectedChoice.orEmpty()
            else -> typedAnswer.trim()
        }
        if (finalUserText.isBlank()) return

        isChecking = true
        micStatus = null
        totalAttempts++

        scope.launch {
            val result = repository.evaluateWrittenAnswer(exercise, finalUserText, phase.level)
            val evaluation = result.getOrElse {
                WriteCheckResult(false, "Quase lá! Confira a escrita certa abaixo e tente novamente depois.", exercise.expectedEnglish)
            }
            isChecking = false
            checkResult = evaluation

            if (evaluation.isCorrect) {
                totalCorrectAttempts++
            } else {
                hearts = (hearts - 1).coerceAtLeast(0)
            }

            voiceController.speakQuickFeedback(
                isCorrect = evaluation.isCorrect,
                englishAnswer = evaluation.betterAnswerEn ?: exercise.expectedEnglish,
                englishRate = phase.level.speechRate
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        FuturisticWorldBackground(theme = currentTheme)

        Column(modifier = Modifier.fillMaxSize()) {
            // Barra superior futurista
            Surface(color = GlassBar, shadowElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onExit) {
                        Icon(Icons.Rounded.Close, "Sair", tint = TxtSub)
                    }

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = if (isCurrentRetry) Color(0xFFF59E0B) else currentTheme.accentColor,
                        trackColor = Color(0xFF1E293B)
                    )

                    IconButton(
                        onClick = {
                            val all = StageTheme.entries
                            currentTheme = all[(all.indexOf(currentTheme) + 1) % all.size]
                        }
                    ) {
                        Icon(Icons.Rounded.Landscape, "Mudar cenário", tint = currentTheme.accentColor, modifier = Modifier.size(22.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 6.dp)) {
                        Icon(Icons.Rounded.Favorite, "Vidas", tint = Color(0xFFF43F5E), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("$hearts", fontWeight = FontWeight.ExtraBold, color = Color(0xFFFDA4AF))
                    }
                }
            }

            if (isLoadingLesson) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    InteractiveRobotStage(RobotAction.THINKING, false, currentTheme, 200.dp)
                    Spacer(Modifier.height(18.dp))
                    CircularProgressIndicator(color = currentTheme.accentColor)
                    Spacer(Modifier.height(12.dp))
                    Text("Montando a lição em ${currentTheme.label}...", fontWeight = FontWeight.Bold, color = TxtMain)
                    Text("Fase ${phase.id}: ${phase.title}", fontSize = 13.sp, color = TxtSub)
                }
                return@Column
            }

            if (hearts == 0 && checkResult == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    InteractiveRobotStage(RobotAction.OOPS, isSpeaking, currentTheme, 200.dp)
                    Spacer(Modifier.height(16.dp))
                    Text("Suas vidas acabaram!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = TxtMain)
                    Spacer(Modifier.height(8.dp))
                    Text("Você precisa acertar todas as questões para avançar. Vamos tentar de novo?", textAlign = TextAlign.Center, color = TxtSub)
                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = { reloadTrigger++ },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = currentTheme.accentColor, contentColor = Color(0xFF040914))
                    ) {
                        Icon(Icons.Rounded.Refresh, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Jogar novamente", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onExit) { Text("Voltar para a trilha", color = TxtSub) }
                }
                return@Column
            }

            if (isFinished) {
                val accuracy = if (totalAttempts > 0) {
                    ((totalCorrectAttempts * 100) / totalAttempts).coerceIn(0, 100)
                } else {
                    100
                }
                val earnedXp = phase.xpReward + (masteredCount * 5)

                LaunchedEffect(Unit) {
                    voiceController.speakPortuguese("Parabéns! Você acertou todas as questões da fase ${phase.id} e ganhou $earnedXp pontos!")
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    InteractiveRobotStage(RobotAction.CELEBRATE, isSpeaking, currentTheme, 210.dp)
                    Spacer(Modifier.height(10.dp))
                    Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFACC15), modifier = Modifier.size(46.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("Fase ${phase.id} Dominada!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = TxtMain)
                    Text(phase.title, color = TxtSub)
                    Spacer(Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0x33FACC15)), border = BorderStroke(1.dp, Color(0xFFFACC15)), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("XP GANHO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFDE047))
                                Text("+$earnedXp", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TxtMain)
                            }
                        }
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0x3322C55E)), border = BorderStroke(1.dp, Color(0xFF4ADE80)), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("PRECISÃO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4ADE80))
                                Text("$accuracy%", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TxtMain)
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = { onPhaseCompleted(earnedXp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E), contentColor = Color(0xFF040914))
                    ) {
                        Text("Desbloquear Próxima Fase", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                return@Column
            }

            val exercise = currentExercise ?: return@Column

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = if (isCurrentRetry) Color(0x33F59E0B) else currentTheme.accentColor.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            border = if (isCurrentRetry) BorderStroke(1.dp, Color(0xFFF59E0B)) else null
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isCurrentRetry) Icons.Rounded.Replay else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isCurrentRetry) Color(0xFFFBBF24) else currentTheme.accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isCurrentRetry) "REVISÃO DE ERRO" else exercise.type.badge.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isCurrentRetry) Color(0xFFFBBF24) else currentTheme.accentColor
                                )
                            }
                        }
                    }

                    val pendingInfo = if (retryIds.isNotEmpty()) " • ${retryIds.size} pendente" else ""
                    Text(
                        text = voiceStatus ?: "Acertos $masteredCount/$totalOriginalSteps$pendingInfo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (voiceStatus != null) currentTheme.accentColor else TxtSub
                    )
                }

                Spacer(Modifier.height(8.dp))

                InteractiveRobotStage(
                    action = stageAction,
                    isSpeaking = isSpeaking,
                    theme = currentTheme,
                    stageHeight = 162.dp,
                    onRobotTapped = {
                        if (!isSpeaking && !isChecking) {
                            voiceController.speakPortuguese(exercise.instructionPt)
                        }
                    }
                )

                Spacer(Modifier.height(10.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = GlassCard),
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (isCurrentRetry) Color(0xFFF59E0B) else currentTheme.accentColor.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (isCurrentRetry) "Vamos tentar de novo até acertar! ${exercise.instructionPt}" else exercise.instructionPt,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrentRetry) Color(0xFFFBBF24) else currentTheme.accentColor
                        )

                        if (exercise.type != ExerciseType.TEACH_CARD && exercise.type != ExerciseType.MATCH_PAIRS) {
                            Spacer(Modifier.height(6.dp))
                            Text(exercise.promptText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TxtMain)
                        }

                        if (!exercise.audioEnglish.isNullOrBlank() && exercise.type != ExerciseType.TEACH_CARD) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { voiceController.speakEnglish(exercise.audioEnglish, phase.level.speechRate) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Ouvir", tint = currentTheme.accentColor, modifier = Modifier.size(19.dp))
                                }
                                Text("Ouvir", fontSize = 12.sp, color = currentTheme.accentColor, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(10.dp))
                                IconButton(
                                    onClick = { voiceController.speakEnglish(exercise.audioEnglish, 0.62f) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Speed, "Devagar", tint = TxtSub, modifier = Modifier.size(18.dp))
                                }
                                Text("Devagar", fontSize = 12.sp, color = TxtSub)
                            }
                        }

                        if (exercise.hintPt.isNotBlank() && exercise.type != ExerciseType.TEACH_CARD) {
                            Spacer(Modifier.height(4.dp))
                            if (showHint) {
                                Surface(color = Color(0x33FACC15), shape = RoundedCornerShape(10.dp)) {
                                    Text("Dica: ${exercise.hintPt}", fontSize = 13.sp, color = Color(0xFFFEF08A), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            } else {
                                TextButton(onClick = { showHint = true }, contentPadding = PaddingValues(0.dp)) {
                                    Icon(Icons.Rounded.Lightbulb, null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Precisa de uma dica?", fontSize = 12.sp, color = Color(0xFFFDE047))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                when (exercise.type) {
                    ExerciseType.TEACH_CARD -> {
                        val neonBorders = listOf(Color(0xFF38BDF8), Color(0xFF34D399), Color(0xFFFACC15), Color(0xFFF472B6))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            exercise.pairs.forEachIndexed { idx, vocab ->
                                val bColor = neonBorders[idx % neonBorders.size]
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = GlassCard),
                                    border = BorderStroke(1.5.dp, bColor.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { voiceController.speakEnglish(vocab.en, phase.level.speechRate) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(vocab.en, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = bColor)
                                            Text(vocab.pt, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TxtMain)
                                            if (vocab.pronunciationHint.isNotBlank()) {
                                                Text("Pronúncia: ${vocab.pronunciationHint}", fontSize = 12.sp, color = TxtSub)
                                            }
                                        }
                                        IconButton(
                                            onClick = { voiceController.speakEnglish(vocab.en, phase.level.speechRate) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(bColor.copy(alpha = 0.2f), CircleShape)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Ouvir", tint = bColor)
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        IconButton(
                                            onClick = { voiceController.speakEnglish(vocab.en, 0.62f) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(Color(0x33FFFFFF), CircleShape)
                                        ) {
                                            Icon(Icons.Rounded.Speed, "Devagar", tint = TxtSub, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ExerciseType.MATCH_PAIRS -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("INGLÊS", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = currentTheme.accentColor)
                                leftPairWords.forEach { enWord ->
                                    val isMatched = matchedEnSet.contains(enWord)
                                    val isSelected = selectedPairEn == enWord
                                    val bg = when {
                                        isMatched -> Color(0x4422C55E)
                                        isSelected && pairWrongFlash -> Color(0x55EF4444)
                                        isSelected -> currentTheme.accentColor.copy(alpha = 0.28f)
                                        else -> GlassCard
                                    }
                                    val brd = when {
                                        isMatched -> Color(0xFF4ADE80)
                                        isSelected && pairWrongFlash -> Color(0xFFF43F5E)
                                        isSelected -> currentTheme.accentColor
                                        else -> Color(0xFF334155)
                                    }
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = bg),
                                        border = BorderStroke(if (isSelected || isMatched) 2.dp else 1.dp, brd),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !isMatched && !pairWrongFlash && checkResult == null) {
                                                voiceController.speakEnglish(enWord, phase.level.speechRate)
                                                selectedPairEn = enWord
                                                selectedPairPt?.let { ptNow -> checkPairAttempt(enWord, ptNow) }
                                            }
                                    ) {
                                        Row(Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(enWord, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TxtMain, modifier = Modifier.weight(1f))
                                            if (isMatched) Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("PORTUGUÊS", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = currentTheme.secondaryColor)
                                rightPairWords.forEach { ptWord ->
                                    val isMatched = exercise.pairs.any { it.pt == ptWord && matchedEnSet.contains(it.en) }
                                    val isSelected = selectedPairPt == ptWord
                                    val bg = when {
                                        isMatched -> Color(0x4422C55E)
                                        isSelected && pairWrongFlash -> Color(0x55EF4444)
                                        isSelected -> currentTheme.secondaryColor.copy(alpha = 0.28f)
                                        else -> GlassCard
                                    }
                                    val brd = when {
                                        isMatched -> Color(0xFF4ADE80)
                                        isSelected && pairWrongFlash -> Color(0xFFF43F5E)
                                        isSelected -> currentTheme.secondaryColor
                                        else -> Color(0xFF334155)
                                    }
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = bg),
                                        border = BorderStroke(if (isSelected || isMatched) 2.dp else 1.dp, brd),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !isMatched && !pairWrongFlash && checkResult == null) {
                                                selectedPairPt = ptWord
                                                selectedPairEn?.let { enNow -> checkPairAttempt(enNow, ptWord) }
                                            }
                                    ) {
                                        Row(Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(ptWord, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TxtMain, modifier = Modifier.weight(1f))
                                            if (isMatched) Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ExerciseType.MULTIPLE_CHOICE -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            exercise.options.forEach { option ->
                                val isSelected = selectedChoice == option
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) currentTheme.accentColor.copy(alpha = 0.25f) else GlassCard
                                    ),
                                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) currentTheme.accentColor else Color(0xFF334155)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = checkResult == null && !isChecking) {
                                            selectedChoice = option
                                            voiceController.speakEnglish(option, phase.level.speechRate)
                                        }
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(option, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TxtMain, modifier = Modifier.weight(1f))
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = if (isSelected) currentTheme.accentColor else TxtSub, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    ExerciseType.WORD_BANK -> {
                        Surface(
                            color = GlassCard,
                            border = BorderStroke(1.5.dp, currentTheme.accentColor.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (selectedWordIndices.isEmpty()) {
                                Text("Toque nas palavras abaixo na ordem certa...", color = TxtSub, fontSize = 14.sp, modifier = Modifier.padding(14.dp))
                            } else {
                                FlowRow(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    selectedWordIndices.forEachIndexed { pos, wordIndex ->
                                        val word = exercise.wordBank.getOrNull(wordIndex).orEmpty()
                                        SuggestionChip(
                                            onClick = { if (checkResult == null) selectedWordIndices.removeAt(pos) },
                                            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = currentTheme.accentColor.copy(alpha = 0.25f), labelColor = TxtMain),
                                            border = BorderStroke(1.dp, currentTheme.accentColor),
                                            label = { Text(word, fontWeight = FontWeight.Bold) }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            exercise.wordBank.forEachIndexed { wordIndex, word ->
                                val isUsed = selectedWordIndices.contains(wordIndex)
                                OutlinedButton(
                                    onClick = {
                                        if (!isUsed && checkResult == null) {
                                            selectedWordIndices.add(wordIndex)
                                            voiceController.speakEnglish(word, phase.level.speechRate)
                                        }
                                    },
                                    enabled = !isUsed && checkResult == null,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, if (isUsed) Color(0xFF1E293B) else currentTheme.accentColor.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = GlassCard, contentColor = TxtMain),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Text(word, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    ExerciseType.FILL_BLANK, ExerciseType.TRANSLATE_WRITE -> {
                        val placeholder = if (exercise.type == ExerciseType.FILL_BLANK) {
                            "Digite apenas a palavra que falta..."
                        } else {
                            "Escreva em inglês (ou toque no microfone)..."
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = typedAnswer,
                                onValueChange = { typedAnswer = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text(placeholder, color = Color(0xFF94A3B8)) },
                                enabled = !isChecking && checkResult == null,
                                shape = RoundedCornerShape(16.dp),
                                minLines = if (exercise.type == ExerciseType.FILL_BLANK) 1 else 2,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submitAnswer() }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = currentTheme.accentColor,
                                    unfocusedBorderColor = Color(0xFF334155),
                                    focusedContainerColor = GlassCard,
                                    unfocusedContainerColor = GlassCard
                                )
                            )

                            Spacer(Modifier.width(8.dp))

                            IconButton(
                                onClick = {
                                    if (checkResult != null || isChecking) return@IconButton
                                    if (isListening) {
                                        voiceController.stopListening()
                                        isListening = false
                                        micStatus = null
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (granted) startEnglishDictation() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                enabled = !isChecking && checkResult == null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(if (isListening) Color(0xFFEF4444) else currentTheme.accentColor, CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = "Falar em inglês",
                                    tint = Color(0xFF040914)
                                )
                            }
                        }

                        if (!micStatus.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(micStatus!!, fontSize = 12.sp, color = if (isListening) currentTheme.accentColor else Color(0xFFFDA4AF))
                        }
                    }
                }
            }

            // Rodapé de ação com reforço obrigatório de acerto
            val evaluation = checkResult
            when {
                exercise.type == ExerciseType.TEACH_CARD -> {
                    Surface(color = GlassBar, shadowElevation = 8.dp) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Button(
                                onClick = { advanceAfterSuccess() },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E), contentColor = Color(0xFF040914))
                            ) {
                                Text("ENTENDI! VAMOS JOGAR", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                evaluation == null && exercise.type == ExerciseType.MATCH_PAIRS -> {
                    Surface(color = GlassBar, shadowElevation = 6.dp) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("Pares ligados: ${matchedEnSet.size} de ${exercise.pairs.size}", fontWeight = FontWeight.Bold, color = currentTheme.accentColor)
                        }
                    }
                }

                evaluation == null -> {
                    val hasInput = when (exercise.type) {
                        ExerciseType.WORD_BANK -> selectedWordIndices.isNotEmpty()
                        ExerciseType.MULTIPLE_CHOICE -> selectedChoice != null
                        else -> typedAnswer.isNotBlank()
                    }
                    Surface(color = GlassBar, shadowElevation = 8.dp) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Button(
                                onClick = { submitAnswer() },
                                enabled = hasInput && !isChecking,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = currentTheme.accentColor,
                                    contentColor = Color(0xFF040914),
                                    disabledContainerColor = Color(0xFF1E293B),
                                    disabledContentColor = Color(0xFF64748B)
                                )
                            ) {
                                if (isChecking) {
                                    CircularProgressIndicator(color = Color(0xFF040914), strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text("Verificando...", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Text("VERIFICAR", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    val bgColor = if (evaluation.isCorrect) Color(0xEE052E1A) else Color(0xEE350A14)
                    val accentRes = if (evaluation.isCorrect) Color(0xFF4ADE80) else Color(0xFFFB7185)
                    val correctText = evaluation.betterAnswerEn ?: exercise.expectedEnglish
                    val isLastInQueue = pendingQueue.size <= 1

                    Surface(color = bgColor, shadowElevation = 10.dp) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                text = when {
                                    evaluation.isCorrect && isCurrentRetry -> "Agora sim! Erro corrigido!"
                                    evaluation.isCorrect -> "Mandou bem!"
                                    else -> "Ainda não — vamos revisar!"
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentRes
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(evaluation.feedbackPt, fontSize = 14.sp, color = TxtMain)

                            if (!evaluation.isCorrect) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (isLastInQueue) {
                                        "Acerte esta questão para concluir e liberar o próximo nível."
                                    } else {
                                        "Esta questão voltará no final da fase até você acertar."
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFDE047)
                                )
                            }

                            if (correctText.isNotBlank() && exercise.type != ExerciseType.MATCH_PAIRS) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0x55000000), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Em inglês:", fontSize = 11.sp, color = TxtSub)
                                        Text(correctText, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                    IconButton(onClick = { voiceController.speakEnglish(correctText, phase.level.speechRate) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Ouvir", tint = accentRes)
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (evaluation.isCorrect) {
                                        advanceAfterSuccess()
                                    } else {
                                        requeueAfterMistake()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accentRes, contentColor = Color(0xFF040914))
                            ) {
                                val buttonLabel = when {
                                    evaluation.isCorrect && isLastInQueue -> "CONCLUIR FASE"
                                    evaluation.isCorrect -> "CONTINUAR"
                                    isLastInQueue -> "TENTAR NOVAMENTE AGORA"
                                    else -> "ENTENDI — REFAZER NO FINAL"
                                }
                                Text(buttonLabel, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}