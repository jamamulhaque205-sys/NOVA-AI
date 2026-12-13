package com.novaai.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ChatMessage(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NovaApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovaApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("nova_settings", 0) }
    var apiKey by remember { mutableStateOf(prefs.getString("api_key", "") ?: "") }
    var model by remember { mutableStateOf(prefs.getString("model", "gpt-4o-mini") ?: "gpt-4o-mini") }
    var showSettings by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf(ChatMessage("হ্যালো! আমি NOVA AI। কীভাবে সাহায্য করতে পারি?", false)) }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF8B9CFF),
        background = Color(0xFF0B1020),
        surface = Color(0xFF151D33)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("NOVA AI", fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Your personal AI assistant", fontSize = 11.sp, color = Color.LightGray)
                        }
                    },
                    actions = { TextButton(onClick = { showSettings = true }) { Text("Settings") } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF111A30))
                )
            },
            containerColor = Color(0xFF0B1020)
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (showSettings) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("AI connection", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("OpenAI-compatible API key (stored on this device)", color = Color.LightGray)
                        OutlinedTextField(
                            value = apiKey, onValueChange = { apiKey = it },
                            label = { Text("API key") }, modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = model, onValueChange = { model = it },
                            label = { Text("Model name") }, modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                prefs.edit().putString("api_key", apiKey.trim()).putString("model", model.trim()).apply()
                                showSettings = false
                            }) { Text("Save") }
                            OutlinedButton(onClick = { showSettings = false }) { Text("Back") }
                        }
                        Text("A valid API key and internet connection are required for AI replies. API usage may cost money.", color = Color(0xFFFFD180), fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages) { msg ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start) {
                                Surface(
                                    color = if (msg.fromUser) Color(0xFF344A87) else Color(0xFF1A2742),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.widthIn(max = 310.dp)
                                ) {
                                    Text(msg.text, Modifier.padding(13.dp), color = Color.White)
                                }
                            }
                        }
                        if (busy) item { Text("NOVA is thinking…", color = Color.LightGray, modifier = Modifier.padding(8.dp)) }
                    }
                    if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80), modifier = Modifier.padding(horizontal = 14.dp))
                    Row(
                        Modifier.fillMaxWidth().background(Color(0xFF111A30)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = input, onValueChange = { input = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Message NOVA…") },
                            maxLines = 4
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            enabled = input.isNotBlank() && !busy,
                            onClick = {
                                val prompt = input.trim()
                                input = ""
                                messages.add(ChatMessage(prompt, true))
                                error = ""
                                if (apiKey.isBlank()) {
                                    error = "আগে Settings-এ গিয়ে API key যোগ করুন।"
                                } else {
                                    busy = true
                                    scope.launch {
                                        try {
                                            val reply = withContext(Dispatchers.IO) { askAI(apiKey, model, messages.toList()) }
                                            messages.add(ChatMessage(reply, false))
                                        } catch (e: Exception) {
                                            error = "উত্তর পাওয়া যায়নি: ${e.message ?: "network/API error"}"
                                        } finally { busy = false }
                                    }
                                }
                            }
                        ) { Text("Send") }
                    }
                }
            }
        }
    }
}

fun askAI(key: String, model: String, history: List<ChatMessage>): String {
    val url = URL("https://api.openai.com/v1/chat/completions")
    val conn = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 20000
        readTimeout = 60000
        doOutput = true
        setRequestProperty("Authorization", "Bearer $key")
        setRequestProperty("Content-Type", "application/json")
    }
    val msgs = JSONArray()
    msgs.put(JSONObject().put("role", "system").put("content", "You are NOVA AI, a helpful personal assistant. Reply in the user's language."))
    history.takeLast(20).forEach {
        msgs.put(JSONObject().put("role", if (it.fromUser) "user" else "assistant").put("content", it.text))
    }
    val body = JSONObject().put("model", model.ifBlank { "gpt-4o-mini" }).put("messages", msgs).put("temperature", 0.7)
    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
    val code = conn.responseCode
    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
    val response = stream.bufferedReader().use { it.readText() }
    conn.disconnect()
    val json = JSONObject(response)
    if (code !in 200..299) {
        val detail = json.optJSONObject("error")?.optString("message") ?: "HTTP $code"
        throw IllegalStateException(detail)
    }
    return json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim()
}
