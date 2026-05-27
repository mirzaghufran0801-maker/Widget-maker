package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.IconButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.collectAsState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            var currentScreen by remember { mutableStateOf("home") }
            val appTheme by WidgetSettingsRepository.getAppTheme(context).collectAsState(initial = "System Default")
            val appBgTheme by WidgetSettingsRepository.getAppBgTheme(context).collectAsState(initial = "Default")

            val darkTheme = when (appTheme) {
                "Light" -> false
                "Dark" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            MyApplicationTheme(darkTheme = darkTheme) {
                val backgroundColor = when (appBgTheme) {
                    "Blue" -> Color(0xFFE3F2FD)
                    "Green" -> Color(0xFFE8F5E9)
                    "Purple" -> Color(0xFFF3E5F5)
                    else -> MaterialTheme.colorScheme.background
                }
                
                val darkBackgroundColor = when (appBgTheme) {
                    "Blue" -> Color(0xFF0D47A1)
                    "Green" -> Color(0xFF1B5E20)
                    "Purple" -> Color(0xFF4A148C)
                    else -> MaterialTheme.colorScheme.background
                }
                
                val actualBackgroundColor = if (darkTheme) darkBackgroundColor else backgroundColor

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = actualBackgroundColor,
                    topBar = {
                        @OptIn(ExperimentalMaterial3Api::class)
                        TopAppBar(
                            title = { Text(if (currentScreen == "home") "AI Widget Maker" else "Settings") },
                            actions = {
                                if (currentScreen == "home") {
                                    IconButton(onClick = { currentScreen = "settings" }) {
                                        Icon(androidx.compose.material.icons.Icons.Filled.Settings, contentDescription = "Settings")
                                    }
                                } else {
                                    IconButton(onClick = { currentScreen = "home" }) {
                                        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = actualBackgroundColor)
                        )
                    }
                ) { innerPadding ->
                    if (currentScreen == "home") {
                        WidgetMakerScreen(modifier = Modifier.padding(innerPadding))
                    } else {
                        SettingsScreen(modifier = Modifier.padding(innerPadding))
                    }
                }
            }
        }
    }
}

val widgetColors = listOf(
    Color(0xFF121212), // Dark
    Color(0xFFFFFFFF), // White
    Color(0xFFE53935), // Red
    Color(0xFF1E88E5), // Blue
    Color(0xFF43A047), // Green
    Color(0xFFFFB300), // Amber
    Color(0xFF8E24AA)  // Purple
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetMakerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var widgetText by remember { mutableStateOf("Hello Widget") }
    var bgColor by remember { mutableStateOf(widgetColors[0]) }
    var textColor by remember { mutableStateOf(widgetColors[1]) }
    var cornerRadius by remember { mutableStateOf(16f) }
    var showIcon by remember { mutableStateOf(false) }
    var aiPrompt by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "AI Widget Maker",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        Text(
            text = "Describe any widget you want, and AI will generate a fully functional layout and logic for your home screen.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        OutlinedTextField(
            value = aiPrompt,
            onValueChange = { aiPrompt = it },
            label = { Text("e.g. A calculator, a counter, a simple to-do state") },
            modifier = Modifier.fillMaxWidth().height(120.dp),
            maxLines = 4
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            "Instructions",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )
        Text(
            "1. Enter a prompt above (like 'Make a purple calculator').\n" +
            "2. Wait for the generation to complete.\n" +
            "3. Pin the widget to your home screen using the button below or by long-pressing the home screen.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.align(Alignment.Start).padding(top = 8.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (aiPrompt.isNotBlank()) {
                    isGenerating = true
                    errorMessage = null
                    coroutineScope.launch {
                        try {
                            val responseString = generateDynamicWidget(aiPrompt)
                            val cleanedResponse = responseString.replace("```json", "").replace("```", "").trim()
                            
                            try {
                                kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString<WidgetSchema>(cleanedResponse)
                            } catch (e: Exception) {
                                throw Exception("AI model returned an invalid layout format. Raw response: $cleanedResponse")
                            }
                            
                            WidgetSettingsRepository.setDynamicWidgetJson(context, cleanedResponse)
                            
                            val appWidgetManager = android.appwidget.AppWidgetManager.getInstance(context)
                            val myProvider = android.content.ComponentName(context, DynamicWidgetReceiver::class.java)
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                if (appWidgetManager.isRequestPinAppWidgetSupported) {
                                    val intent = android.content.Intent(context, PinWidgetReceiver::class.java).apply {
                                        putExtra("schemaJson", cleanedResponse)
                                    }
                                    val successCallback = android.app.PendingIntent.getBroadcast(
                                        context, 0, intent,
                                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_MUTABLE
                                    )
                                    appWidgetManager.requestPinAppWidget(myProvider, null, successCallback)
                                } else {
                                    android.widget.Toast.makeText(context, "Pin widget not supported on your launcher", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                android.widget.Toast.makeText(context, "Pin widget requires Android 8.0+", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "An error occurred"
                            android.util.Log.e("WidgetMaker", "Failed to apply dynamic widget config: $e")
                        } finally {
                            isGenerating = false
                        }
                    }
                } else {
                    val appWidgetManager = android.appwidget.AppWidgetManager.getInstance(context)
                    val myProvider = android.content.ComponentName(context, DynamicWidgetReceiver::class.java)
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        if (appWidgetManager.isRequestPinAppWidgetSupported) {
                            appWidgetManager.requestPinAppWidget(myProvider, null, null)
                        } else {
                            android.widget.Toast.makeText(context, "Pin widget not supported on your launcher", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        android.widget.Toast.makeText(context, "Pin widget requires Android 8.0+", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp), 
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Pin Widget to Home Screen")
            }
        }
    }
}

@Composable
fun ColorRow(selectedColor: Color, onColorSelected: (Color) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        widgetColors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .clickable { onColorSelected(color) }
            ) {
                if (selectedColor == color) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    val appTheme by WidgetSettingsRepository.getAppTheme(context).collectAsState(initial = "System Default")
    val appBgTheme by WidgetSettingsRepository.getAppBgTheme(context).collectAsState(initial = "Default")
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("App Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("AI Widget Maker Version 1.0", style = MaterialTheme.typography.bodyMedium)
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text("Theme Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("App Theme", style = MaterialTheme.typography.bodyMedium)
        val themes = listOf("System Default", "Light", "Dark")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            themes.forEach { theme ->
                FilterChip(
                    selected = appTheme == theme,
                    onClick = { coroutineScope.launch { WidgetSettingsRepository.setAppTheme(context, theme) } },
                    label = { Text(theme) }
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text("Background Color Theme", style = MaterialTheme.typography.bodyMedium)
        val bgThemes = listOf("Default", "Blue", "Green", "Purple")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            bgThemes.forEach { theme ->
                FilterChip(
                    selected = appBgTheme == theme,
                    onClick = { coroutineScope.launch { WidgetSettingsRepository.setAppBgTheme(context, theme) } },
                    label = { Text(theme) }
                )
            }
        }
    }
}
