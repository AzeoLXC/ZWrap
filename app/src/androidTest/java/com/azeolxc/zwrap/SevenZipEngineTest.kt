package com.azeolxc.zwrap

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.azeolxc.zwrap.engine.SevenZip
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Fase 0.5 gate: the native engine must create, list, and extract a
 * password-protected 7z archive with encrypted headers through JNI.
 */
@RunWith(AndroidJUnit4::class)
class SevenZipEngineTest {

    @Test
    fun createListExtractPasswordProtected7z() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val work = File(context.cacheDir, "engine-spike").apply {
            deleteRecursively()
            mkdirs()
        }
        val source = File(work, "hello.txt").apply {
            writeText("ZWrap engine spike")
        }
        val archive = File(work, "spike.7z")
        val password = "spike-secret"

        val created = SevenZip.run(
            listOf(
                "a", "-t7z", "-p$password", "-mhe=on",
                archive.absolutePath, source.absolutePath
            )
        )
        assertTrue(created.output, created.isSuccess)
        assertTrue(archive.isFile)

        // Header encryption hides even the file names without the password.
        val listedWithWrongPassword =
            SevenZip.run(listOf("l", "-pwrong-password", archive.absolutePath))
        assertFalse(listedWithWrongPassword.isSuccess)
        assertFalse(listedWithWrongPassword.output.contains("hello.txt"))

        val listed = SevenZip.run(listOf("l", "-p$password", archive.absolutePath))
        assertTrue(listed.output, listed.isSuccess)
        assertTrue(listed.output.contains("hello.txt"))

        val outDir = File(work, "out").apply { mkdirs() }
        val extracted = SevenZip.run(
            listOf("x", "-p$password", "-y", "-o${outDir.absolutePath}", archive.absolutePath)
        )
        assertTrue(extracted.output, extracted.isSuccess)
        // The archive stores the source path, so extraction recreates
        // it under the output directory.
        val extractedFile = outDir.walkTopDown()
            .firstOrNull { it.isFile && it.name == "hello.txt" }
        assertTrue("extracted hello.txt not found under $outDir", extractedFile != null)
        assertEquals("ZWrap engine spike", extractedFile!!.readText())
    }

    @Test
    fun createAndExtractZstd() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val work = File(context.cacheDir, "zstd-spike").apply {
            deleteRecursively()
            mkdirs()
        }
        val source = File(work, "data.txt").apply {
            writeText("ZWrap zstd ".repeat(1000))
        }
        val archive = File(work, "data.txt.zst")
        val created = SevenZip.compressZstd(source, archive, 5)
        assertTrue(created.output, created.isSuccess)
        assertTrue(archive.isFile && archive.length() < source.length())

        val outDir = File(work, "out").apply { mkdirs() }
        val extracted = SevenZip.run(
            listOf("x", "-y", "-o${outDir.absolutePath}", archive.absolutePath)
        )
        assertTrue(extracted.output, extracted.isSuccess)
        val extractedFile = outDir.walkTopDown()
            .firstOrNull { it.isFile && it.name == "data.txt" }
        assertTrue("extracted data.txt not found under $outDir", extractedFile != null)
        assertEquals(source.readText(), extractedFile!!.readText())
    }
}
