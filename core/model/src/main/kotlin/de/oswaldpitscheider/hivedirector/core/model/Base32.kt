package de.oswaldpitscheider.hivedirector.core.model

import java.nio.ByteBuffer
import java.util.UUID

/** QR-50: a UUID as 26 characters of base32 (RFC 4648, `A`–`Z` and `2`–`7`, no padding), for the short label codes. */
internal object Base32 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private const val LENGTH = 26

    fun encode(id: UUID): String {
        val bytes = ByteBuffer.allocate(16).putLong(id.mostSignificantBits).putLong(id.leastSignificantBits).array()
        val out = StringBuilder(LENGTH)
        var buffer = 0
        var bits = 0
        for (byte in bytes) {
            buffer = (buffer shl 8) or (byte.toInt() and 0xFF)
            bits += 8
            while (bits >= 5) {
                out.append(ALPHABET[(buffer shr (bits - 5)) and 0x1F])
                bits -= 5
            }
        }
        out.append(ALPHABET[(buffer shl (5 - bits)) and 0x1F])
        return out.toString()
    }

    /** Null unless [text] is exactly 26 base32 characters, in any case, whose last two spare bits are zero. */
    fun decode(text: String): UUID? {
        if (text.length != LENGTH) return null
        val bytes = ByteArray(16)
        var buffer = 0
        var bits = 0
        var index = 0
        for (char in text.uppercase()) {
            val value = ALPHABET.indexOf(char).takeIf { it >= 0 } ?: return null
            buffer = (buffer shl 5) or value
            bits += 5
            if (bits >= 8) {
                if (index == 16) return null
                bytes[index++] = (buffer shr (bits - 8)).toByte()
                bits -= 8
            }
        }
        if (buffer and ((1 shl bits) - 1) != 0) return null
        val buf = ByteBuffer.wrap(bytes)
        return UUID(buf.long, buf.long)
    }
}
