package com.oushnikbhaduri.jivanos.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** An encrypted backup. Everything needed to open it is here, except the password. */
@Serializable
data class SealedBackup(
    val format: String,
    val version: Int,
    val iterations: Int,
    val salt: String,
    val nonce: String,
    val data: String,
)

class PasswordNeeded : Exception("This backup needs its password.")

/** Turns backups into files and back, with AES-256-GCM and a key made from the password. */
object BackupFile {
    private const val FORMAT = "jivanos-encrypted-backup"
    private const val VERSION = 1
    private const val ITERATIONS = 600_000
    private const val MAX_BYTES = 200 * 1024 * 1024
    private val json = Json { ignoreUnknownKeys = true }

    fun seal(backup: Backup, password: String): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val nonce = ByteArray(12).also(random::nextBytes)
        val cipher = cipher(Cipher.ENCRYPT_MODE, password, salt, nonce, ITERATIONS)
        val packed = ByteArrayOutputStream()
        GZIPOutputStream(packed).use { it.write(BackupCodec.encode(backup).encodeToByteArray()) }
        val encoder = Base64.getEncoder()
        val sealed = SealedBackup(
            FORMAT, VERSION, ITERATIONS, encoder.encodeToString(salt), encoder.encodeToString(nonce),
            encoder.encodeToString(cipher.doFinal(packed.toByteArray())),
        )
        return json.encodeToString(sealed).encodeToByteArray()
    }

    /** Opens encrypted files and the readable files of versions before 1.0. */
    fun open(bytes: ByteArray, password: String?): Backup {
        val text = bytes.decodeToString()
        val sealed = try {
            json.decodeFromString<SealedBackup>(text)
        } catch (_: IllegalArgumentException) {
            null
        }
        if (sealed == null || sealed.format != FORMAT) return BackupCodec.decode(text)
        if (sealed.version > VERSION) {
            throw BackupException("This backup was made by a newer version of JivanOS. Update the app first.")
        }
        if (password == null) throw PasswordNeeded()
        // An altered file must not be able to keep the phone busy for minutes.
        if (sealed.iterations !in 100_000..5_000_000) throw BackupException("This backup is damaged, so nothing was changed.")
        val packed = try {
            val decoder = Base64.getDecoder()
            cipher(Cipher.DECRYPT_MODE, password, decoder.decode(sealed.salt), decoder.decode(sealed.nonce), sealed.iterations)
                .doFinal(decoder.decode(sealed.data))
        } catch (e: GeneralSecurityException) {
            throw BackupException("The password is wrong, or the file is damaged. Nothing was changed.", e)
        } catch (e: IllegalArgumentException) {
            throw BackupException("This backup is damaged, so nothing was changed.", e)
        }
        return BackupCodec.decode(unpack(packed))
    }

    private fun unpack(packed: ByteArray): String = try {
        GZIPInputStream(ByteArrayInputStream(packed)).use { input ->
            val result = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                result.write(buffer, 0, count)
                if (result.size() > MAX_BYTES) throw BackupException("This backup is too large to open.")
            }
            result.toByteArray().decodeToString()
        }
    } catch (e: IOException) {
        throw BackupException("This backup is damaged, so nothing was changed.", e)
    }

    private fun cipher(mode: Int, password: String, salt: ByteArray, nonce: ByteArray, iterations: Int): Cipher {
        // The same password typed on another keyboard must give the same key.
        val normal = Normalizer.normalize(password, Normalizer.Form.NFKC).toCharArray()
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(normal, salt, iterations, 256)).encoded
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
            updateAAD("$FORMAT/$VERSION/$iterations".encodeToByteArray())
        }
    }
}
