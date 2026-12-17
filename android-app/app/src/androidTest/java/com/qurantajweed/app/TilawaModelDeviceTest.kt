package com.qurantajweed.app

import android.Manifest
import android.util.Base64
import android.util.Log
import android.webkit.WebView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Job
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Downloads each Tilawa version the app offers and follows a real recitation of 67:1 with it, letter checks on. */
@RunWith(AndroidJUnit4::class)
class TilawaModelDeviceTest {
    private val inst = InstrumentationRegistry.getInstrumentation()

    @Test
    fun everyVersionFollowsARecitation() {
        inst.uiAutomation.grantRuntimePermission(inst.targetContext.packageName, Manifest.permission.RECORD_AUDIO)
        val pcm = inst.context.assets.open("husary_67_1.pcm").readBytes()
        val engine = TilawaRecitationEngine(inst.targetContext)
        engine.checkPronunciation = true
        val versions = engine.state.value.models
        assertTrue(versions.isNotEmpty())
        for (m in versions) {
            engine.selectModel(m.id)
            val done = CountDownLatch(1)
            var ok = false
            if (engine.state.value.isUpdatingModel || engine.isModelReady()) {
                waitFor(600_000) { engine.state.value.installedModel?.id == m.id && !engine.state.value.isUpdatingModel }
                ok = engine.state.value.installedModel?.id == m.id
            } else {
                engine.downloadFullModel { ok = it; done.countDown() }
                done.await(600, TimeUnit.SECONDS)
            }
            assertTrue("download ${m.id}: ${engine.state.value.downloadError}", ok)

            engine.startListening(67, 1, 1)
            waitFor(180_000) { engine.state.value.isListening || engine.state.value.engineError != null }
            assertEquals(null, engine.state.value.engineError)
            // Feed the clip instead of the microphone.
            (field(engine, "recordingJob") as Job).cancel()
            val web = field(engine, "webView") as WebView
            val t = System.currentTimeMillis()
            for (i in pcm.indices step 5120) {
                val b64 = Base64.encodeToString(pcm, i, minOf(5120, pcm.size - i), Base64.NO_WRAP)
                val step = CountDownLatch(1)
                inst.runOnMainSync { web.evaluateJavascript("window.TilawaHost.pushPcm16Base64('$b64', 16000)") { step.countDown() } }
                step.await(30, TimeUnit.SECONDS)
            }
            waitFor(60_000) { (engine.state.value.activeWord?.word ?: 0) >= 8 }
            val s = engine.state.value
            Log.i("TilawaModelDeviceTest", "${m.id}: at ${s.activeWord?.wordKey}, marks ${s.mistakes.map { it.errorClass }}, " +
                "${pcm.size / 32} ms of audio in ${System.currentTimeMillis() - t} ms, verifier ${field(engine, "verifierSession") != null}")
            assertEquals(null, s.engineError)
            assertNotNull(s.activeWord)
            assertTrue("${m.id} stopped at ${s.activeWord?.wordKey}", s.activeWord!!.ayah == 1 && s.activeWord!!.word >= 8)
            assertEquals(m.verifier != null, field(engine, "verifierSession") != null)
            engine.stopListening()
        }
        engine.destroy()
    }

    private fun field(o: Any, name: String): Any? = o.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(o)

    private fun waitFor(ms: Long, done: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!done() && System.currentTimeMillis() < end) Thread.sleep(200)
    }
}
