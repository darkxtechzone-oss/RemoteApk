package tech.darkx.remote.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.security.interfaces.RSAPublicKey
import javax.net.ssl.SSLSocket

const val PAIRING_PORT = 6467
const val REMOTE_PORT = 6466

class PairingException(message: String, val retryable: Boolean = false) : IOException(message)

/** Android TV Remote v2 ("Polo") pairing messages. */
object Polo {
    private fun outer(field: Int, body: ByteArray) =
        Pb.Writer().int(1, 2).int(2, 200).bytes(field, body).toByteArray()

    // Encoding: type = HEXADECIMAL (3), symbol_length = 6
    private fun encoding() = Pb.Writer().int(1, 3).int(2, 6).toByteArray()

    fun request(clientName: String) =
        outer(10, Pb.Writer().string(1, "atvremote").string(2, clientName).toByteArray())

    fun option() = outer(20, Pb.Writer().bytes(1, encoding()).int(3, 1).toByteArray())
    fun configuration() = outer(30, Pb.Writer().bytes(1, encoding()).int(2, 1).toByteArray())
    fun secret(hash: ByteArray) = outer(40, Pb.Writer().bytes(1, hash).toByteArray())
}

/** One pairing attempt with one TV: begin() shows the code on the TV, submit() finishes. */
class PairingSession(private val host: String, private val clientName: String) {
    private var socket: SSLSocket? = null

    suspend fun begin() = withContext(Dispatchers.IO) {
        val s = Tls.connect(host, PAIRING_PORT, 8000)
        socket = s
        val out = s.outputStream
        val inp = s.inputStream
        Pb.writeFrame(out, Polo.request(clientName)); expectOk(inp)
        Pb.writeFrame(out, Polo.option()); expectOk(inp)
        Pb.writeFrame(out, Polo.configuration()); expectOk(inp)
    }

    suspend fun submit(rawCode: String) = withContext(Dispatchers.IO) {
        val s = socket ?: throw PairingException("Pairing session is closed. Please start again.")
        val code = rawCode.trim()
        if (!Regex("[0-9A-Fa-f]{6}").matches(code)) {
            throw PairingException("The code has 6 characters (0-9 and A-F).", retryable = true)
        }
        val clientKey = ClientIdentity.certificate().publicKey as RSAPublicKey
        val serverKey = s.session.peerCertificates[0].publicKey as RSAPublicKey

        val md = MessageDigest.getInstance("SHA-256")
        md.update(unsigned(clientKey.modulus.toByteArray()))
        md.update(unsigned(clientKey.publicExponent.toByteArray()))
        md.update(unsigned(serverKey.modulus.toByteArray()))
        md.update(unsigned(serverKey.publicExponent.toByteArray()))
        md.update(hexToBytes(code.substring(2)))
        val hash = md.digest()

        if ((hash[0].toInt() and 0xFF) != code.substring(0, 2).toInt(16)) {
            throw PairingException("That code doesn't match this TV. Check it and try again.", retryable = true)
        }
        Pb.writeFrame(s.outputStream, Polo.secret(hash))
        expectOk(s.inputStream)
        close()
    }

    fun close() {
        runCatching { socket?.close() }
        socket = null
    }

    private fun expectOk(input: InputStream) {
        val msg = Pb.parse(Pb.readFrame(input))
        val status = (msg[2] as? Long)?.toInt() ?: 0
        when (status) {
            200 -> Unit
            402 -> throw PairingException("The TV rejected the code. Start pairing again.")
            else -> throw PairingException("The TV refused pairing (status $status).")
        }
    }

    private fun unsigned(b: ByteArray) =
        if (b.size > 1 && b[0] == 0.toByte()) b.copyOfRange(1, b.size) else b

    private fun hexToBytes(h: String) =
        ByteArray(h.length / 2) { h.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
}

/** Checks whether a saved TV is reachable and still trusts this phone. */
object RemoteProbe {
    suspend fun check(host: String): tech.darkx.remote.data.LinkState = withContext(Dispatchers.IO) {
        val socket = try {
            Tls.connect(host, REMOTE_PORT, 4000)
        } catch (e: Exception) {
            return@withContext tech.darkx.remote.data.LinkState.OFFLINE
        }
        try {
            // A paired TV immediately sends its first remote-service message.
            Pb.readFrame(socket.inputStream)
            tech.darkx.remote.data.LinkState.READY
        } catch (e: Exception) {
            tech.darkx.remote.data.LinkState.NEEDS_PAIRING
        } finally {
            runCatching { socket.close() }
        }
    }
}
