package nerd.tuxmobil.fahrplan.congress.hub

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class HubTokenStore(context: Context) {

    private val file = AtomicFile(File(context.applicationContext.noBackupFilesDir, "hub-token"))

    fun isConfigured(): Boolean = synchronized(lock) { file.baseFile.exists() }

    fun read(): String? = synchronized(lock) {
        if (!file.baseFile.exists()) return null
        val encrypted = file.readFully()
        if (encrypted.size <= IV_SIZE) throw IOException("Invalid Hub token storage")
        val key = existingKey() ?: throw IOException("Hub token key is unavailable")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, encrypted.copyOfRange(0, IV_SIZE)))
        cipher.doFinal(encrypted, IV_SIZE, encrypted.size - IV_SIZE).toString(Charsets.UTF_8)
    }

    fun write(token: String) = synchronized(lock) {
        require(token.isNotBlank())
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, existingKey() ?: createKey())
        val encrypted = cipher.iv + cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val output = file.startWrite()
        try {
            output.write(encrypted)
            file.finishWrite(output)
        } catch (exception: IOException) {
            file.failWrite(output)
            throw exception
        }
    }

    fun clear() = synchronized(lock) {
        file.delete()
        if (file.baseFile.exists()) throw IOException("Could not remove Hub token")
    }

    fun <T> withTokenIfUnchanged(token: String, action: () -> T): T? = synchronized(lock) {
        if (read() == token) action() else null
    }

    private fun existingKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun createKey(): SecretKey = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
        init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "hub-favorites-token"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        val lock = Any()
    }
}
