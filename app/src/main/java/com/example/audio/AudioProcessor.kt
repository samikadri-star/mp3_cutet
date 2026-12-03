package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class AudioProcessor(private val context: Context) {

    suspend fun loadAudioTrackInfo(uri: Uri, overrideDisplayName: String? = null): AudioTrackInfo =
        withContext(Dispatchers.IO) {
            val (queriedName, queriedSize) = queryDisplayNameAndSize(uri)
            val displayName = overrideDisplayName ?: queriedName ?: "مقطع_صوتي.mp3"
            val durationMs = extractDurationMs(uri).coerceAtLeast(1_000L)
            val durationSec = ((durationMs + 500L) / 1000L).toInt().coerceAtLeast(1)
            val waveform = extractWaveformBars(uri, durationMs, barCount = 38)

            AudioTrackInfo(
                uri = uri,
                displayName = displayName,
                sourceLabel = resolveSourceLabel(uri),
                durationMs = durationMs,
                durationSeconds = durationSec,
                fileSizeBytes = queriedSize.coerceAtLeast(1024L),
                waveformBars = waveform
            )
        }

    suspend fun trimAndSaveAudio(
        sourceUri: Uri,
        sourceDisplayName: String,
        startSeconds: Int,
        endSeconds: Int,
        quality: AudioQuality
    ): SavedRingtoneResult = withContext(Dispatchers.IO) {
        val safeStartSec = startSeconds.coerceAtLeast(0)
        val safeEndSec = endSeconds.coerceAtLeast(safeStartSec + 1)
        val trimmedDurationSec = (safeEndSec - safeStartSec).coerceAtLeast(1)

        val cleanBaseName = sourceDisplayName
            .substringBeforeLast('.')
            .trim()
            .ifBlank { "نغمة_مقطوعة" }

        val tempDir = File(context.cacheDir, "trimmed_tmp").apply { mkdirs() }
        val tempOutFile = File(tempDir, "ringtone_${System.currentTimeMillis()}.m4a")

        var outputMime = "audio/mp4"
        var outputExtension = "m4a"
        var actualFile = tempOutFile

        val decoded = decodeSegmentToPcm(
            uri = sourceUri,
            startUs = safeStartSec * 1_000_000L,
            endUs = safeEndSec * 1_000_000L
        )

        val encodedOk = if (decoded != null && decoded.pcmBytes.isNotEmpty()) {
            encodePcmToAacM4a(
                pcmBytes = decoded.pcmBytes,
                sampleRate = decoded.sampleRate,
                channelCount = decoded.channelCount,
                targetBitrateBps = quality.bitrateKbps * 1000,
                outputFile = tempOutFile
            )
        } else {
            false
        }

        if (!encodedOk) {
            if (decoded != null && decoded.pcmBytes.isNotEmpty()) {
                val wavTemp = File(tempDir, "ringtone_${System.currentTimeMillis()}.wav")
                writeWavFile(wavTemp, decoded.pcmBytes, decoded.sampleRate, decoded.channelCount)
                actualFile = wavTemp
                outputMime = "audio/wav"
                outputExtension = "wav"
            } else {
                // Last-resort copy if decoding completely unsupported on device
                val fallbackFile = File(tempDir, "ringtone_${System.currentTimeMillis()}.m4a")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(fallbackFile).use { output -> input.copyTo(output) }
                }
                actualFile = fallbackFile
            }
        }

        val finalDisplayName = "$cleanBaseName (مقطوعة).$outputExtension"
        val savedUri = publishToDeviceRingtones(
            sourceFile = actualFile,
            displayName = finalDisplayName,
            mimeType = outputMime,
            durationMs = trimmedDurationSec * 1000L
        )
        val savedBytes = actualFile.length().coerceAtLeast(1024L)
        tempOutFile.delete()
        if (actualFile != tempOutFile) {
            actualFile.delete()
        }

        SavedRingtoneResult(
            fileName = finalDisplayName,
            outputUri = savedUri,
            durationSeconds = trimmedDurationSec,
            fileSizeBytes = savedBytes,
            quality = quality
        )
    }

    suspend fun createDemoToneUri(): Pair<Uri, String> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "ringtones").apply { mkdirs() }
        val file = File(dir, "morning_calm_demo.wav")
        if (!file.exists() || file.length() < 10_000L) {
            val sampleRate = 22050
            val totalSeconds = 45
            val totalSamples = sampleRate * totalSeconds
            val pcm = ByteArray(totalSamples * 2)
            val buffer = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)

            // Warm pleasant pentatonic chime melody (C5, E5, G5, A5, D5, G4)
            val notes = doubleArrayOf(523.25, 659.25, 783.99, 880.0, 587.33, 659.25, 783.99, 523.25)
            val noteLengthSec = 0.75
            val samplesPerNote = (sampleRate * noteLengthSec).toInt()

            for (i in 0 until totalSamples) {
                val noteIdx = (i / samplesPerNote) % notes.size
                val posInNote = (i % samplesPerNote).toDouble() / sampleRate
                val t = i.toDouble() / sampleRate
                val freq = notes[noteIdx]
                val attack = min(1.0, posInNote / 0.025)
                val decay = exp(-posInNote * 2.6)
                val env = attack * decay
                val fundamental = sin(2.0 * PI * freq * t)
                val harmonic = 0.32 * sin(2.0 * PI * (freq * 2.0) * t)
                val pad = 0.18 * sin(2.0 * PI * (freq * 0.5) * t)
                val sampleVal = ((fundamental + harmonic + pad) * env * 12000.0)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer.putShort(sampleVal.toShort())
            }
            writeWavFile(file, pcm, sampleRate, 1)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        uri to "نغمة الصباح الهادئة.wav"
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String?, Long> {
        var name: String? = null
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        if (size <= 0L) {
            runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0) size = afd.length
                }
            }
        }
        return name to size
    }

    private fun resolveSourceLabel(uri: Uri): String {
        val str = uri.toString().lowercase()
        return when {
            str.contains("download") -> "مجلد التنزيلات"
            str.contains("ringtone") || uri.authority?.contains("fileprovider") == true -> "استوديو النغمات"
            str.contains("music") -> "مجلد الموسيقى"
            else -> "ذاكرة الهاتف"
        }
    }

    private fun extractDurationMs(uri: Uri): Long {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, uri)
            val durStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durStr?.toLongOrNull() ?: 30_000L
        } catch (_: Exception) {
            30_000L
        } finally {
            runCatching { mmr.release() }
        }
    }

    private fun extractWaveformBars(uri: Uri, durationMs: Long, barCount: Int): List<Float> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            val audioTrackIndex = findAudioTrackIndex(extractor)
            if (audioTrackIndex < 0) return defaultWaveform(barCount)

            extractor.selectTrack(audioTrackIndex)
            val format = extractor.getTrackFormat(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return defaultWaveform(barCount)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val totalUs = (durationMs * 1000L).coerceAtLeast(1_000_000L)
            val amplitudes = FloatArray(barCount)
            val bufferInfo = MediaCodec.BufferInfo()

            for (i in 0 until barCount) {
                val targetUs = (totalUs * i) / barCount
                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()

                var maxAmp = 0.0f
                var decodedFrames = 0
                var attempts = 0
                while (decodedFrames < 2 && attempts < 14) {
                    attempts++
                    val inIdx = codec.dequeueInputBuffer(5_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 5_000)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val rms = computePcmRms(outBuf)
                            if (rms > maxAmp) maxAmp = rms
                            decodedFrames++
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                    } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        // continue
                    }
                }
                amplitudes[i] = maxAmp
            }

            val peak = amplitudes.maxOrNull()?.takeIf { it > 0.005f } ?: 1f
            amplitudes.map { raw ->
                ((raw / peak) * 0.85f + 0.15f).coerceIn(0.14f, 1.0f)
            }
        } catch (_: Exception) {
            defaultWaveform(barCount)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun computePcmRms(buffer: ByteBuffer): Float {
        val dup = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        var sumSq = 0.0
        var count = 0
        while (dup.remaining() >= 2) {
            val sample = dup.short.toDouble() / 32768.0
            sumSq += sample * sample
            count++
        }
        return if (count > 0) sqrt(sumSq / count).toFloat() else 0f
    }

    private fun defaultWaveform(barCount: Int): List<Float> {
        return List(barCount) { idx ->
            val wave = abs(sin(idx * 0.42)) * 0.55 + abs(sin(idx * 0.91)) * 0.30
            (wave.toFloat() + 0.15f).coerceIn(0.16f, 1.0f)
        }
    }

    private data class DecodedPcm(
        val pcmBytes: ByteArray,
        val sampleRate: Int,
        val channelCount: Int
    )

    private fun decodeSegmentToPcm(uri: Uri, startUs: Long, endUs: Long): DecodedPcm? {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            val trackIdx = findAudioTrackIndex(extractor)
            if (trackIdx < 0) return null

            extractor.selectTrack(trackIdx)
            val format = extractor.getTrackFormat(trackIdx)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            // Seek slightly before startUs for clean frame decoding
            val seekUs = max(0L, startUs - 200_000L)
            extractor.seekTo(seekUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(format, null, null, 0)
            decoder.start()

            val pcmOut = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var loops = 0

            while (!outputDone && loops < 40_000) {
                loops++
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            val sampleTime = extractor.sampleTime
                            if (sampleSize < 0 || sampleTime > endUs + 200_000L) {
                                decoder.queueInputBuffer(
                                    inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, sampleSize, sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = decoder.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = decoder.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            val pts = info.presentationTimeUs
                            if (pts in startUs..endUs) {
                                val chunk = ByteArray(info.size)
                                outBuf.position(info.offset)
                                outBuf.get(chunk)
                                pcmOut.write(chunk)
                            }
                        }
                        decoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            DecodedPcm(
                pcmBytes = pcmOut.toByteArray(),
                sampleRate = sampleRate,
                channelCount = channelCount
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun encodePcmToAacM4a(
        pcmBytes: ByteArray,
        sampleRate: Int,
        channelCount: Int,
        targetBitrateBps: Int,
        outputFile: File
    ): Boolean {
        val candidateBitrates = listOf(targetBitrateBps, 192_000, 128_000).distinct()
        for (bitrate in candidateBitrates) {
            if (tryEncodeAac(pcmBytes, sampleRate, channelCount, bitrate, outputFile)) {
                return true
            }
            outputFile.delete()
        }
        return false
    }

    private fun tryEncodeAac(
        pcmBytes: ByteArray,
        sampleRate: Int,
        channelCount: Int,
        bitrateBps: Int,
        outputFile: File
    ): Boolean {
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        return try {
            val outFormat = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                sampleRate,
                channelCount
            ).apply {
                setInteger(
                    MediaFormat.KEY_AAC_PROFILE,
                    MediaCodecInfo.CodecProfileLevel.AACObjectLC
                )
                setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            encoder.configure(outFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            val info = MediaCodec.BufferInfo()
            var offset = 0
            var inputDone = false
            var outputDone = false
            val bytesPerSampleFrame = 2 * channelCount.coerceAtLeast(1)
            var totalFramesFed = 0L
            var loops = 0

            while (!outputDone && loops < 40_000) {
                loops++
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            if (offset >= pcmBytes.size) {
                                val ptsUs = (totalFramesFed * 1_000_000L) / sampleRate
                                encoder.queueInputBuffer(
                                    inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val toCopy = min(inBuf.capacity(), pcmBytes.size - offset)
                                val alignedCopy = (toCopy / bytesPerSampleFrame) * bytesPerSampleFrame
                                val copyLen = if (alignedCopy > 0) alignedCopy else toCopy
                                inBuf.put(pcmBytes, offset, copyLen)
                                val ptsUs = (totalFramesFed * 1_000_000L) / sampleRate
                                encoder.queueInputBuffer(inIdx, 0, copyLen, ptsUs, 0)
                                offset += copyLen
                                totalFramesFed += copyLen / bytesPerSampleFrame
                            }
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        val isCodecConfig = (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                        if (outBuf != null && info.size > 0 && !isCodecConfig && muxerStarted) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIndex, outBuf, info)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
            muxerStarted && outputFile.exists() && outputFile.length() > 0L
        } catch (_: Exception) {
            false
        } finally {
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    private fun writeWavFile(
        outFile: File,
        pcmBytes: ByteArray,
        sampleRate: Int,
        channelCount: Int
    ) {
        val byteRate = sampleRate * channelCount * 2
        val totalAudioLen = pcmBytes.size
        val totalDataLen = totalAudioLen + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1.toShort()) // PCM format
            putShort(channelCount.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channelCount * 2).toShort())
            putShort(16.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(totalAudioLen)
        }
        FileOutputStream(outFile).use { fos ->
            fos.write(header.array())
            fos.write(pcmBytes)
        }
    }

    private fun publishToDeviceRingtones(
        sourceFile: File,
        displayName: String,
        mimeType: String,
        durationMs: Long
    ): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.TITLE, displayName.substringBeforeLast('.'))
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_RINGTONES)
                put(MediaStore.Audio.Media.IS_RINGTONE, 1)
                put(MediaStore.Audio.Media.IS_NOTIFICATION, 1)
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                put(MediaStore.Audio.Media.DURATION, durationMs)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val inserted = runCatching {
                resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            }.getOrNull()

            if (inserted != null) {
                runCatching {
                    resolver.openOutputStream(inserted)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    val finishValues = ContentValues().apply {
                        put(MediaStore.Audio.Media.IS_PENDING, 0)
                    }
                    resolver.update(inserted, finishValues, null, null)
                }.onSuccess {
                    return inserted
                }
            }
        }

        // Fallback / API 24-28: save into app external ringtones dir and expose via FileProvider
        val extDir = context.getExternalFilesDir(Environment.DIRECTORY_RINGTONES)
            ?: File(context.filesDir, "ringtones")
        extDir.mkdirs()
        val safeName = "ringtone_${System.currentTimeMillis()}.${sourceFile.extension}"
        val destFile = File(extDir, safeName)
        sourceFile.copyTo(destFile, overwrite = true)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            destFile
        )
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) return i
        }
        return -1
    }
}
