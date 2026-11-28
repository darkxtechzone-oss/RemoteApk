package tech.darkx.remote.net

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Tiny protobuf wire-format helper (enough for the Android TV pairing messages). */
object Pb {
    class Writer {
        private val out = ByteArrayOutputStream()

        private fun varint(value: Long) {
            var v = value
            while ((v and 0x7FL.inv()) != 0L) {
                out.write(((v and 0x7F) or 0x80).toInt())
                v = v ushr 7
            }
            out.write(v.toInt())
        }

        fun int(field: Int, value: Int) = apply {
            varint((field shl 3).toLong()); varint(value.toLong())
        }

        fun bytes(field: Int, value: ByteArray) = apply {
            varint(((field shl 3) or 2).toLong()); varint(value.size.toLong()); out.write(value)
        }

        fun string(field: Int, value: String) = bytes(field, value.toByteArray(Charsets.UTF_8))
        fun toByteArray(): ByteArray = out.toByteArray()
    }

    /** Returns field number -> Long (varint) or ByteArray (length-delimited). */
    fun parse(data: ByteArray): Map<Int, Any> {
        val result = HashMap<Int, Any>()
        var pos = 0
        fun varint(): Long {
            var shift = 0
            var r = 0L
            while (true) {
                if (pos >= data.size) throw IOException("Truncated message")
                val b = data[pos++].toInt()
                r = r or ((b and 0x7F).toLong() shl shift)
                if ((b and 0x80) == 0) return r
                shift += 7
                if (shift > 63) throw IOException("Bad varint")
            }
        }
        while (pos < data.size) {
            val tag = varint()
            val field = (tag shr 3).toInt()
            when ((tag and 7).toInt()) {
                0 -> result[field] = varint()
                2 -> {
                    val len = varint().toInt()
                    if (len < 0 || pos + len > data.size) throw IOException("Bad length")
                    result[field] = data.copyOfRange(pos, pos + len); pos += len
                }
                1 -> pos += 8
                5 -> pos += 4
                else -> throw IOException("Unsupported wire type")
            }
        }
        return result
    }

    fun writeFrame(out: OutputStream, body: ByteArray) {
        var len = body.size
        while (len > 0x7F) { out.write((len and 0x7F) or 0x80); len = len ushr 7 }
        out.write(len)
        out.write(body)
        out.flush()
    }

    fun readFrame(input: InputStream): ByteArray {
        var shift = 0
        var len = 0
        while (true) {
            val b = input.read()
            if (b < 0) throw IOException("Connection closed by TV")
            len = len or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) break
            shift += 7
            if (shift > 28) throw IOException("Bad frame")
        }
        if (len < 0 || len > 1_000_000) throw IOException("Bad frame size")
        val buf = ByteArray(len)
        var off = 0
        while (off < len) {
            val n = input.read(buf, off, len - off)
            if (n < 0) throw IOException("Connection closed by TV")
            off += n
        }
        return buf
    }
}
