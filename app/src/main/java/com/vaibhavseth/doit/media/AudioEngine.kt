package com.vaibhavseth.doit.media

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.io.File

class AudioRecorderManager(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    var isRecording: Boolean = false
        private set
    var isPaused: Boolean = false
        private set

    fun startRecording(targetFile: File): Boolean {
        stopAndRelease()
        return try {
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(targetFile.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            outputFile = targetFile
            isRecording = true
            isPaused = false
            true
        } catch (_: Throwable) {
            stopAndRelease()
            false
        }
    }

    fun pauseRecording(): Boolean {
        return try {
            if (isRecording && !isPaused) {
                recorder?.pause()
                isPaused = true
                true
            } else false
        } catch (_: Throwable) {
            false
        }
    }

    fun resumeRecording(): Boolean {
        return try {
            if (isRecording && isPaused) {
                recorder?.resume()
                isPaused = false
                true
            } else false
        } catch (_: Throwable) {
            false
        }
    }

    fun stopRecording(): File? {
        val file = outputFile
        return try {
            if (isRecording) {
                recorder?.stop()
            }
            file?.takeIf { it.exists() && it.length() > 0L }
        } catch (_: Throwable) {
            file?.delete()
            null
        } finally {
            stopAndRelease()
        }
    }

    fun getMaxAmplitude(): Int {
        return try {
            if (isRecording && !isPaused) recorder?.maxAmplitude ?: 0 else 0
        } catch (_: Throwable) {
            0
        }
    }

    fun stopAndRelease() {
        runCatching { recorder?.release() }
        recorder = null
        isRecording = false
        isPaused = false
    }
}

class AudioPlayerManager {
    private var player: MediaPlayer? = null
    var currentPath: String? = null
        private set
    var isPlaying: Boolean = false
        private set

    fun play(path: String, onCompletion: () -> Unit): Boolean {
        val f = File(path)
        if (!f.exists() || f.length() == 0L) {
            stop()
            return false
        }
        if (currentPath == path && player != null) {
            return try {
                player?.start()
                isPlaying = true
                true
            } catch (_: Throwable) {
                stop()
                false
            }
        }
        stop()
        return try {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener {
                    this@AudioPlayerManager.isPlaying = false
                    onCompletion()
                }
                setOnErrorListener { _, _, _ ->
                    this@AudioPlayerManager.stop()
                    onCompletion()
                    true
                }
                start()
            }
            player = mp
            currentPath = path
            isPlaying = true
            true
        } catch (_: Throwable) {
            stop()
            false
        }
    }

    fun pause() {
        runCatching {
            if (player?.isPlaying == true) {
                player?.pause()
                isPlaying = false
            }
        }
    }

    fun getPositionMillis(): Int = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
    fun getDurationMillis(): Int = runCatching { player?.duration ?: 0 }.getOrDefault(0)

    fun stop() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        currentPath = null
        isPlaying = false
    }
}

class OfflineSpeechHelper(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null

    fun isOfflineRecognitionSupported(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } else {
            false
        }
    }.getOrDefault(false)

    fun startOfflineListening(
        onPartialOrFinal: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !isOfflineRecognitionSupported()) {
            onError("On-device offline speech pack is not available on this device.")
            return
        }
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.RECORD_AUDIO
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            onError("Microphone permission is needed for offline speech-to-text.")
            return
        }
        stop()
        try {
            val sr = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            recognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    onError("Offline speech unavailable ($error)")
                }
                override fun onResults(results: Bundle?) {
                    val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = list?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) onPartialOrFinal(text)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val list = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = list?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) onPartialOrFinal(text)
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            sr.startListening(intent)
        } catch (t: Throwable) {
            stop()
            onError(t.message ?: "Offline speech failed to start")
        }
    }

    fun stop() {
        runCatching { recognizer?.stopListening() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }
}
