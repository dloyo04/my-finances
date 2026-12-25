package com.nomoney.android.intelligence

import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class ModelVerificationException : Exception("Model file does not match the selected version")

/** Installs only pinned, complete files. Cancellation or corruption cannot publish a partial model. */
internal object VerifiedModelFile {
    suspend fun copy(
        input: InputStream,
        destination: File,
        expectedSize: Long,
        expectedSha256: String,
        onProgress: (Long) -> Unit = {},
    ) {
        val partial = File(destination.parentFile, "${destination.name}.partial")
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            var total = 0L
            input.use { source ->
                partial.outputStream().use { target ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val size = source.read(buffer)
                        if (size == -1) break
                        if (size == 0) continue
                        total += size
                        if (total > expectedSize) throw ModelVerificationException()
                        digest.update(buffer, 0, size)
                        target.write(buffer, 0, size)
                        onProgress(total)
                    }
                    target.fd.sync()
                }
            }
            currentCoroutineContext().ensureActive()
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            if (total != expectedSize || hash != expectedSha256) throw ModelVerificationException()
            Files.move(partial.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            partial.delete()
        }
    }
}
