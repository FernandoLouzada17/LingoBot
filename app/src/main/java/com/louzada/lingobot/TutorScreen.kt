package com.louzada.lingobot

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

@Composable
fun TutorScreen(
    repository: GeminiRepository,
    voiceController: VoiceController
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var currentLevel by remember { mutableStateOf(EnglishLevel.A1) }
    var robotMood by remember { mutableStateOf(RobotMood.HAPPY) }
    var statusText by remember { mutableStateOf("Toque em mim ou mande uma mensagem para conversar!") }
    var inputText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    var micInPortuguese by remember { mutableStateOf(false) }
    var autoSpeak by remember { mutableStateOf(true) }
    var voiceMode by remember { mutableStateOf(voiceController.voiceMode) }
    var tapCount by remember { mutableIntStateOf(0) }

    DisposableEffect(voiceController) {
        voiceController.voiceMode = voiceMode
        voiceController.setOnSpeakingStateChanged { speaking ->
            isSpeaking = speaking
        }
        voiceController.setOnVoiceStatusChanged { status ->
            voiceStatus = status
        }
        onDispose {
            voiceController.setOnSpeakingStateChanged(null)
            voiceController.setOnVoiceStatusChanged(null)
        }
    }

    val tapReactions = remember {
        listOf(
            "Hehe, isso faz cócegas! Vamos praticar mais uma palavra?",
            "Estou pronto! Pode digitar em português ou falar em inglês.",
            "Você está indo super bem! Keep going!",
            "Bip-bop! Quer treinar um verbo novo agora?"
        )
    }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                isUser = false,
                textMain = "Oi! Eu sou o LingoBot. Aqui no chat livre você pode conversar comigo em português e praticar inglês no seu ritmo! Toque no som abaixo para ouvir:",
                englishFocus = "I want to learn English",
                englishMeaningPt = "Eu quero aprender inglês • Dica: 'Ai uónt tu lârn Ínglish'",
                quickReplies = listOf(
                    "I want to learn English",
                    "Quero aprender verbos comuns",
                    "Me ensina palavras do dia a dia"
                ),
                includeInApiHistory = false
            )
        )
    }

    fun submitText(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank() || isLoading) return

        val historySnapshot = messages.toList()
        messages.add(ChatMessage(isUser = true, textMain = text))
        inputText = ""
        isLoading = true
        robotMood = RobotMood.THINKING
        statusText = "LingoBot está preparando sua resposta..."

        scope.launch {
            val result = repository.sendMessage(
                userText = text,
                level = currentLevel,
                history = historySnapshot
            )

            isLoading = false
            result.onSuccess { reply ->
                robotMood = reply.mood
                statusText = "Nível ${currentLevel.code} • Toque no som para ouvir de novo"
                messages.add(
                    ChatMessage(
                        isUser = false,
                        textMain = reply.messagePt,
                        englishFocus = reply.englishFocus,
                        englishMeaningPt = reply.englishMeaningPt,
                        hasError = reply.hasError,
                        correctedText = reply.correctedText,
                        explanationPt = reply.explanationPt,
                        quickReplies = reply.quickReplies
                    )
                )
                if (autoSpeak) {
                    voiceController.speakLesson(
                        portugueseText = reply.messagePt,
                        englishText = reply.englishFocus,
                        englishRate = currentLevel.speechRate
                    )
                }
            }.onFailure { error ->
                robotMood = RobotMood.CURIOUS
                statusText = "Ops! Verifique sua conexão ou chave da API."
                messages.add(
                    ChatMessage(
                        isUser = false,
                        textMain = "Ops, tive um problema para conectar: ${error.localizedMessage ?: "Falha desconhecida"}",
                        includeInApiHistory = false
                    )
                )
            }
        }
    }

    fun startVoiceInput() {
        val langTag = if (micInPortuguese) "pt-BR" else "en-US"
        isListening = true
        robotMood = RobotMood.LISTENING
        statusText = if (micInPortuguese) {
            "Ouvindo você falar em português..."
        } else {
            "Ouvindo você praticar em inglês..."
        }

        voiceController.startListening(
            languageTag = langTag,
            onStart = {
                isListening = true
                robotMood = RobotMood.LISTENING
            },
            onResult = { spoken ->
                isListening = false
                submitText(spoken)
            },
            onError = { errMsg ->
                isListening = false
                robotMood = RobotMood.IDLE
                statusText = errMsg
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceInput()
        } else {
            statusText = "Permissão de microfone negada. Você ainda pode treinar digitando."
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val latestQuickReplies = messages.lastOrNull { !it.isUser }?.quickReplies.orEmpty()
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = Color(0xAA0F172A),
        labelColor = Color(0xFFCBD5E1),
        selectedContainerColor = Color(0xFF0284C7),
        selectedLabelColor = Color.White
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        FuturisticWorldBackground(theme = StageTheme.CYBER_NEXUS)

        Column(modifier = Modifier.fillMaxSize()) {
            // Cabeçalho futurista
            Surface(color = Color(0xD9081022), shadowElevation = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EnglishLevel.entries.forEach { level ->
                            FilterChip(
                                selected = currentLevel == level,
                                onClick = {
                                    currentLevel = level
                                    statusText = "Nível alterado para ${level.code} (${level.label})"
                                },
                                colors = chipColors,
                                label = { Text("${level.code} • ${level.label}", fontSize = 12.sp) }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RobotAvatar(
                            mood = robotMood,
                            isSpeaking = isSpeaking,
                            onTap = {
                                if (!isLoading && !isListening) {
                                    val reaction = tapReactions[tapCount % tapReactions.size]
                                    tapCount++
                                    robotMood = RobotMood.HAPPY
                                    statusText = reaction
                                    if (autoSpeak && !isSpeaking) {
                                        voiceController.speakPortuguese(reaction)
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LingoBot AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFF8FAFC)
                            )
                            Text(
                                text = voiceStatus ?: if (isSpeaking) "Falando com você..." else statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSpeaking || voiceStatus != null) Color(0xFF38BDF8) else Color(0xFFCBD5E1)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            AssistChip(
                                onClick = {
                                    val modes = RobotVoiceMode.entries
                                    val nextMode = modes[(modes.indexOf(voiceMode) + 1) % modes.size]
                                    voiceMode = nextMode
                                    voiceController.voiceMode = nextMode
                                    statusText = "Voz alterada para: ${nextMode.label}"
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color(0xAA0F172A),
                                    labelColor = Color(0xFFF8FAFC)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.65f)),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = Color(0xFF38BDF8)
                                    )
                                },
                                label = { Text("Voz: ${voiceMode.label}", fontSize = 11.sp) }
                            )
                        }
                        IconButton(
                            onClick = {
                                autoSpeak = !autoSpeak
                                if (!autoSpeak) voiceController.stopSpeaking()
                            }
                        ) {
                            Icon(
                                imageVector = if (autoSpeak) {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                },
                                contentDescription = "Ligar ou silenciar voz",
                                tint = if (autoSpeak) Color(0xFF38BDF8) else Color(0xFF64748B)
                            )
                        }
                    }
                }
            }

            // Lista de mensagens
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    ChatBubbleItem(
                        message = message,
                        normalRate = currentLevel.speechRate,
                        onSpeakPortuguese = { text -> voiceController.speakPortuguese(text) },
                        onSpeakEnglish = { text, rate -> voiceController.speakEnglish(text, rate) }
                    )
                }
            }

            // Sugestões rápidas
            if (latestQuickReplies.isNotEmpty() && !isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    latestQuickReplies.forEach { suggestion ->
                        SuggestionChip(
                            onClick = { submitText(suggestion) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = Color(0xCC0D162B),
                                labelColor = Color(0xFF38BDF8)
                            ),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f)),
                            label = { Text(suggestion, fontSize = 13.sp) }
                        )
                    }
                }
            }

            // Barra inferior futurista
            Surface(color = Color(0xE6081022), shadowElevation = 8.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = !micInPortuguese,
                            onClick = { micInPortuguese = false },
                            colors = chipColors,
                            label = { Text("Mic: Inglês (EN)", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = micInPortuguese,
                            onClick = { micInPortuguese = true },
                            colors = chipColors,
                            label = { Text("Mic: Português (PT)", fontSize = 11.sp) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Digite em PT ou pratique em EN...", color = Color(0xFF94A3B8)) },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            enabled = !isLoading,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF38BDF8),
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedContainerColor = Color(0xAA0F172A),
                                unfocusedContainerColor = Color(0xAA0F172A)
                            )
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = {
                                if (isListening) {
                                    voiceController.stopListening()
                                    isListening = false
                                    robotMood = RobotMood.IDLE
                                    statusText = "Escuta interrompida."
                                } else {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED

                                    if (hasPermission) {
                                        startVoiceInput()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .background(
                                    color = if (isListening) Color(0xFFEF4444) else Color(0xFF0EA5E9),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = "Falar no microfone",
                                tint = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = { submitText(inputText) },
                            enabled = inputText.isNotBlank() && !isLoading,
                            modifier = Modifier
                                .size(46.dp)
                                .background(
                                    color = if (inputText.isNotBlank() && !isLoading) {
                                        Color(0xFF38BDF8)
                                    } else {
                                        Color(0xFF334155)
                                    },
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Enviar",
                                tint = if (inputText.isNotBlank() && !isLoading) Color(0xFF040914) else Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    normalRate: Float,
    onSpeakPortuguese: (String) -> Unit,
    onSpeakEnglish: (String, Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        if (!message.isUser && message.hasError && !message.correctedText.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xDD2A1E08)),
                border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .padding(bottom = 6.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Ajuste de Inglês",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFFFBBF24)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = message.correctedText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Color(0xFF4ADE80)
                    )
                    if (!message.explanationPt.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = message.explanationPt,
                            fontSize = 12.sp,
                            color = Color(0xFFFEF3C7)
                        )
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (message.isUser) Color(0xFF0284C7) else Color(0xCC0D162B)
            ),
            border = if (message.isUser) null else BorderStroke(1.dp, Color(0x5538BDF8)),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = message.textMain,
                        color = Color(0xFFF8FAFC),
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!message.isUser) {
                        IconButton(
                            onClick = { onSpeakPortuguese(message.textMain) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Ouvir em português",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                if (!message.isUser && !message.englishFocus.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xAA071329)),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "PRATIQUE EM INGLÊS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = message.englishFocus,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (!message.englishMeaningPt.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = message.englishMeaningPt,
                                    fontSize = 12.sp,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { onSpeakEnglish(message.englishFocus, normalRate) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Ouvir normal",
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text("Ouvir", fontSize = 12.sp, color = Color(0xFF38BDF8))

                                Spacer(modifier = Modifier.width(8.dp))

                                IconButton(
                                    onClick = { onSpeakEnglish(message.englishFocus, 0.62f) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = "Ouvir devagar",
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text("Devagar", fontSize = 12.sp, color = Color(0xFF94A3B8))
                            }
                        }
                    }
                }
            }
        }
    }
}