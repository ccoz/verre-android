package dev.verre.mobile.data

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Captures 16 kHz mono 16-bit PCM little-endian audio matching Verre's `voice.transcribe` contract.
 * Audio stays in memory and is sent only to the user's paired Verre host when recording stops.
 */
class AudioRecorder(private val scope: CoroutineScope) {
    private val recording = AtomicBoolean(false)
    private var recorder: AudioRecord? = null
    private var job: Job? = null
    private val buffer = ByteArrayOutputStream()

    val isRecording: Boolean
        get() = recording.get()

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (!recording.compareAndSet(false, true)) return false
        buffer.reset()

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf == AudioRecord.ERROR || minBuf == AudioRecord.ERROR_BAD_VALUE) {
            recording.set(false)
            return false
        }

        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2,
        )
        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            recording.set(false)
            return false
        }

        recorder = audioRecord
        audioRecord.startRecording()
        job = scope.launch(Dispatchers.IO) {
            val chunk = ByteArray(minBuf)
            while (isActive && recording.get()) {
                val read = audioRecord.read(chunk, 0, chunk.size)
                if (read > 0) {
                    synchronized(buffer) {
                        if (buffer.size() + read <= MAX_PCM_BYTES) {
                            buffer.write(chunk, 0, read)
                        } else {
                            recording.set(false)
                        }
                    }
                }
            }
        }
        return true
    }

    fun stop(): ByteArray {
        recording.set(false)
        job?.cancel()
        job = null
        recorder?.let { rec ->
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
        recorder = null
        return synchronized(buffer) { buffer.toByteArray() }
    }

    private companion object {
        const val SAMPLE_RATE = 16_000
        // Cap at ~5 minutes of 16 kHz mono PCM16 (~9.6 MiB)
        const val MAX_PCM_BYTES = 16_000 * 2 * 300
    }
}
