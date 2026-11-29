package com.markleaf.notes.data.backup

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password encryption for a backup file (#623, D090).
 *
 * The whole archive is encrypted, not just the notes. It is cut into chunks
 * of [CHUNK_SIZE] and each is sealed with AES-256-GCM, so a backup with a
 * large video in it never has to fit in memory, which one GCM pass over the
 * whole file would need on Android. The key comes from the password with
 * PBKDF2-HMAC-SHA256, salted, with the iteration count in the header so a
 * later version can raise it and still open older files.
 *
 * Layout: `MLBKENC1` · iterations (int) · salt (16) · nonce prefix (7), then
 * chunks of `length (int) · ciphertext + tag`. A chunk's nonce is the prefix,
 * its index (int) and a byte that is 1 only on the last chunk; the header is
 * every chunk's associated data. Reordering, dropping or appending chunks, or
 * cutting the file short, therefore fails to open rather than yielding a
 * shorter archive. A wrong password and a damaged file look the same: the
 * first chunk's tag doesn't match.
 */
object BackupCrypto {
    val MAGIC = "MLBKENC1".toByteArray(Charsets.US_ASCII)
    const val DEFAULT_ITERATIONS = 310_000
    internal const val CHUNK_SIZE = 64 * 1024
    private const val SALT_SIZE = 16
    private const val PREFIX_SIZE = 7
    private const val TAG_BITS = 128
    private const val TAG_BYTES = TAG_BITS / 8
    // Far above any real setting; refuses a header that would spin for hours.
    private const val MAX_ITERATIONS = 10_000_000

    /** Thrown when the password is wrong or the file was changed or cut short. */
    class WrongPasswordOrDamaged(cause: Throwable? = null) : IOException("wrong password or damaged backup", cause)

    /** Whether [header] starts the way an encrypted backup does. */
    fun isEncrypted(header: ByteArray): Boolean =
        header.size >= MAGIC.size && MAGIC.indices.all { header[it] == MAGIC[it] }

    /**
     * A stream that encrypts what is written to it into [out]. Closing it
     * writes the last chunk and closes [out]; a backup is only complete once
     * it is closed.
     */
    fun encrypting(
        out: OutputStream,
        password: CharArray,
        iterations: Int = DEFAULT_ITERATIONS,
        random: SecureRandom = SecureRandom()
    ): OutputStream {
        require(password.isNotEmpty()) { "empty password" }
        val salt = ByteArray(SALT_SIZE).also(random::nextBytes)
        val prefix = ByteArray(PREFIX_SIZE).also(random::nextBytes)
        val header = header(iterations, salt, prefix)
        out.write(header)
        return EncryptingStream(DataOutputStream(out), deriveKey(password, salt, iterations), prefix, header)
    }

    /**
     * A stream that reads the plaintext of the encrypted backup in [input],
     * which must start with [MAGIC]. Reading throws [WrongPasswordOrDamaged]
     * when a chunk doesn't authenticate.
     */
    fun decrypting(input: InputStream, password: CharArray): InputStream {
        val data = DataInputStream(input)
        val magic = ByteArray(MAGIC.size)
        try {
            data.readFully(magic)
        } catch (e: EOFException) {
            throw WrongPasswordOrDamaged(e)
        }
        if (!isEncrypted(magic)) throw WrongPasswordOrDamaged()
        val iterations = data.readInt()
        if (iterations !in 1..MAX_ITERATIONS) throw WrongPasswordOrDamaged()
        val salt = ByteArray(SALT_SIZE).also(data::readFully)
        val prefix = ByteArray(PREFIX_SIZE).also(data::readFully)
        val header = header(iterations, salt, prefix)
        return DecryptingStream(data, deriveKey(password, salt, iterations), prefix, header)
    }

    private fun header(iterations: Int, salt: ByteArray, prefix: ByteArray): ByteArray {
        val bytes = java.io.ByteArrayOutputStream()
        DataOutputStream(bytes).apply {
            write(MAGIC)
            writeInt(iterations)
            write(salt)
            write(prefix)
        }
        return bytes.toByteArray()
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, 256)
        try {
            val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return SecretKeySpec(key, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun nonce(prefix: ByteArray, index: Int, last: Boolean): ByteArray =
        ByteArray(12).also { nonce ->
            prefix.copyInto(nonce)
            nonce[7] = (index ushr 24).toByte()
            nonce[8] = (index ushr 16).toByte()
            nonce[9] = (index ushr 8).toByte()
            nonce[10] = index.toByte()
            nonce[11] = if (last) 1 else 0
        }

    private fun cipher(mode: Int, key: SecretKeySpec, prefix: ByteArray, index: Int, last: Boolean, aad: ByteArray) =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, key, GCMParameterSpec(TAG_BITS, nonce(prefix, index, last)))
            updateAAD(aad)
        }

    private class EncryptingStream(
        private val out: DataOutputStream,
        private val key: SecretKeySpec,
        private val prefix: ByteArray,
        private val header: ByteArray
    ) : FilterOutputStream(out) {
        private val buffer = ByteArray(CHUNK_SIZE)
        private var filled = 0
        private var index = 0
        private var closed = false

        override fun write(b: Int) {
            write(byteArrayOf(b.toByte()), 0, 1)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            check(!closed) { "closed" }
            var from = off
            var left = len
            while (left > 0) {
                // A full buffer is sealed only once more data arrives, so the
                // chunk that close() seals as last is never an empty extra one
                // unless the whole backup was empty.
                if (filled == CHUNK_SIZE) seal(last = false)
                val n = minOf(left, CHUNK_SIZE - filled)
                System.arraycopy(b, from, buffer, filled, n)
                filled += n
                from += n
                left -= n
            }
        }

        private fun seal(last: Boolean) {
            if (index == Int.MAX_VALUE) throw IOException("backup too large")
            val sealed = cipher(Cipher.ENCRYPT_MODE, key, prefix, index, last, header).doFinal(buffer, 0, filled)
            out.writeInt(sealed.size)
            out.write(sealed)
            index++
            filled = 0
        }

        override fun flush() {
            out.flush()
        }

        override fun close() {
            if (closed) return
            closed = true
            try {
                seal(last = true)
                buffer.fill(0)
                out.flush()
            } finally {
                out.close()
            }
        }
    }

    private class DecryptingStream(
        private val input: DataInputStream,
        private val key: SecretKeySpec,
        private val prefix: ByteArray,
        private val header: ByteArray
    ) : InputStream() {
        private var chunk = ByteArray(0)
        private var position = 0
        private var index = 0
        private var nextLength = readLength()
        private var finished = false

        private fun readLength(): Int = try {
            input.readInt()
        } catch (e: EOFException) {
            -1
        }

        /** Opens the next chunk; false once the last one has been read. */
        private fun advance(): Boolean {
            if (finished) return false
            val length = nextLength
            // No last chunk before the end: the file was cut short.
            if (length == -1) throw WrongPasswordOrDamaged()
            if (length < TAG_BYTES || length > CHUNK_SIZE + TAG_BYTES) throw WrongPasswordOrDamaged()
            val sealed = ByteArray(length)
            try {
                input.readFully(sealed)
            } catch (e: EOFException) {
                throw WrongPasswordOrDamaged(e)
            }
            nextLength = readLength()
            val last = nextLength == -1
            chunk = try {
                cipher(Cipher.DECRYPT_MODE, key, prefix, index, last, header).doFinal(sealed)
            } catch (e: GeneralSecurityException) {
                throw WrongPasswordOrDamaged(e)
            }
            index++
            position = 0
            if (last) finished = true
            return true
        }

        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) == -1) -1 else one[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            while (position == chunk.size) {
                if (!advance()) return -1
            }
            val n = minOf(len, chunk.size - position)
            System.arraycopy(chunk, position, b, off, n)
            position += n
            return n
        }

        override fun close() {
            input.close()
        }
    }
}
