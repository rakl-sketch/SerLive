package id.serlive.app

import androidx.compose.material3.*
import androidx.compose.runtime.*
import org.json.JSONObject
import java.io.*
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.concurrent.thread

private fun OutputStream.varInt(value: Int) {
    var x = value
    while ((x and 0x7F.inv()) != 0) {
        write(x and 0x7F or 0x80)
        x = x ushr 7
    }
    write(x)
}

private fun InputStream.varInt(): Int {
    var result = 0
    for (i in 0 until 5) {
        val b = read()
        if (b < 0) throw EOFException()
        result = result or ((b and 0x7F) shl (7 * i))
        if ((b and 0x80) == 0) return result
    }
    throw IOException("balasan tidak dikenal")
}

fun pingServer(host: String, port: Int): String = Socket().use { socket ->
    socket.connect(InetSocketAddress(host, port), 5000)
    socket.soTimeout = 5000
    val out = socket.getOutputStream()
    val input = DataInputStream(socket.getInputStream())
    val body = ByteArrayOutputStream()
    val name = host.toByteArray()
    body.varInt(0)
    body.varInt(-1)
    body.varInt(name.size)
    body.write(name)
    body.write(port ushr 8)
    body.write(port and 0xFF)
    body.varInt(1)
    out.varInt(body.size())
    body.writeTo(out)
    out.write(byteArrayOf(1, 0))
    out.flush()
    input.varInt()
    check(input.varInt() == 0) { "balasan tidak dikenal" }
    val length = input.varInt()
    check(length in 1..1_000_000) { "balasan tidak dikenal" }
    val bytes = ByteArray(length)
    input.readFully(bytes)
    val json = JSONObject(String(bytes))
    val players = json.optJSONObject("players")
    "Online. Versi ${json.optJSONObject("version")?.optString("name")}, " +
        "pemain ${players?.optInt("online")}/${players?.optInt("max")}"
}

private fun resolve(host: String, port: Int): Pair<String, Int> {
    if (port != 25565) return host to port
    return try {
        val link = URL("https://dns.google/resolve?name=_minecraft._tcp.$host&type=SRV")
        val connection = link.openConnection() as HttpURLConnection
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        val text = connection.inputStream.bufferedReader().use { it.readText() }
        val answers = JSONObject(text).optJSONArray("Answer")
        val record = (0 until (answers?.length() ?: 0))
            .map { answers!!.getJSONObject(it) }
            .firstOrNull { it.optInt("type") == 33 }
        val parts = record?.getString("data")?.split(" ")
        if (parts == null) host to port else parts[3].trimEnd('.') to parts[2].toInt()
    } catch (e: Exception) {
        host to port
    }
}

@Composable
fun ServerTest(host: String, port: String) {
    var result by remember(host, port) { mutableStateOf("") }
    OutlinedButton(onClick = {
        val number = if (port.isBlank()) 25565 else port.toIntOrNull()
        if (host.isBlank() || number == null || number !in 1..65535) {
            result = "Isi alamat dan port yang benar."
        } else {
            result = "Menghubungi server..."
            thread {
                result = try {
                    val (target, targetPort) = resolve(host.trim(), number)
                    pingServer(target, targetPort)
                } catch (e: Exception) {
                    "Gagal: ${e.javaClass.simpleName}: ${e.message}"
                }
            }
        }
    }) { Text("Cek server") }
    Text(result, color = Muted)
}
