package com.example.audio

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class DecodedSample(
    val pcmMono: FloatArray,
    val sampleRate: Int,
    val channelsOriginal: Int,
    val bitsPerSample: Int
) {
    val frameCount: Int get() = pcmMono.size
}

object WavSampleDecoder {

    /**
     * Decodes uncompressed WAV (PCM 16-bit, PCM 24-bit, PCM 32-bit int, or IEEE 32-bit float)
     * into a normalized mono FloatArray in [-1f, 1f]. Properly skips extra RIFF chunks.
     */
    fun decode(inputStream: InputStream): Result<DecodedSample> = runCatching {
        val bytes = inputStream.use { it.readBytes() }
        require(bytes.size >= 44) { "WAV dosyası çok kısa (${bytes.size} bayt)." }

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        require(riff == "RIFF" && wave == "WAVE") { "Geçersiz WAV başlığı (RIFF/WAVE bekleniyor)." }

        var audioFormat = 0
        var channels = 0
        var sampleRate = 0
        var bitsPerSample = 0
        var dataOffset = -1
        var dataSize = 0

        var pos = 12
        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(pos + 4)
            val chunkDataStart = pos + 8
            if (chunkSize < 0 || chunkDataStart + chunkSize > bytes.size) {
                // Clamp malformed trailing data chunk safely if it's "data"
                if (chunkId == "data" && chunkDataStart < bytes.size) {
                    dataOffset = chunkDataStart
                    dataSize = bytes.size - chunkDataStart
                }
                break
            }

            when (chunkId) {
                "fmt " -> {
                    require(chunkSize >= 16) { "Eksik WAV fmt bloğu." }
                    audioFormat = buf.getShort(chunkDataStart).toInt() and 0xFFFF
                    channels = buf.getShort(chunkDataStart + 2).toInt() and 0xFFFF
                    sampleRate = buf.getInt(chunkDataStart + 4)
                    bitsPerSample = buf.getShort(chunkDataStart + 14).toInt() and 0xFFFF
                }
                "data" -> {
                    dataOffset = chunkDataStart
                    dataSize = chunkSize
                }
            }
            // RIFF chunks are padded to even byte boundaries
            pos = chunkDataStart + chunkSize + (chunkSize and 1)
        }

        require(channels in 1..8) { "Desteklenmeyen kanal sayısı: $channels" }
        require(sampleRate in 8000..192000) { "Desteklenmeyen örnekleme hızı: $sampleRate Hz" }
        require(dataOffset >= 0 && dataSize > 0) { "WAV içinde 'data' bloğu bulunamadı." }

        val bytesPerSample = bitsPerSample / 8
        require(bytesPerSample in listOf(2, 3, 4)) {
            "Desteklenmeyen bit derinliği: $bitsPerSample-bit (16/24/32-bit önerilir)."
        }
        val isFloat = audioFormat == 3 && bitsPerSample == 32
        val isPcm = audioFormat == 1
        require(isPcm || isFloat) {
            "Yalnızca sıkıştırılmamış PCM veya 32-bit Float WAV destekleniyor (fmt=$audioFormat)."
        }

        val frameSize = bytesPerSample * channels
        val frameCount = dataSize / frameSize
        require(frameCount > 0) { "WAV dosyasında ses örneği yok." }

        val mono = FloatArray(frameCount)
        val invChannels = 1f / channels

        var cursor = dataOffset
        for (frame in 0 until frameCount) {
            var sum = 0f
            for (ch in 0 until channels) {
                val sample = when {
                    isFloat -> buf.getFloat(cursor)
                    bitsPerSample == 16 -> buf.getShort(cursor) / 32768f
                    bitsPerSample == 24 -> {
                        val b0 = bytes[cursor].toInt() and 0xFF
                        val b1 = bytes[cursor + 1].toInt() and 0xFF
                        val b2 = bytes[cursor + 2].toInt() // sign-extended
                        val value = (b2 shl 16) or (b1 shl 8) or b0
                        value / 8388608f
                    }
                    else -> buf.getInt(cursor) / 2147483648f
                }
                sum += sample
                cursor += bytesPerSample
            }
            mono[frame] = (sum * invChannels).coerceIn(-1f, 1f)
        }

        DecodedSample(
            pcmMono = mono,
            sampleRate = sampleRate,
            channelsOriginal = channels,
            bitsPerSample = bitsPerSample
        )
    }
}
