package com.qurantajweed.app

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import kotlin.math.sqrt

data class TilawaWordPosition(
    val surah: Int,
    val ayah: Int,
    val word: Int,
    val confidence: Float = 1f,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val wordKey: String get() = "$surah:$ayah:$word"
}

data class TilawaMistake(
    val id: String,
    val errorClass: String, // wrong_word, omitted_word, added_word, skipped_passage
    val surah: Int,
    val ayah: Int,
    val word: Int,
    val endAyah: Int = ayah,
    val endWord: Int = word,
    val isConfirmed: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val wordKey: String get() = "$surah:$ayah:$word"
    val isSkip: Boolean get() = errorClass == "omitted_word" || errorClass == "skipped_passage"
}

data class TilawaUiState(
    val isModelDownloaded: Boolean = false,
    val isDownloadingModel: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadError: String? = null,
    val isInitializing: Boolean = false,
    val isListening: Boolean = false,
    val isFreeMode: Boolean = false,
    val trackingState: String = "idle", // idle, acquiring, locked, ambiguous, lost
    val micLevel: Float = 0f,
    val activeWord: TilawaWordPosition? = null,
    val lastHoldOrLossMs: Long = 0L,
    val mistakes: List<TilawaMistake> = emptyList(),
    val latestAlert: TilawaMistake? = null,
    val engineError: String? = null,
    /** Every Tilawa version the app can use, newest first. */
    val models: List<TilawaModel> = emptyList(),
    /** [TilawaCatalog.AUTO] (always the newest) or the id of the version the reader chose. */
    val selectedModel: String = TilawaCatalog.AUTO,
    /** The version on this device, the one that runs. */
    val installedModel: TilawaModel? = null,
    /** Another version is being downloaded while [installedModel] keeps working. */
    val isUpdatingModel: Boolean = false
)

class TilawaRecitationEngine(private val appContext: Context) {

    companion object {
        private const val TAG = "TilawaEngine"
        private const val DOWNLOAD_ATTEMPTS_PER_URL = 4
        private const val HOST_ORIGIN = "https://appassets.androidplatform.net"
        private const val SAMPLE_RATE = 16000
        private const val CHUNK_SAMPLES = 2560 // 160 ms at 16 kHz for faster real-time tracking & mistake detection
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val catalog = TilawaCatalog(appContext)
    private val modelPrefs = appContext.getSharedPreferences("tilawa_models", Context.MODE_PRIVATE)
    private val selectedModelId: String get() = modelPrefs.getString("selected", TilawaCatalog.AUTO) ?: TilawaCatalog.AUTO

    /** Check letters and vowels with the word verifier (follows the "mistake alerts" setting). */
    @Volatile
    var checkPronunciation = false

    private val _state = MutableStateFlow(TilawaUiState(
        isModelDownloaded = isModelReady(), models = catalog.models, selectedModel = selectedModelId, installedModel = installed()))
    val state: StateFlow<TilawaUiState> = _state.asStateFlow()

    private var downloadJob: Job? = null
    private var recordingJob: Job? = null

    private var ortEnv: OrtEnvironment? = null
    private var ortSession: OrtSession? = null
    private var verifierSession: OrtSession? = null
    private var loadedModel: TilawaModel? = null
    private val ortLock = Any()
    private val cachedStateTensors = HashMap<String, OnnxTensor>()
    /** Output name to the state input it replaces for the next step. */
    private val stateOfOutput = HashMap<String, String>()
    private var cachedRefText: String? = null

    private var webView: WebView? = null
    private var hostContainer: ViewGroup? = null
    @Volatile
    private var hostReady = false
    private var pendingStartAction: (() -> Unit)? = null

    fun attachHostContainer(container: ViewGroup) {
        hostContainer = container
        mainHandler.post {
            val wv = webView
            if (wv != null && wv.parent == null) {
                container.addView(wv, ViewGroup.LayoutParams(1, 1))
            }
        }
    }

    private fun modelsDir(): File = File(appContext.filesDir, "tilawa").apply { if (!exists()) mkdirs() }
    private fun onDisk(f: TilawaFile): File = File(modelsDir(), f.name)
    private fun has(f: TilawaFile): Boolean = onDisk(f).let { it.exists() && it.length() == f.bytes }
    private fun canRun(m: TilawaModel): Boolean = m.needed.all(::has)

    /** The version that should be used: the reader's choice, else the newest. */
    private fun wanted(): TilawaModel = catalog.models.let { l -> l.firstOrNull { it.id == selectedModelId } ?: l.first() }

    /** The version that can run now: the wanted one, or whatever is on the device until it has been downloaded. */
    private fun installed(): TilawaModel? = wanted().takeIf(::canRun) ?: catalog.models.firstOrNull(::canRun)

    fun isModelReady(): Boolean = installed() != null

    fun refreshModelStatus() {
        val m = installed()
        _state.update { it.copy(isModelDownloaded = m != null, installedModel = m, models = catalog.models, selectedModel = selectedModelId) }
    }

    /** Uses [id] from now on ([TilawaCatalog.AUTO]: always the newest), downloading it if it is not on the device. */
    fun selectModel(id: String) {
        modelPrefs.edit().putString("selected", id).apply()
        cancelDownload()
        refreshModelStatus()
        if (isModelReady()) downloadFullModel()
    }

    private var lastModelCheckMs = 0L

    /**
     * Looks for a new Tilawa version and, when the reader already uses voice tracking, downloads it quietly (Wi-Fi only)
     * while the current one keeps working.
     */
    fun checkForNewModel() {
        val now = System.currentTimeMillis()
        if (now - lastModelCheckMs < 6 * 3600_000L) return
        lastModelCheckMs = now
        scope.launch {
            catalog.refresh()
            refreshModelStatus()
            val w = wanted()
            val missing = !has(w.file) || (w.verifier != null && !has(w.verifier))
            if (isModelReady() && missing && isUnmetered()) downloadFullModel()
        }
    }

    private fun isUnmetered(): Boolean = try {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        cm.activeNetwork != null && !cm.isActiveNetworkMetered
    } catch (_: Exception) { false }

    fun downloadFullModel(onComplete: ((Boolean) -> Unit)? = null) {
        val running = downloadJob?.isActive == true
        if (running && _state.value.isDownloadingModel) return
        val model = wanted()
        val files = listOfNotNull(model.file, model.verifier).filter { !has(it) }
        if (files.isEmpty()) {
            removeOtherModels(model)
            _state.update { it.copy(downloadProgress = 1f, downloadError = null, isUpdatingModel = false) }
            refreshModelStatus()
            onComplete?.invoke(true)
            return
        }
        val updating = isModelReady()
        val previous = downloadJob
        downloadJob = scope.launch {
            previous?.cancel()
            previous?.join()
            _state.update { it.copy(isDownloadingModel = !updating, isUpdatingModel = updating, downloadProgress = 0f, downloadError = null) }
            val total = files.sumOf { it.bytes }
            var before = 0L
            var error: Exception? = null
            for (f in files) {
                val e = download(f) { got -> _state.update { it.copy(downloadProgress = ((before + got).toFloat() / total).coerceIn(0f, 1f)) } }
                // An optional verifier only adds letter checks: tracking works without it, and it is tried again next time.
                if (e != null && f in model.needed) { error = e; break }
                before += f.bytes
            }
            if (error == null) removeOtherModels(model)
            val errKey = error?.let { e ->
                val noNet = e is UnknownHostException || e is ConnectException || e is NoRouteToHostException ||
                    e is SocketTimeoutException || e is SocketException
                if (noNet) "NO_INTERNET" else (e.message ?: "DOWNLOAD_FAILED")
            }
            _state.update { it.copy(isDownloadingModel = false, isUpdatingModel = false, downloadProgress = if (error == null) 1f else 0f, downloadError = errKey) }
            refreshModelStatus()
            mainHandler.post { onComplete?.invoke(error == null) }
        }
    }

    /** Downloads one file: each source in turn, resuming after a break, checked against its SHA-256. Null when done. */
    private suspend fun download(f: TilawaFile, onProgress: (Long) -> Unit): Exception? {
        val target = onDisk(f)
        val part = File(target.parentFile, "${f.name}.part")
        var last: Exception? = null
        for (url in f.urls) for (attempt in 1..DOWNLOAD_ATTEMPTS_PER_URL) {
            currentCoroutineContext().ensureActive()
            var conn: HttpURLConnection? = null
            try {
                if (part.length() > f.bytes) part.delete()
                val from = part.length()
                if (from < f.bytes) {
                    conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20_000
                        readTimeout = 30_000
                        setRequestProperty("User-Agent", "QuranTajweedAndroid/2.0")
                        if (from > 0L) setRequestProperty("Range", "bytes=$from-")
                    }
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        if (code == 416) part.delete()
                        throw IllegalStateException("HTTP $code")
                    }
                    val append = code == 206 && from > 0L // else the server ignored Range: start over
                    var got = if (append) from else 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(part, append).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val n = input.read(buffer)
                                if (n == -1) break
                                output.write(buffer, 0, n)
                                got += n
                                onProgress(got)
                            }
                        }
                    }
                }
                if (part.length() < f.bytes) throw java.io.IOException("Connection closed early")
                val digest = MessageDigest.getInstance("SHA-256")
                part.inputStream().use { input ->
                    val buf = ByteArray(256 * 1024)
                    while (true) { val n = input.read(buf); if (n == -1) break; digest.update(buf, 0, n) }
                }
                if (!digest.digest().joinToString("") { "%02x".format(it) }.equals(f.sha256, ignoreCase = true)) {
                    part.delete()
                    last = IllegalStateException("SHA-256 checksum mismatch")
                    break // this source is bad: next one
                }
                target.delete()
                if (!part.renameTo(target)) { part.copyTo(target, overwrite = true); part.delete() }
                return null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Download from $url failed (attempt $attempt)", e)
                last = e
                delay(1500L * attempt)
            } finally {
                conn?.disconnect()
            }
        }
        return last ?: IllegalStateException("DOWNLOAD_FAILED")
    }

    /** Only one version is kept on the device. A version in use right now is already in memory. */
    private fun removeOtherModels(keep: TilawaModel) {
        val names = listOfNotNull(keep.file.name, keep.verifier?.name)
        modelsDir().listFiles()?.forEach { if ((it.name.endsWith(".onnx") || it.name.endsWith(".part")) && it.name !in names) it.delete() }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _state.update { it.copy(isDownloadingModel = false, isUpdatingModel = false, downloadProgress = 0f) }
    }

    fun deleteModel() {
        cancelDownload()
        stopListening()
        synchronized(ortLock) {
            closeSessions()
        }
        modelsDir().listFiles()?.forEach { if (it.name.endsWith(".onnx") || it.name.endsWith(".part")) it.delete() }
        _state.update { it.copy(downloadProgress = 0f, downloadError = null) }
        refreshModelStatus()
    }

    fun dismissLatestAlert() {
        _state.update { it.copy(latestAlert = null) }
    }

    fun clearMistakes() {
        _state.update { it.copy(mistakes = emptyList(), latestAlert = null) }
    }

    fun startListening(surahId: Int, fromAyah: Int, toAyah: Int) {
        if (!isModelReady()) {
            _state.update { it.copy(engineError = "Model not downloaded") }
            return
        }
        stopListening()

        _state.update {
            it.copy(
                isInitializing = true,
                isListening = false,
                isFreeMode = false,
                trackingState = "acquiring",
                activeWord = null,
                engineError = null,
                latestAlert = null
            )
        }

        scope.launch {
            try {
                ensureOrtSessionLoaded()
                mainHandler.post {
                    ensureWebViewAndRun {
                        val js = "window.TilawaHost.startSurah($surahId, $fromAyah, $toAyah, $checkPronunciation)"
                        webView?.evaluateJavascript(js, null)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize Tilawa engine", e)
                _state.update {
                    it.copy(
                        isInitializing = false,
                        isListening = false,
                        isFreeMode = false,
                        trackingState = "idle",
                        engineError = e.message ?: "Init failed"
                    )
                }
            }
        }
    }

    fun startFreeListening() {
        if (!isModelReady()) {
            _state.update { it.copy(engineError = "Model not downloaded") }
            return
        }
        stopListening()

        _state.update {
            it.copy(
                isInitializing = true,
                isListening = false,
                isFreeMode = true,
                trackingState = "acquiring",
                activeWord = null,
                mistakes = emptyList(),
                engineError = null,
                latestAlert = null
            )
        }

        scope.launch {
            try {
                ensureOrtSessionLoaded()
                mainHandler.post {
                    ensureWebViewAndRun {
                        webView?.evaluateJavascript("window.TilawaHost.startFree($checkPronunciation)", null)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize Tilawa free recitation", e)
                _state.update {
                    it.copy(
                        isInitializing = false,
                        isListening = false,
                        isFreeMode = false,
                        trackingState = "idle",
                        engineError = e.message ?: "Init failed"
                    )
                }
            }
        }
    }

    fun stopListening() {
        recordingJob?.cancel()
        recordingJob = null
        pendingStartAction = null
        mainHandler.post {
            if (hostReady) {
                webView?.evaluateJavascript("window.TilawaHost && window.TilawaHost.stopSession()", null)
            }
        }
        _state.update {
            it.copy(
                isInitializing = false,
                isListening = false,
                isFreeMode = false,
                trackingState = "idle",
                micLevel = 0f
            )
        }
    }

    fun destroy() {
        stopListening()
        downloadJob?.cancel()
        mainHandler.post {
            try {
                webView?.destroy()
            } catch (_: Exception) {}
            webView = null
            hostReady = false
        }
        clearNativeStateTensors()
        synchronized(ortLock) {
            closeSessions()
        }
        scope.cancel()
    }

    private fun closeSessions() {
        try { ortSession?.close() } catch (_: Exception) {}
        try { verifierSession?.close() } catch (_: Exception) {}
        ortSession = null
        verifierSession = null
        loadedModel = null
    }

    private fun ensureOrtSessionLoaded() {
        synchronized(ortLock) {
            val model = installed() ?: throw IllegalStateException("Model not downloaded")
            val env = ortEnv ?: OrtEnvironment.getEnvironment().also { ortEnv = it }
            if (ortSession == null || loadedModel?.id != model.id) {
                clearNativeStateTensors()
                closeSessions()
                val opts = OrtSession.SessionOptions().apply {
                    setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                    setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(2, 4))
                }
                ortSession = env.createSession(onDisk(model.file).absolutePath, opts)
                loadedModel = model
            }
            val v = model.verifier
            if ((checkPronunciation || model.verifierRequired) && verifierSession == null && v != null && has(v)) {
                verifierSession = try {
                    env.createSession(onDisk(v).absolutePath, OrtSession.SessionOptions().apply { setIntraOpNumThreads(2) })
                } catch (e: Exception) {
                    if (model.verifierRequired) throw e
                    Log.w(TAG, "Word verifier not loaded", e)
                    null
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun ensureWebViewAndRun(action: () -> Unit) {
        if (webView != null && hostReady) {
            action()
            return
        }
        pendingStartAction = action
        if (webView != null) return

        val wv = WebView(hostContainer?.context ?: appContext)
        wv.alpha = 0f
        wv.isFocusable = false
        wv.isFocusableInTouchMode = false
        wv.setWillNotDraw(true)
        wv.settings.javaScriptEnabled = true
        wv.settings.domStorageEnabled = true
        wv.settings.allowFileAccess = false
        wv.addJavascriptInterface(JsBridge(), "AndroidTilawa")
        wv.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                consoleMessage?.let {
                    if (it.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                        Log.e(TAG, "JS Error: ${it.message()}")
                    }
                }
                return true
            }
        }
        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString() ?: return null
                if (!url.startsWith("$HOST_ORIGIN/tilawa/")) return null
                val path = url.removePrefix("$HOST_ORIGIN/tilawa/")
                val headers = mapOf("Access-Control-Allow-Origin" to "*")
                return try {
                    when (path) {
                        "host.html" -> WebResourceResponse(
                            "text/html",
                            "utf-8",
                            200,
                            "OK",
                            headers,
                            appContext.assets.open("tilawa/host.html")
                        )
                        "tilawa-engine.js" -> WebResourceResponse(
                            "application/javascript",
                            "utf-8",
                            200,
                            "OK",
                            headers,
                            appContext.assets.open("tilawa/tilawa-engine.js")
                        )
                        "ref-v3.json" -> WebResourceResponse(
                            "application/json",
                            "utf-8",
                            200,
                            "OK",
                            headers,
                            GZIPInputStream(appContext.assets.open("tilawa/ref-v3.bin"))
                        )
                        else -> WebResourceResponse("text/plain", "utf-8", 404, "Not Found", headers, ByteArrayInputStream(ByteArray(0)))
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Asset load error for $path", e)
                    null
                }
            }
        }
        webView = wv
        hostContainer?.let { container ->
            if (wv.parent == null) {
                container.addView(wv, ViewGroup.LayoutParams(1, 1))
            }
        }
        wv.loadUrl("$HOST_ORIGIN/tilawa/host.html")
    }

    @SuppressLint("MissingPermission")
    private fun startAudioCapture() {
        recordingJob?.cancel()
        recordingJob = scope.launch {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                _state.update {
                    it.copy(isInitializing = false, isListening = false, engineError = "Microphone unavailable")
                }
                return@launch
            }
            val bufBytes = maxOf(minBuf * 2, CHUNK_SAMPLES * 2 * 2)
            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufBytes
                )
            } catch (e: Exception) {
                _state.update {
                    it.copy(isInitializing = false, isListening = false, engineError = e.message)
                }
                return@launch
            }

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                _state.update {
                    it.copy(isInitializing = false, isListening = false, engineError = "AudioRecord init failed")
                }
                return@launch
            }

            try {
                recorder.startRecording()
                _state.update { it.copy(isInitializing = false, isListening = true, engineError = null) }

                val shortBuf = ShortArray(CHUNK_SAMPLES)
                val byteBuf = ByteArray(CHUNK_SAMPLES * 2)

                while (isActive) {
                    var offset = 0
                    while (offset < CHUNK_SAMPLES && isActive) {
                        val read = recorder.read(shortBuf, offset, CHUNK_SAMPLES - offset)
                        if (read <= 0) break
                        offset += read
                    }
                    if (!isActive || offset <= 0) break

                    // Compute normalized mic RMS level + little-endian PCM16 bytes
                    var sumSq = 0.0
                    for (i in 0 until offset) {
                        val s = shortBuf[i].toInt()
                        sumSq += (s * s).toDouble()
                        byteBuf[i * 2] = (s and 0xFF).toByte()
                        byteBuf[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
                    }
                    val rms = sqrt(sumSq / offset) / 32768.0
                    val level = (rms * 5.0).toFloat().coerceIn(0f, 1f)
                    _state.update { it.copy(micLevel = level) }

                    val b64 = Base64.encodeToString(byteBuf, 0, offset * 2, Base64.NO_WRAP)
                    mainHandler.post {
                        if (hostReady && _state.value.isListening) {
                            webView?.evaluateJavascript("window.TilawaHost.pushPcm16Base64('$b64', $SAMPLE_RATE)", null)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Audio capture error", e)
            } finally {
                try { recorder.stop() } catch (_: Exception) {}
                try { recorder.release() } catch (_: Exception) {}
            }
        }
    }

    private fun clearNativeStateTensors() {
        synchronized(ortLock) {
            for (t in cachedStateTensors.values) {
                try { t.close() } catch (_: Exception) {}
            }
            cachedStateTensors.clear()
        }
    }

    private inner class JsBridge {
        /** Opens the Quran reference written in the phonemes of [engine] (the catalog's `engine` field). */
        @JavascriptInterface
        fun getRefChunkCount(engine: Int): Int {
            val name = if (engine >= 2) "ref-v6-45.bin" else "ref-v3.bin"
            return try {
                val text = GZIPInputStream(appContext.assets.open("tilawa/$name"))
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                    .also { cachedRefText = it }
                val chunkSize = 256 * 1024
                (text.length + chunkSize - 1) / chunkSize
            } catch (e: Exception) {
                Log.e(TAG, "Failed to open $name", e)
                0
            }
        }

        @JavascriptInterface
        fun getRefChunk(index: Int): String {
            val text = cachedRefText ?: return ""
            val chunkSize = 256 * 1024
            val start = index * chunkSize
            if (start >= text.length) return ""
            val end = minOf(start + chunkSize, text.length)
            val chunk = text.substring(start, end)
            if (end >= text.length) {
                cachedRefText = null
            }
            return chunk
        }

        /** Catalog entry of the loaded model (manifest, verifier); `verifierReady` tells whether the verifier can run. */
        @JavascriptInterface
        fun getModelSpec(): String = synchronized(ortLock) {
            val m = loadedModel ?: return@synchronized ""
            JSONObject(m.spec.toString()).put("verifierReady", verifierSession != null).toString()
        }

        /** Runs the verifier on the features of one word or phrase. The input names depend on the model. */
        @JavascriptInterface
        fun runVerifier(xB64: String, dimsJson: String, inputName: String, lengthsName: String): String = synchronized(ortLock) {
            val session = verifierSession
            val env = ortEnv
            if (session == null || env == null) return@synchronized JSONObject().put("error", "Verifier not loaded").toString()
            try {
                val d = JSONArray(dimsJson)
                val dims = LongArray(d.length()) { d.getLong(it) }
                val raw = Base64.decode(xB64, Base64.DEFAULT)
                val bb = ByteBuffer.allocateDirect(raw.size).order(ByteOrder.LITTLE_ENDIAN)
                bb.put(raw)
                bb.rewind()
                OnnxTensor.createTensor(env, bb.asFloatBuffer(), dims).use { x ->
                    OnnxTensor.createTensor(env, longArrayOf(dims[1])).use { len ->
                        session.run(mapOf(inputName to x, lengthsName to len)).use { res ->
                            val outs = JSONObject()
                            for (e in res) (e.value as? OnnxTensor)?.let { outs.put(e.key, encodeTensor(it)) }
                            JSONObject().put("outputs", outs).toString()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Verifier error", e)
                JSONObject().put("error", e.message ?: "Verifier failed").toString()
            }
        }

        private fun encodeTensor(t: OnnxTensor): JSONObject {
            val bb = t.byteBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            bb.rewind()
            val bytes = ByteArray(bb.remaining()).also { bb.get(it) }
            val dims = JSONArray()
            for (x in t.info.shape) dims.put(x)
            return JSONObject().put("type", if (t.info.type.name.contains("INT64", true)) "int64" else "float32")
                .put("dims", dims).put("b64", Base64.encodeToString(bytes, Base64.NO_WRAP))
        }

        @JavascriptInterface
        fun resetInferenceStates(stateSpecsJson: String): String {
            return synchronized(ortLock) {
                try {
                    val env = ortEnv ?: return@synchronized JSONObject().put("error", "ONNX env not ready").toString()
                    clearNativeStateTensors()
                    stateOfOutput.clear()
                    val specs = JSONArray(stateSpecsJson)
                    for (i in 0 until specs.length()) {
                        val s = specs.getJSONObject(i)
                        val name = s.getString("name")
                        stateOfOutput[s.getString("out")] = name
                        val dtype = s.getString("dtype")
                        val shapeArr = s.getJSONArray("shape")
                        val dims = LongArray(shapeArr.length()) { idx -> shapeArr.getLong(idx) }
                        var count = 1L
                        for (d in dims) count *= d
                        val byteSize = (count * if (dtype == "int64") 8L else 4L).toInt()
                        val bb = ByteBuffer.allocateDirect(byteSize).order(ByteOrder.LITTLE_ENDIAN)
                        val tensor = if (dtype == "int64") {
                            OnnxTensor.createTensor(env, bb.asLongBuffer(), dims)
                        } else {
                            OnnxTensor.createTensor(env, bb.asFloatBuffer(), dims)
                        }
                        cachedStateTensors[name] = tensor
                    }
                    JSONObject().put("ok", true).toString()
                } catch (e: Exception) {
                    Log.e(TAG, "resetInferenceStates failed", e)
                    JSONObject().put("error", e.message ?: "State init failed").toString()
                }
            }
        }

        @JavascriptInterface
        fun onHostReady() {
            hostReady = true
            mainHandler.post {
                val action = pendingStartAction
                pendingStartAction = null
                action?.invoke()
            }
        }

        @JavascriptInterface
        fun onSessionReady() {
            mainHandler.post {
                if (_state.value.isInitializing || !_state.value.isListening) {
                    startAudioCapture()
                }
            }
        }

        @JavascriptInterface
        fun onHostError(message: String) {
            Log.e(TAG, "Tilawa host error: $message")
            _state.update {
                it.copy(isInitializing = false, isListening = false, engineError = message)
            }
        }

        @JavascriptInterface
        fun runStep(xB64: String, dimsJson: String, inputName: String): String {
            return synchronized(ortLock) {
                val session = ortSession
                val env = ortEnv
                if (session == null || env == null) {
                    return@synchronized JSONObject().put("error", "ONNX session not initialized").toString()
                }

                var xTensor: OnnxTensor? = null
                var result: OrtSession.Result? = null
                try {
                    val dimsArr = JSONArray(dimsJson)
                    val dims = LongArray(dimsArr.length()) { idx -> dimsArr.getLong(idx) }
                    val rawBytes = Base64.decode(xB64, Base64.DEFAULT)
                    val bb = ByteBuffer.allocateDirect(rawBytes.size).order(ByteOrder.LITTLE_ENDIAN)
                    bb.put(rawBytes)
                    bb.rewind()
                    xTensor = OnnxTensor.createTensor(env, bb.asFloatBuffer(), dims)

                    val inputMap = HashMap<String, OnnxTensor>(cachedStateTensors.size + 1)
                    inputMap[inputName] = xTensor
                    inputMap.putAll(cachedStateTensors)

                    result = session.run(inputMap)

                    val outputsObj = JSONObject()
                    val nextStates = HashMap<String, OnnxTensor>(cachedStateTensors.size)

                    for (entry in result) {
                        val outTensor = entry.value as? OnnxTensor ?: continue
                        val outName = entry.key
                        val info = outTensor.info
                        val isInt64 = info.type.name.contains("INT64", ignoreCase = true)
                        val outBb = outTensor.byteBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
                        outBb.rewind()
                        val bytes = ByteArray(outBb.remaining())
                        outBb.get(bytes)

                        val stateName = stateOfOutput[outName]
                        if (stateName != null) {
                            val directNext = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.LITTLE_ENDIAN)
                            directNext.put(bytes)
                            directNext.rewind()
                            nextStates[stateName] = if (isInt64) {
                                OnnxTensor.createTensor(env, directNext.asLongBuffer(), info.shape)
                            } else {
                                OnnxTensor.createTensor(env, directNext.asFloatBuffer(), info.shape)
                            }
                        } else {
                            val dimsOut = JSONArray()
                            for (d in info.shape) dimsOut.put(d)
                            val outObj = JSONObject()
                            outObj.put("type", if (isInt64) "int64" else "float32")
                            outObj.put("dims", dimsOut)
                            outObj.put("b64", Base64.encodeToString(bytes, Base64.NO_WRAP))
                            outputsObj.put(outName, outObj)
                        }
                    }

                    // Swap native state tensors atomically and close previous generation
                    for ((stateName, newTensor) in nextStates) {
                        val old = cachedStateTensors.put(stateName, newTensor)
                        try { old?.close() } catch (_: Exception) {}
                    }

                    JSONObject().put("outputs", outputsObj).toString()
                } catch (e: Exception) {
                    Log.e(TAG, "ONNX inference error", e)
                    JSONObject().put("error", e.message ?: "Inference failed").toString()
                } finally {
                    try { result?.close() } catch (_: Exception) {}
                    try { xTensor?.close() } catch (_: Exception) {}
                }
            }
        }

        @JavascriptInterface
        fun onEngineEvent(eventJson: String) {
            try {
                val ev = JSONObject(eventJson)
                when (ev.optString("type")) {
                    "position" -> {
                        val trState = ev.optString("state", "acquiring")
                        val hasHoldOrLoss = ev.optString("hold") == "start" || trState != "locked"
                        val observed = ev.optJSONArray("observed")
                        val nowMs = System.currentTimeMillis()
                        var pos: TilawaWordPosition? = null
                        // Only a locked position moves the highlighted word / scroll. While acquiring, ambiguous or
                        // lost the tracker is guessing (e.g. the reciter is talking to someone): keep the last place.
                        if (trState != "locked") {
                            pos = null
                        } else if (observed != null && observed.length() > 0) {
                            val top = observed.optJSONObject(0)
                            val wordObj = top?.optJSONObject("word")
                            if (wordObj != null) {
                                pos = TilawaWordPosition(
                                    surah = wordObj.optInt("surah", 0),
                                    ayah = wordObj.optInt("ayah", 0),
                                    word = wordObj.optInt("word", 0),
                                    confidence = top.optDouble("confidence", 0.0).toFloat(),
                                    timestampMs = nowMs
                                )
                            }
                        } else {
                            val expObj = ev.optJSONObject("expected")
                            if (expObj != null) {
                                pos = TilawaWordPosition(
                                    surah = expObj.optInt("surah", 0),
                                    ayah = expObj.optInt("ayah", 0),
                                    word = expObj.optInt("word", 0),
                                    confidence = 1f,
                                    timestampMs = nowMs
                                )
                            }
                        }
                        _state.update { current ->
                            current.copy(
                                trackingState = trState,
                                lastHoldOrLossMs = if (hasHoldOrLoss) nowMs else current.lastHoldOrLossMs,
                                activeWord = if (pos != null && pos.surah in 1..114 && pos.ayah > 0) pos else current.activeWord
                            )
                        }
                    }

                    "checker" -> {
                        val id = ev.optString("id", "")
                        val stateStr = ev.optString("state", "")
                        val errorClass = ev.optString("errorClass", "wrong_word")
                        val confidence = ev.optDouble("confidence", 0.5).toFloat()
                        if (id.isBlank()) return

                        if (stateStr == "resolved") {
                            // Reciter self-corrected this word — remove the highlight
                            _state.update { current ->
                                current.copy(
                                    mistakes = current.mistakes.filterNot { it.id == id },
                                    latestAlert = if (current.latestAlert?.id == id) null else current.latestAlert
                                )
                            }
                        } else if (stateStr == "suspected" || stateStr == "confirmed" || stateStr == "uncertain") {
                            val loc = ev.optJSONObject("location")
                            val ref = loc?.optJSONObject("from") ?: loc
                            val toObj = loc?.optJSONObject("to")
                            val surah = ref?.optInt("surah", 0) ?: 0
                            val ayah = ref?.optInt("ayah", 0) ?: 0
                            val word = ref?.optInt("word", 1) ?: 1
                            val endAyah = toObj?.optInt("ayah", ayah) ?: ayah
                            val endWord = toObj?.optInt("word", word) ?: word

                            if (surah in 1..114 && ayah > 0) {
                                val mistake = TilawaMistake(
                                    id = id,
                                    errorClass = errorClass,
                                    surah = surah,
                                    ayah = ayah,
                                    word = word.coerceAtLeast(1),
                                    endAyah = endAyah.coerceAtLeast(ayah),
                                    endWord = endWord.coerceAtLeast(1),
                                    isConfirmed = stateStr == "confirmed"
                                )
                                _state.update { current ->
                                    val alreadyPresent = current.mistakes.any { it.id == id }
                                    // Keep existing suspected mistakes even if sealed 'uncertain' (e.g. non-Mushaf
                                    // altered words or misfit-hold seal). Only ignore brand-new ultra-low-confidence uncertain noise.
                                    if (stateStr == "uncertain" && !alreadyPresent && confidence < 0.28f) {
                                        current
                                    } else {
                                        val filtered = current.mistakes.filterNot { it.id == id }
                                        current.copy(
                                            mistakes = filtered + mistake,
                                            latestAlert = if (stateStr == "confirmed" || (!alreadyPresent && errorClass == "wrong_word")) {
                                                mistake
                                            } else current.latestAlert
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Event parse error", e)
            }
        }
    }
}
