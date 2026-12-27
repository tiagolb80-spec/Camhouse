package br.com.camhouse.app

import android.content.Intent
import android.os.Bundle
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Night = Color(0xFF080E18)
private val Panel = Color(0xFF111C2B)
private val Panel2 = Color(0xFF172438)
private val Cyan = Color(0xFF55D6E8)
private val Muted = Color(0xFF91A3B8)
private val White = Color(0xFFF4F8FC)

data class CameraEntry(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val path: String,
    val username: String,
    val encryptedPassword: String
)

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("camhouse_native", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 14, 24)
        window.navigationBarColor = android.graphics.Color.rgb(8, 14, 24)
        setContent {
            CamhouseTheme {
                var cameras by remember { mutableStateOf(loadCameras()) }
                var showAdd by remember { mutableStateOf(false) }
                var message by remember { mutableStateOf("Sua privacidade em boas mãos.") }

                Scaffold(containerColor = Night) { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding)
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ShieldMark()
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("CAMHOUSE", color = White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                                Text("MONITORAMENTO PRIVADO", color = Cyan, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                            }
                            Surface(color = Color(0xFF12313A), shape = RoundedCornerShape(50)) {
                                Text("● LOCAL", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        Text("Sua casa, sob seu controle.", color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Acompanhe suas câmeras com segurança e simplicidade.", color = Muted, fontSize = 13.sp)
                        Spacer(Modifier.height(22.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("MINHAS CÂMERAS", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
                            Text("${cameras.size}/4", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(12.dp))
                        if (cameras.isEmpty()) {
                            Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                    Text("⌂", color = Cyan, fontSize = 42.sp)
                                    Text("Nenhuma câmera cadastrada", color = White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                    Spacer(Modifier.height(5.dp))
                                    Text("Adicione uma câmera IP compatível com RTSP para começar.", color = Muted, fontSize = 12.sp)
                                }
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f, fill = false)) {
                                items(cameras, key = { it.id }) { camera ->
                                    CameraCard(camera,
                                        onOpen = { openCamera(camera) },
                                        onDelete = {
                                            cameras = cameras.filterNot { it.id == camera.id }
                                            saveCameras(cameras)
                                            message = "Câmera removida."
                                        })
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { showAdd = true },
                            enabled = cameras.size < 4,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Night, disabledContainerColor = Panel2),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("+  ADICIONAR CÂMERA", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(message, color = Muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                }

                if (showAdd) {
                    AddCameraDialog(
                        onDismiss = { showAdd = false },
                        onSave = { name, host, port, path, user, password ->
                            val encrypted = if (password.isBlank()) "" else CryptoVault.encrypt(password)
                            val entry = CameraEntry(java.util.UUID.randomUUID().toString(), name, host, port, path, user, encrypted)
                            cameras = cameras + entry
                            saveCameras(cameras)
                            showAdd = false
                            message = "Câmera salva neste aparelho com senha protegida."
                        }
                    )
                }
            }
        }
    }

    private fun loadCameras(): List<CameraEntry> {
        return try {
            val array = JSONArray(prefs.getString("cameras", "[]"))
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                CameraEntry(o.getString("id"), o.getString("name"), o.getString("host"),
                    o.optInt("port", 554), o.optString("path", "/onvif1"),
                    o.optString("username"), o.optString("password"))
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun saveCameras(list: List<CameraEntry>) {
        val array = JSONArray()
        list.forEach { c ->
            array.put(JSONObject().put("id", c.id).put("name", c.name).put("host", c.host)
                .put("port", c.port).put("path", c.path).put("username", c.username)
                .put("password", c.encryptedPassword))
        }
        prefs.edit().putString("cameras", array.toString()).apply()
    }

    private fun openCamera(camera: CameraEntry) {
        val password = try {
            if (camera.encryptedPassword.isBlank()) "" else CryptoVault.decrypt(camera.encryptedPassword)
        } catch (_: Exception) { "" }
        val auth = if (camera.username.isNotBlank() && password.isNotBlank())
            "${Uri.encode(camera.username)}:${Uri.encode(password)}@" else ""
        val path = if (camera.path.startsWith("/")) camera.path else "/${camera.path}"
        val url = "rtsp://${auth}${camera.host}:${camera.port}$path"
        startActivity(Intent(this, CameraPlayerActivity::class.java).apply {
            putExtra("rtsp_url", url)
            putExtra("camera_host", camera.host)
            putExtra("camera_port", camera.port)
        })
    }
}

@Composable
private fun CamhouseTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Cyan, onPrimary = Night, background = Night, surface = Panel,
        onSurface = White, onBackground = White
    ), content = content)
}

@Composable
private fun ShieldMark() {
    Canvas(Modifier.size(54.dp)) {
        val p = Path().apply {
            moveTo(size.width * .5f, size.height * .04f)
            lineTo(size.width * .9f, size.height * .2f)
            lineTo(size.width * .84f, size.height * .66f)
            quadraticTo(size.width * .75f, size.height * .88f, size.width * .5f, size.height * .98f)
            quadraticTo(size.width * .25f, size.height * .88f, size.width * .16f, size.height * .66f)
            lineTo(size.width * .1f, size.height * .2f)
            close()
        }
        drawPath(p, Cyan.copy(alpha = .12f))
        drawPath(p, Cyan, style = Stroke(width = 2.5.dp.toPx()))
        drawCircle(Cyan, radius = size.minDimension * .14f, center = Offset(size.width * .5f, size.height * .47f), style = Stroke(width = 2.dp.toPx()))
        drawCircle(Cyan, radius = size.minDimension * .055f, center = Offset(size.width * .5f, size.height * .47f))
    }
}

@Composable
private fun CameraCard(camera: CameraEntry, onOpen: () -> Unit, onDelete: () -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Panel2, shape = RoundedCornerShape(12.dp)) {
                    Text("◉", color = Cyan, fontSize = 23.sp, modifier = Modifier.padding(11.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(camera.name, color = White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("${camera.host}:${camera.port}", color = Muted, fontSize = 11.sp)
                }
                Text("● SALVA", color = Color(0xFF7ED9A5), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpen, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Night), shape = RoundedCornerShape(10.dp)) {
                    Text("ASSISTIR AO VIVO", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                OutlinedButton(onClick = onDelete, colors = ButtonDefaults.outlinedButtonColors(contentColor = Muted), shape = RoundedCornerShape(10.dp)) {
                    Text("Remover", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AddCameraDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("554") }
    var path by remember { mutableStateOf("/onvif1") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("Adicionar câmera IP", color = White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                NativeField("Nome da câmera", name, { name = it }, "Ex.: Sala")
                NativeField("Endereço IP", host, { host = it }, "192.168.1.100")
                NativeField("Porta RTSP", port, { port = it }, "554", KeyboardType.Number)
                NativeField("Caminho RTSP", path, { path = it }, "/onvif1")
                NativeField("Usuário", username, { username = it }, "Usuário da câmera")
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Senha") },
                    visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors())
                if (error.isNotBlank()) Text(error, color = Color(0xFFFF8B80), fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = port.toIntOrNull()
                if (name.isBlank()) error = "Informe um nome para a câmera."
                else if (!host.matches(Regex("^(192\\.168\\.\\d{1,3}\\.\\d{1,3}|10\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}|172\\.(1[6-9]|2\\d|3[01])\\.\\d{1,3}\\.\\d{1,3})$"))) error = "Informe um IP privado válido."
                else if (p == null || p !in 1..65535) error = "Porta inválida."
                else if (path.contains("..") || path.contains(" ")) error = "Caminho RTSP inválido."
                else onSave(name.trim(), host, p, if (path.startsWith("/")) path else "/$path", username, password)
            }) { Text("SALVAR", color = Cyan, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCELAR", color = Muted) } }
    )
}

@Composable
private fun NativeField(label: String, value: String, onValueChange: (String) -> Unit, placeholder: String, keyboard: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(value = value, onValueChange = onValueChange, label = { Text(label) },
        placeholder = { Text(placeholder, color = Muted.copy(alpha = .65f)) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard), modifier = Modifier.fillMaxWidth(), colors = fieldColors())
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Cyan, unfocusedBorderColor = Color(0xFF34465C),
    focusedLabelColor = Cyan, unfocusedLabelColor = Muted,
    focusedTextColor = White, unfocusedTextColor = White,
    cursorColor = Cyan, focusedContainerColor = Panel2, unfocusedContainerColor = Panel2
)
