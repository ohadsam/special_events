package com.ohadsam.specialevents

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ohadsam.specialevents.domain.print.Paper
import com.ohadsam.specialevents.print.PrintOutput
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The direct-PDF path (no print dialog) must produce a real PDF on the emulator. */
@RunWith(AndroidJUnit4::class)
class PdfExportTest {
    @Test
    fun htmlBecomesAPdfFile() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val out = File(context.cacheDir, "pdf-test.pdf").also { it.delete() }
        val done = CountDownLatch(1)
        var ok = false
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            PrintOutput.htmlToPdf(context, "<html><body><h1>Hello</h1><p>PDF</p></body></html>", Paper.A4, false, "t", out) {
                ok = it
                done.countDown()
            }
        }
        assertTrue("timed out", done.await(30, TimeUnit.SECONDS))
        assertTrue("write failed", ok)
        assertTrue(out.readBytes().take(4).toByteArray().contentEquals("%PDF".toByteArray()))
    }
}
