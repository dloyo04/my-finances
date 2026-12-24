package com.nomoney.android.intelligence

import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VerifiedModelFileTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun `verified model bytes replace the destination`() = runTest {
        val bytes = "valid model".encodeToByteArray()
        val destination = File(temp.root, "model")
        VerifiedModelFile.copy(ByteArrayInputStream(bytes), destination, bytes.size.toLong(), digest(bytes))
        assertContentEquals(bytes, destination.readBytes())
        assertFalse(File(temp.root, "model.partial").exists())
    }

    @Test fun `wrong digest preserves an already installed file`() = runTest {
        val destination = File(temp.root, "model").apply { writeText("old") }
        val bytes = "bad model".encodeToByteArray()
        assertFailsWith<ModelVerificationException> {
            VerifiedModelFile.copy(ByteArrayInputStream(bytes), destination, bytes.size.toLong(), digest("different".encodeToByteArray()))
        }
        assertTrue(destination.readText() == "old")
        assertFalse(File(temp.root, "model.partial").exists())
    }

    @Test fun `oversized and truncated inputs are rejected without leaving partial data`() = runTest {
        val bytes = "model".encodeToByteArray()
        val destination = File(temp.root, "model")
        for (size in listOf(3L, 7L)) {
            assertFailsWith<ModelVerificationException> {
                VerifiedModelFile.copy(ByteArrayInputStream(bytes), destination, size, digest(bytes))
            }
            assertFalse(destination.exists())
            assertFalse(File(temp.root, "model.partial").exists())
        }
    }

    @Test fun `cancellation preserves a valid installed model and removes partial file`() = runTest {
        val destination = File(temp.root, "model").apply { writeText("old") }
        val bytes = "new model".encodeToByteArray()
        assertFailsWith<CancellationException> {
            VerifiedModelFile.copy(ByteArrayInputStream(bytes), destination, bytes.size.toLong(), digest(bytes)) {
                throw CancellationException()
            }
        }
        assertTrue(destination.readText() == "old")
        assertFalse(File(temp.root, "model.partial").exists())
    }

    private fun digest(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
