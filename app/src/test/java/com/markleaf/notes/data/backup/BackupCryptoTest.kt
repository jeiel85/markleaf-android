package com.markleaf.notes.data.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** The encrypted backup container (#623, D090). */
class BackupCryptoTest {

    private val password = "correct horse".toCharArray()

    // Low enough to keep the suite fast; the count travels in the header.
    private fun seal(plain: ByteArray, pass: CharArray = password): ByteArray {
        val out = ByteArrayOutputStream()
        BackupCrypto.encrypting(out, pass, iterations = 1_000).use { it.write(plain) }
        return out.toByteArray()
    }

    private fun open(sealed: ByteArray, pass: CharArray = password): ByteArray =
        BackupCrypto.decrypting(ByteArrayInputStream(sealed), pass).use { it.readBytes() }

    private fun assertRefused(sealed: ByteArray, pass: CharArray = password) {
        try {
            open(sealed, pass)
            fail("opened")
        } catch (expected: BackupCrypto.WrongPasswordOrDamaged) {
        }
    }

    @Test
    fun everySizeAroundTheChunkEdgeComesBackTheSame() {
        val size = BackupCrypto.CHUNK_SIZE
        for (length in listOf(0, 1, size - 1, size, size + 1, 3 * size + 17)) {
            val plain = Random(length).nextBytes(length)
            assertArrayEquals("length $length", plain, open(seal(plain)))
        }
    }

    @Test
    fun theFileIsMarkedAndHoldsNoPlaintext() {
        val plain = "# Secret plans\nmilk".repeat(50).toByteArray()
        val sealed = seal(plain)

        assertTrue(BackupCrypto.isEncrypted(sealed))
        assertFalse(BackupCrypto.isEncrypted("PK\u0003\u0004".toByteArray()))
        assertFalse(String(sealed, Charsets.ISO_8859_1).contains("Secret"))
    }

    @Test
    fun aWrongPasswordIsRefused() {
        assertRefused(seal("hello".toByteArray()), "Correct horse".toCharArray())
    }

    @Test
    fun aChangedByteIsRefused() {
        val sealed = seal(Random(1).nextBytes(1000))
        for (at in listOf(9, sealed.size / 2, sealed.size - 1)) {
            val changed = sealed.copyOf().also { it[at] = (it[at].toInt() xor 1).toByte() }
            assertRefused(changed)
        }
    }

    @Test
    fun aFileCutShortOrWithMoreAddedIsRefused() {
        val sealed = seal(Random(2).nextBytes(3 * BackupCrypto.CHUNK_SIZE))
        // Cut exactly at a chunk boundary: what is left decodes chunk by chunk,
        // so only the "last chunk" flag can tell it is incomplete.
        val firstChunkEnd = BackupCrypto.MAGIC.size + 4 + 16 + 7 + 4 + BackupCrypto.CHUNK_SIZE + 16
        assertRefused(sealed.copyOf(firstChunkEnd))
        assertRefused(sealed.copyOf(sealed.size - 1))
        assertRefused(sealed + seal(byteArrayOf(1)).copyOfRange(BackupCrypto.MAGIC.size + 27, BackupCrypto.MAGIC.size + 27 + 33))
        assertRefused(ByteArray(0))
    }

    @Test
    fun twoBackupsOfTheSameDataDiffer() {
        val plain = "same".toByteArray()
        assertFalse(seal(plain).contentEquals(seal(plain)))
    }
}
