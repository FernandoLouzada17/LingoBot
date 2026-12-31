package com.louzada.lingobot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {

    private lateinit var voiceController: VoiceController
    private lateinit var geminiRepository: GeminiRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        voiceController = VoiceController(this, BuildConfig.GEMINI_API_KEY)
        geminiRepository = GeminiRepository(BuildConfig.GEMINI_API_KEY)

        val futuristicColors = darkColorScheme(
            primary = Color(0xFF38BDF8),
            secondary = Color(0xFFA78BFA),
            background = Color(0xFF040914),
            surface = Color(0xFF081022),
            onPrimary = Color(0xFF040914),
            onBackground = Color(0xFFF8FAFC),
            onSurface = Color(0xFFF8FAFC)
        )

        setContent {
            MaterialTheme(colorScheme = futuristicColors) {
                var selectedTab by remember { mutableIntStateOf(0) }
                val navItemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF040914),
                    selectedTextColor = Color(0xFF38BDF8),
                    indicatorColor = Color(0xFF38BDF8),
                    unselectedIconColor = Color(0xFF94A3B8),
                    unselectedTextColor = Color(0xFF94A3B8)
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color(0xFF040914),
                    bottomBar = {
                        NavigationBar(containerColor = Color(0xFF081022)) {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = {
                                    voiceController.stopSpeaking()
                                    selectedTab = 0
                                },
                                colors = navItemColors,
                                icon = { Icon(Icons.Rounded.School, contentDescription = "Fases") },
                                label = { Text("Trilha") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = {
                                    voiceController.stopSpeaking()
                                    selectedTab = 1
                                },
                                colors = navItemColors,
                                icon = { Icon(Icons.Rounded.Forum, contentDescription = "Chat IA") },
                                label = { Text("Chat IA") }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (selectedTab == 0) {
                            LessonPathScreen(
                                repository = geminiRepository,
                                voiceController = voiceController
                            )
                        } else {
                            TutorScreen(
                                repository = geminiRepository,
                                voiceController = voiceController
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        voiceController.destroy()
    }
}