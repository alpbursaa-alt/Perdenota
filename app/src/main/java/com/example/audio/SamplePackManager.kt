package com.example.audio

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.MusicMath
import com.example.data.model.MusicSection
import com.example.data.model.SampleEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.zip.ZipInputStream
import kotlin.math.abs

/**
 * Represents a verified open-licensed (CC0) sample pack source on GitHub.
 */
data class RepoPackSpec(
    val owner: String,
    val repo: String,
    val branch: String = "master",
    /** Any of these substrings must match the lowercased repo path (priority order). */
    val pathKeywordGroups: List<List<String>>,
    /** Exclude paths containing any of these tokens (e.g., pizzicato/tremolo when we want sustain). */
    val excludeTokens: List<String> = emptyList(),
    /** Prefer paths containing any of these tokens (e.g., "f", "mf", "sus"). */
    val preferTokens: List<String> = emptyList(),
    val targetSampleCount: Int = 11,
    val minSemitoneGap: Int = 3,
    val maxBytesPerFile: Long = 5_500_000L
)

data class SamplePackDescriptor(
    val instrumentId: String,
    val titleTr: String,
    val section: MusicSection?, // null for percussion
    val licenseBadge: String,
    val sourceName: String,
    val approxSizeLabel: String,
    val descriptionTr: String,
    val isReferenceApproximation: Boolean = false,
    val supportsLoop: Boolean = false,
    val repoSpec: RepoPackSpec? = null
)

data class PackStorageStats(
    val fileCount: Int,
    val sizeBytes: Long,
    val sourceLabel: String,
    val licenseLabel: String
)

sealed interface PackDownloadState {
    data object NotDownloaded : PackDownloadState
    data class Downloading(val progress: Float, val currentFile: String) : PackDownloadState
    data class Ready(
        val fileCount: Int,
        val sizeBytes: Long,
        val sourceLabel: String,
        val licenseLabel: String,
        val isInternalStorage: Boolean
    ) : PackDownloadState
    data class Error(val messageTr: String) : PackDownloadState
}

data class ParsedNote(
    val midi: Int,
    val hz: Double
)

/**
 * Pure-Kotlin note parser for sample filenames such as "piano_C4.wav", "Violin_Eb5.wav",
 * "Cello_F#3_v1.wav", "A4.wav", or "Cs4_mf.wav".
 */
object NotePitchParser {
    private val NOTE_REGEX = Regex(
        pattern = "(?:^|[\\s_\\-.(])([A-Ga-g])(#|b|s(?=[1-7])|sharp|flat)?([1-7])(?=$|[\\s_\\-.)])",
        option = RegexOption.IGNORE_CASE
    )

    private val baseOffsets = mapOf(
        'c' to 0,
        'd' to 2,
        'e' to 4,
        'f' to 5,
        'g' to 7,
        'a' to 9,
        'b' to 11
    )

    fun parse(fileName: String, referenceA4Hz: Double = 440.0): ParsedNote? {
        val stem = fileName.substringBeforeLast('.').replace("%23", "#")
        val matches = NOTE_REGEX.findAll(stem).toList()
        if (matches.isEmpty()) return null
        // Choose the most specific match (preferring explicit accidental or last note token)
        val best = matches.lastOrNull { it.groupValues[2].isNotEmpty() } ?: matches.last()
        val letter = best.groupValues[1].lowercase().firstOrNull() ?: return null
        val accidental = best.groupValues[2].lowercase()
        val octave = best.groupValues[3].toIntOrNull() ?: return null
        val base = baseOffsets[letter] ?: return null
        val accOffset = when (accidental) {
            "#", "s", "sharp" -> 1
            "b", "flat" -> -1
            else -> 0
        }
        val midi = (octave + 1) * 12 + base + accOffset
        if (midi !in 24..108) return null
        return ParsedNote(midi = midi, hz = MusicMath.midiToHz(midi, referenceA4Hz))
    }
}

object SampleMetaCodec {
    const val META_FILE_NAME = "sample_pack_meta.json"

    fun encode(
        source: String,
        license: String,
        samples: List<SampleEntry>
    ): String {
        val root = JSONObject().apply {
            put("source", source)
            put("license", license)
            put("updatedAtMs", System.currentTimeMillis())
            val arr = JSONArray()
            samples.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("file", s.file)
                        put("rootHz", s.rootHz)
                        if (s.rootMidi != null) put("rootMidi", s.rootMidi)
                        if (s.minHz != null) put("minHz", s.minHz)
                        if (s.maxHz != null) put("maxHz", s.maxHz)
                        if (s.loopStartFrame != null) put("loopStartFrame", s.loopStartFrame)
                        if (s.loopEndFrame != null) put("loopEndFrame", s.loopEndFrame)
                        put("crossfadeFrames", s.crossfadeFrames)
                        put("gain", s.gain.toDouble())
                    }
                )
            }
            put("samples", arr)
        }
        return root.toString(2)
    }

    data class DecodedMeta(
        val source: String,
        val license: String,
        val samples: List<SampleEntry>
    )

    fun decode(rawJson: String): DecodedMeta? = runCatching {
        val root = JSONObject(rawJson)
        val source = root.optString("source", "Yerel / İçe Aktarılan")
        val license = root.optString("license", "Özel")
        val arr = root.optJSONArray("samples") ?: JSONArray()
        val list = mutableListOf<SampleEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val file = o.optString("file").takeIf { it.isNotBlank() } ?: continue
            list.add(
                SampleEntry(
                    file = file,
                    rootHz = o.optDouble("rootHz", 440.0),
                    rootMidi = if (o.has("rootMidi") && !o.isNull("rootMidi")) o.getInt("rootMidi") else null,
                    minHz = if (o.has("minHz") && !o.isNull("minHz")) o.getDouble("minHz") else null,
                    maxHz = if (o.has("maxHz") && !o.isNull("maxHz")) o.getDouble("maxHz") else null,
                    loopStartFrame = if (o.has("loopStartFrame") && !o.isNull("loopStartFrame")) o.getInt("loopStartFrame") else null,
                    loopEndFrame = if (o.has("loopEndFrame") && !o.isNull("loopEndFrame")) o.getInt("loopEndFrame") else null,
                    crossfadeFrames = o.optInt("crossfadeFrames", 2048),
                    gain = o.optDouble("gain", 1.0).toFloat()
                )
            )
        }
        DecodedMeta(source = source, license = license, samples = list)
    }.getOrNull()
}

data class RepoTreeWavEntry(
    val path: String,
    val sizeBytes: Long
)

object SamplePackCatalog {
    val packs: List<SamplePackDescriptor> = listOf(
        SamplePackDescriptor(
            instrumentId = "piano",
            titleTr = "Akustik Piyano",
            section = MusicSection.WESTERN,
            licenseBadge = "CC0 1.0",
            sourceName = "VSCO-2-CE (Versilian Studios)",
            approxSizeLabel = "~12–18 MB",
            descriptionTr = "Duvar piyanosu çoklu nota kayıtları (3-4 yarım seste bir seyrek seçim).",
            supportsLoop = false,
            repoSpec = RepoPackSpec(
                owner = "sgossner",
                repo = "VSCO-2-CE",
                pathKeywordGroups = listOf(
                    listOf("upright nr1"),
                    listOf("upright", "piano"),
                    listOf("keys", "piano")
                ),
                excludeTokens = listOf("release", "pedal", "noise", "muted"),
                preferTokens = listOf("mf", "f", "dyn2", "v2"),
                targetSampleCount = 12,
                minSemitoneGap = 3
            )
        ),
        SamplePackDescriptor(
            instrumentId = "violin",
            titleTr = "Keman",
            section = MusicSection.WESTERN,
            licenseBadge = "CC0 1.0",
            sourceName = "VSCO-2-CE (Versilian Studios)",
            approxSizeLabel = "~10–16 MB",
            descriptionTr = "Solo keman uzun yay (sustain) kayıtları, otomatik yumuşak döngülü.",
            supportsLoop = true,
            repoSpec = RepoPackSpec(
                owner = "sgossner",
                repo = "VSCO-2-CE",
                pathKeywordGroups = listOf(
                    listOf("solo violin", "sus"),
                    listOf("solo violin", "vib"),
                    listOf("violin", "sus"),
                    listOf("violin")
                ),
                excludeTokens = listOf("pizz", "spic", "stacc", "trem", "col legno", "harm"),
                preferTokens = listOf("sus", "nv", "vib", "mf", "v2"),
                targetSampleCount = 10,
                minSemitoneGap = 3
            )
        ),
        SamplePackDescriptor(
            instrumentId = "cello",
            titleTr = "Çello",
            section = MusicSection.WESTERN,
            licenseBadge = "CC0 1.0",
            sourceName = "VSCO-2-CE (Versilian Studios)",
            approxSizeLabel = "~10–16 MB",
            descriptionTr = "Çello uzun yay kayıtları; dron ve Batı dersleri için ideal.",
            supportsLoop = true,
            repoSpec = RepoPackSpec(
                owner = "sgossner",
                repo = "VSCO-2-CE",
                pathKeywordGroups = listOf(
                    listOf("cello", "sus"),
                    listOf("cello", "vib"),
                    listOf("cello")
                ),
                excludeTokens = listOf("pizz", "spic", "stacc", "trem", "col legno", "harm"),
                preferTokens = listOf("sus", "mf", "v1", "v2"),
                targetSampleCount = 10,
                minSemitoneGap = 3
            )
        ),
        SamplePackDescriptor(
            instrumentId = "guitar",
            titleTr = "Klasik Gitar",
            section = MusicSection.WESTERN,
            licenseBadge = "CC0 1.0",
            sourceName = "VCSL (Versilian Community)",
            approxSizeLabel = "~6–12 MB",
            descriptionTr = "Açık lisanslı akustik/mızraplı telli kayıtları.",
            supportsLoop = false,
            repoSpec = RepoPackSpec(
                owner = "sgossner",
                repo = "VCSL",
                pathKeywordGroups = listOf(
                    listOf("classical guitar"),
                    listOf("acoustic guitar"),
                    listOf("guitar"),
                    listOf("harp")
                ),
                excludeTokens = listOf("strum", "mute", "harm", "noise", "perc", "fx"),
                preferTokens = listOf("mf", "f", "sus", "pluck"),
                targetSampleCount = 10,
                minSemitoneGap = 3
            )
        ),
        SamplePackDescriptor(
            instrumentId = "ney",
            titleTr = "Ney (Referans Flüt)",
            section = MusicSection.TURKISH,
            licenseBadge = "CC0 Referans",
            sourceName = "VCSL (Referans Nefesli)",
            approxSizeLabel = "~8–14 MB",
            descriptionTr = "Açık lisanslı CC0 ney çoklu örneği sınırlıdır; üflemeli referans indirilir. Kendi ney WAV/ZIP kaydınızı aktarabilirsiniz.",
            isReferenceApproximation = true,
            supportsLoop = true,
            repoSpec = RepoPackSpec(
                owner = "sgossner",
                repo = "VCSL",
                pathKeywordGroups = listOf(
                    listOf("bamboo flute"),
                    listOf("ocarina"),
                    listOf("recorder"),
                    listOf("flute")
                ),
                excludeTokens = listOf("stacc", "trill", "flutter", "fx", "noise"),
                preferTokens = listOf("sus", "mf", "nv", "long"),
                targetSampleCount = 9,
                minSemitoneGap = 3
            )
        ),
        SamplePackDescriptor(
            instrumentId = "kanun",
            titleTr = "Kanun (Referans Zither)",
            section = MusicSection.TURKISH,
            licenseBadge = "CC0 Referans",
            sourceName = "VCSL (Referans Telli)",
            approxSizeLabel = "~6–12 MB",
            descriptionTr = "Zither/Dan Tranh benzeri CC0 referans paketi. Gerçek kanun WAV/ZIP kaydınızı cihazdan içe aktarabilirsiniz.",
            isReferenceApproximation = true,
            supportsLoop = false,
            repoSpec = RepoPackSpec(
                owner = "sgossner",
                repo = "VCSL",
                pathKeywordGroups = listOf(
                    listOf("dan tranh"),
                    listOf("zither"),
                    listOf("psaltery"),
                    listOf("harp")
                ),
                excludeTokens = listOf("trem", "gliss", "fx", "noise", "mute"),
                preferTokens = listOf("mf", "f", "pluck"),
                targetSampleCount = 10,
                minSemitoneGap = 3
            )
        ),
        SamplePackDescriptor(
            instrumentId = "ud",
            titleTr = "Ud (Referans Lavta/Telli)",
            section = MusicSection.TURKISH,
            licenseBadge = "CC0 Referans",
            sourceName = "VCSL (Referans Telli)",
            approxSizeLabel = "~6–12 MB",
            descriptionTr = "Mızraplı telli CC0 referans paketi. Kendi ud WAV/ZIP kaydınızı cihazdan içe aktarabilirsiniz.",
            isReferenceApproximation = true,
            supportsLoop = false,
            repoSpec = RepoPackSpec(
                owner = "sgossner",
                repo = "VCSL",
                pathKeywordGroups = listOf(
                    listOf("lute"),
                    listOf("mandolin"),
                    listOf("strumstick"),
                    listOf("guitar")
                ),
                excludeTokens = listOf("trem", "strum", "mute", "fx", "noise"),
                preferTokens = listOf("mf", "f", "pluck"),
                targetSampleCount = 10,
                minSemitoneGap = 3
            )
        ),
        SamplePackDescriptor(
            instrumentId = "tanbur",
            titleTr = "Tanbur (Referans Telli)",
            section = MusicSection.TURKISH,
            licenseBadge = "CC0 Referans",
            sourceName = "VCSL (Referans Telli)",
            approxSizeLabel = "~6–12 MB",
            descriptionTr = "Uzun saplı/mızraplı CC0 referans paketi. Kendi tanbur WAV/ZIP kaydınızı cihazdan içe aktarabilirsiniz.",
            isReferenceApproximation = true,
            supportsLoop = false,
            repoSpec = RepoPackSpec(
                owner = "sgossner",
                repo = "VCSL",
                pathKeywordGroups = listOf(
                    listOf("strumstick"),
                    listOf("balalaika"),
                    listOf("psaltery"),
                    listOf("dan tranh")
                ),
                excludeTokens = listOf("trem", "strum", "fx", "noise"),
                preferTokens = listOf("mf", "f", "pluck"),
                targetSampleCount = 9,
                minSemitoneGap = 3
            )
        ),
        SamplePackDescriptor(
            instrumentId = "percussion",
            titleTr = "Ritim / Usul Vuruşları",
            section = null,
            licenseBadge = "CC0 1.0",
            sourceName = "VCSL (El Davulu)",
            approxSizeLabel = "~1–3 MB",
            descriptionTr = "Usul metronomu için gerçek düm / tek akustik vurmalı kayıtları.",
            supportsLoop = false,
            repoSpec = RepoPackSpec(
                owner = "sgossner",
                repo = "VCSL",
                pathKeywordGroups = listOf(
                    listOf("frame drum"),
                    listOf("djembe"),
                    listOf("hand drum"),
                    listOf("bongo")
                ),
                excludeTokens = listOf("roll", "loop", "fx", "noise"),
                preferTokens = listOf("f", "mf", "hit", "open", "slap"),
                targetSampleCount = 3,
                minSemitoneGap = 0
            )
        )
    )

    fun find(instrumentId: String): SamplePackDescriptor? =
        packs.find { it.instrumentId == instrumentId }
}

object SamplePackSelector {
    /**
     * Filters a repository WAV tree by prioritized keyword groups and chooses evenly spaced notes.
     */
    fun selectMatchingWavs(
        entries: List<RepoTreeWavEntry>,
        spec: RepoPackSpec,
        isPercussion: Boolean
    ): List<Pair<RepoTreeWavEntry, ParsedNote?>> {
        val wavs = entries.filter { entry ->
            entry.path.endsWith(".wav", ignoreCase = true) &&
                entry.sizeBytes in 8_000L..spec.maxBytesPerFile &&
                spec.excludeTokens.none { tok -> entry.path.lowercase().contains(tok) }
        }
        val matched = spec.pathKeywordGroups.firstNotNullOfOrNull { group ->
            val hits = wavs.filter { entry ->
                val p = entry.path.lowercase()
                group.all { tok -> p.contains(tok) }
            }
            if (hits.isNotEmpty()) hits else null
        }.orEmpty()

        if (matched.isEmpty()) return emptyList()

        // Prefer entries from the richest single subfolder for consistent timbre
        val byFolder = matched.groupBy { it.path.substringBeforeLast('/', "") }
        val scoredFolder = byFolder.entries.maxByOrNull { (_, list) ->
            val preferScore = list.count { e ->
                spec.preferTokens.any { t -> e.path.lowercase().contains(t) }
            }
            list.size * 2 + preferScore
        }?.value ?: matched

        if (isPercussion) {
            val picked = scoredFolder.sortedBy { it.sizeBytes }
            return buildList {
                if (picked.isNotEmpty()) add(picked.last() to null) // fuller hit -> dum
                if (picked.size > 1) add(picked.first() to null) // crisp hit -> tek
                if (picked.size > 2) add(picked[picked.size / 2] to null) // mid -> teke
            }.take(spec.targetSampleCount)
        }

        val parsed = scoredFolder.mapNotNull { e ->
            val fileName = e.path.substringAfterLast('/')
            val note = NotePitchParser.parse(fileName) ?: return@mapNotNull null
            e to note
        }
        if (parsed.isEmpty()) return emptyList()

        // Deduplicate by MIDI keeping preferred token & smaller file size
        val byMidi = parsed.groupBy { it.second.midi }.values.map { list ->
            list.maxByOrNull { (entry, _) ->
                val p = entry.path.lowercase()
                val pref = spec.preferTokens.count { p.contains(it) }
                pref * 10 - (entry.sizeBytes / 500_000L).toInt()
            } ?: list.first()
        }.sortedBy { it.second.midi }

        val selected = mutableListOf<Pair<RepoTreeWavEntry, ParsedNote>>()
        for (item in byMidi) {
            if (selected.isEmpty() || abs(item.second.midi - selected.last().second.midi) >= spec.minSemitoneGap) {
                selected.add(item)
            }
        }
        if (selected.size <= spec.targetSampleCount) return selected

        // Subsample evenly across the full pitch span
        val out = mutableListOf<Pair<RepoTreeWavEntry, ParsedNote>>()
        val maxIdx = selected.lastIndex
        for (i in 0 until spec.targetSampleCount) {
            val idx = ((i.toDouble() / (spec.targetSampleCount - 1).coerceAtLeast(1)) * maxIdx).toInt()
            val candidate = selected[idx]
            if (out.none { it.second.midi == candidate.second.midi }) {
                out.add(candidate)
            }
        }
        return out
    }

    /** Safe path guard preventing Zip Slip attacks on extracted archives. */
    fun isSafeZipDestination(destDir: File, entryName: String): Boolean {
        val normalized = entryName.replace('\\', '/')
        if (normalized.isBlank() || normalized.startsWith("/") || normalized.split('/').any { it == ".." }) {
            return false
        }
        val cleanName = normalized.substringAfterLast('/')
        if (cleanName.isBlank() || cleanName.contains("..")) return false
        val target = File(destDir, cleanName).canonicalPath
        val base = destDir.canonicalPath + File.separator
        return target.startsWith(base)
    }
}

class SamplePackManager(
    val internalSamplesDir: File
) {
    private val repoTreeCache = mutableMapOf<String, List<RepoTreeWavEntry>>()

    init {
        if (!internalSamplesDir.exists()) internalSamplesDir.mkdirs()
    }

    fun getPackDir(instrumentId: String): File = File(internalSamplesDir, instrumentId)

    fun scanPackStats(): Map<String, PackStorageStats> {
        val result = mutableMapOf<String, PackStorageStats>()
        SamplePackCatalog.packs.forEach { pack ->
            val dir = getPackDir(pack.instrumentId)
            if (!dir.exists()) return@forEach
            val wavs = dir.listFiles { f ->
                f.isFile && f.extension.equals("wav", ignoreCase = true)
            }.orEmpty()
            if (wavs.isEmpty()) return@forEach
            val metaFile = File(dir, SampleMetaCodec.META_FILE_NAME)
            val meta = if (metaFile.exists()) SampleMetaCodec.decode(runCatching { metaFile.readText() }.getOrDefault("")) else null
            result[pack.instrumentId] = PackStorageStats(
                fileCount = wavs.size,
                sizeBytes = wavs.sumOf { it.length() },
                sourceLabel = meta?.source ?: "Yerel Örnekler",
                licenseLabel = meta?.license ?: "Özel"
            )
        }
        return result
    }

    fun deletePack(instrumentId: String): Boolean {
        val dir = getPackDir(instrumentId)
        if (!dir.exists()) return true
        return dir.deleteRecursively()
    }

    suspend fun downloadPack(
        pack: SamplePackDescriptor,
        onProgress: (progress: Float, currentFile: String) -> Unit
    ): Result<PackStorageStats> = withContext(Dispatchers.IO) {
        val spec = pack.repoSpec ?: return@withContext Result.failure(
            IllegalStateException("Bu paket için otomatik indirme kaynağı tanımlı değil.")
        )
        runCatching {
            onProgress(0.05f, "${pack.sourceName} taranıyor…")
            val tree = fetchRepoWavTree(spec.owner, spec.repo, spec.branch)
            currentCoroutineContext().ensureActive()

            val isPerc = pack.instrumentId == "percussion"
            val chosen = SamplePackSelector.selectMatchingWavs(tree, spec, isPerc)
            require(chosen.isNotEmpty()) {
                "Kaynak depoda uygun WAV dosyası bulunamadı. Yerel WAV/ZIP içe aktarabilirsiniz."
            }

            val targetDir = getPackDir(pack.instrumentId).apply { mkdirs() }
            // Clear stale .tmp files only
            targetDir.listFiles { f -> f.name.endsWith(".tmp") }?.forEach { it.delete() }

            val entriesMeta = mutableListOf<SampleEntry>()
            var totalBytes = 0L
            val percNames = listOf("dum.wav", "tek.wav", "teke.wav")

            chosen.forEachIndexed { index, (repoEntry, parsedNote) ->
                currentCoroutineContext().ensureActive()
                val rawFileName = if (isPerc) {
                    percNames.getOrElse(index) { "perc_$index.wav" }
                } else {
                    sanitizeFileName(repoEntry.path.substringAfterLast('/'))
                }
                val baseProgress = 0.1f + (index.toFloat() / chosen.size.coerceAtLeast(1)) * 0.85f
                onProgress(baseProgress, "${index + 1}/${chosen.size}: $rawFileName")

                val rawUrl = buildRawGitHubUrl(spec.owner, spec.repo, spec.branch, repoEntry.path)
                val tmpFile = File(targetDir, "$rawFileName.tmp")
                val destFile = File(targetDir, rawFileName)

                try {
                    streamUrlToFile(rawUrl, tmpFile, maxBytes = spec.maxBytesPerFile + 512_000L)
                    val decoded = FileInputStream(tmpFile).use { WavSampleDecoder.decode(it).getOrThrow() }
                    if (destFile.exists()) destFile.delete()
                    check(tmpFile.renameTo(destFile)) { "$rawFileName kaydedilemedi." }
                    totalBytes += destFile.length()

                    entriesMeta.add(
                        buildSampleEntry(
                            fileName = rawFileName,
                            parsed = parsedNote,
                            decoded = decoded,
                            supportsLoop = pack.supportsLoop && !isPerc
                        )
                    )
                } catch (e: CancellationException) {
                    tmpFile.delete()
                    throw e
                } catch (e: Exception) {
                    tmpFile.delete()
                    throw IllegalStateException("$rawFileName indirilemedi: ${e.message}")
                }
            }

            if (entriesMeta.isEmpty()) {
                throw IllegalStateException("Hiçbir geçerli WAV dosyası indirilemedi.")
            }

            val metaJson = SampleMetaCodec.encode(
                source = pack.sourceName,
                license = pack.licenseBadge,
                samples = entriesMeta
            )
            File(targetDir, SampleMetaCodec.META_FILE_NAME).writeText(metaJson)
            onProgress(1.0f, "Tamamlandı")

            PackStorageStats(
                fileCount = entriesMeta.size,
                sizeBytes = totalBytes,
                sourceLabel = pack.sourceName,
                licenseLabel = pack.licenseBadge
            )
        }
    }

    suspend fun importLocalUris(
        instrumentId: String,
        uris: List<Uri>,
        contentResolver: ContentResolver,
        onProgress: (Float, String) -> Unit
    ): Result<PackStorageStats> = withContext(Dispatchers.IO) {
        runCatching {
            require(uris.isNotEmpty()) { "Hiç dosya seçilmedi." }
            val pack = SamplePackCatalog.find(instrumentId)
            val supportsLoop = pack?.supportsLoop ?: false
            val targetDir = getPackDir(instrumentId).apply { mkdirs() }
            var addedCount = 0

            uris.forEachIndexed { i, uri ->
                currentCoroutineContext().ensureActive()
                val displayName = resolveDisplayName(contentResolver, uri)
                onProgress((i.toFloat() / uris.size).coerceIn(0f, 0.9f), displayName)
                if (displayName.lowercase().endsWith(".zip")) {
                    contentResolver.openInputStream(uri)?.use { stream ->
                        addedCount += extractWavsFromZip(stream, targetDir)
                    } ?: throw IllegalStateException("$displayName açılamadı.")
                } else if (displayName.lowercase().endsWith(".wav")) {
                    val safeName = sanitizeFileName(displayName)
                    val tmpFile = File(targetDir, "$safeName.tmp")
                    val destFile = File(targetDir, safeName)
                    try {
                        contentResolver.openInputStream(uri)?.use { input ->
                            copyLimited(input, tmpFile, 25_000_000L)
                        } ?: throw IllegalStateException("$displayName açılamadı.")
                        FileInputStream(tmpFile).use { WavSampleDecoder.decode(it).getOrThrow() }
                        if (destFile.exists()) destFile.delete()
                        check(tmpFile.renameTo(destFile)) { "$safeName kopyalanamadı." }
                        addedCount++
                    } catch (e: Exception) {
                        tmpFile.delete()
                        throw IllegalStateException("$displayName geçersiz WAV: ${e.message}")
                    }
                }
            }

            require(addedCount > 0) { "Seçilen dosyalarda geçerli PCM WAV bulunamadı (.wav veya .zip seçin)." }
            rebuildMetadataForDirectory(
                targetDir = targetDir,
                sourceLabel = "Cihazdan İçe Aktarıldı",
                licenseLabel = "Yerel",
                supportsLoop = supportsLoop && instrumentId != "percussion"
            )
        }
    }

    suspend fun downloadFromCustomUrl(
        instrumentId: String,
        urlString: String,
        onProgress: (Float, String) -> Unit
    ): Result<PackStorageStats> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = urlString.trim()
            require(trimmed.startsWith("https://", ignoreCase = true)) {
                "Güvenlik için yalnızca HTTPS (https://) bağlantıları kabul edilir."
            }
            val parsedUrl = URL(trimmed)
            val fileName = sanitizeFileName(parsedUrl.path.substringAfterLast('/').ifBlank { "pack.zip" })
            val pack = SamplePackCatalog.find(instrumentId)
            val targetDir = getPackDir(instrumentId).apply { mkdirs() }
            val tmpArchive = File(targetDir, "$fileName.tmp")
            onProgress(0.1f, "Bağlanılıyor: $fileName")

            try {
                streamUrlToFile(trimmed, tmpArchive, maxBytes = 60_000_000L)
                onProgress(0.65f, "Dosya doğrulanıyor…")
                if (fileName.lowercase().endsWith(".zip")) {
                    val count = FileInputStream(tmpArchive).use { extractWavsFromZip(it, targetDir) }
                    require(count > 0) { "ZIP içinde geçerli .wav dosyası bulunamadı." }
                } else {
                    FileInputStream(tmpArchive).use { WavSampleDecoder.decode(it).getOrThrow() }
                    val finalWav = File(targetDir, if (fileName.lowercase().endsWith(".wav")) fileName else "$fileName.wav")
                    if (finalWav.exists()) finalWav.delete()
                    check(tmpArchive.renameTo(finalWav)) { "WAV kaydedilemedi." }
                }
            } finally {
                if (tmpArchive.exists()) tmpArchive.delete()
            }

            onProgress(0.95f, "Katalog güncelleniyor…")
            rebuildMetadataForDirectory(
                targetDir = targetDir,
                sourceLabel = "Özel HTTPS Paketi",
                licenseLabel = "Özel URL",
                supportsLoop = (pack?.supportsLoop ?: false) && instrumentId != "percussion"
            )
        }
    }

    private fun rebuildMetadataForDirectory(
        targetDir: File,
        sourceLabel: String,
        licenseLabel: String,
        supportsLoop: Boolean
    ): PackStorageStats {
        val wavs = targetDir.listFiles { f ->
            f.isFile && f.extension.equals("wav", ignoreCase = true)
        }.orEmpty().sortedBy { it.name }

        val entries = mutableListOf<SampleEntry>()
        var totalSize = 0L
        wavs.forEach { file ->
            val decoded = runCatching {
                FileInputStream(file).use { WavSampleDecoder.decode(it).getOrThrow() }
            }.getOrNull() ?: return@forEach
            totalSize += file.length()
            val parsed = NotePitchParser.parse(file.name)
            entries.add(buildSampleEntry(file.name, parsed, decoded, supportsLoop))
        }
        require(entries.isNotEmpty()) { "Klasörde okunabilir WAV dosyası yok." }
        File(targetDir, SampleMetaCodec.META_FILE_NAME).writeText(
            SampleMetaCodec.encode(sourceLabel, licenseLabel, entries)
        )
        return PackStorageStats(
            fileCount = entries.size,
            sizeBytes = totalSize,
            sourceLabel = sourceLabel,
            licenseLabel = licenseLabel
        )
    }

    private fun buildSampleEntry(
        fileName: String,
        parsed: ParsedNote?,
        decoded: DecodedSample,
        supportsLoop: Boolean
    ): SampleEntry {
        val loopStart = if (supportsLoop && decoded.frameCount > 8000) (decoded.frameCount * 0.35).toInt() else null
        val loopEnd = if (supportsLoop && decoded.frameCount > 8000) (decoded.frameCount * 0.78).toInt() else null
        return SampleEntry(
            file = fileName,
            rootHz = parsed?.hz ?: 440.0,
            rootMidi = parsed?.midi,
            minHz = null,
            maxHz = null,
            loopStartFrame = loopStart,
            loopEndFrame = loopEnd,
            crossfadeFrames = if (loopStart != null) 2048 else 0,
            gain = 1.0f
        )
    }

    private fun extractWavsFromZip(input: InputStream, destDir: File): Int {
        var count = 0
        ZipInputStream(BufferedInputStream(input)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val entryName = entry.name
                if (!entry.isDirectory && entryName.lowercase().endsWith(".wav") &&
                    !entryName.contains("__MACOSX") &&
                    SamplePackSelector.isSafeZipDestination(destDir, entryName)
                ) {
                    val safeName = sanitizeFileName(entryName.substringAfterLast('/').substringAfterLast('\\'))
                    val tmpFile = File(destDir, "$safeName.tmp")
                    val outFile = File(destDir, safeName)
                    try {
                        copyLimitedNoClose(zis, tmpFile, 20_000_000L)
                        FileInputStream(tmpFile).use { WavSampleDecoder.decode(it).getOrThrow() }
                        if (outFile.exists()) outFile.delete()
                        if (tmpFile.renameTo(outFile)) count++
                    } catch (_: Exception) {
                        tmpFile.delete()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return count
    }

    private fun fetchRepoWavTree(owner: String, repo: String, branch: String): List<RepoTreeWavEntry> {
        val cacheKey = "$owner/$repo@$branch"
        synchronized(repoTreeCache) {
            repoTreeCache[cacheKey]?.let { return it }
        }
        val apiUrl = "https://api.github.com/repos/$owner/$repo/git/trees/$branch?recursive=1"
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 25_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "PerdeNota-Android")
        }
        try {
            val code = conn.responseCode
            if (code == 403 || code == 429) {
                throw IllegalStateException("GitHub API hız sınırına ulaşıldı. Biraz sonra tekrar deneyin veya WAV/ZIP seçin.")
            }
            if (code !in 200..299) {
                throw IllegalStateException("Sunucu yanıt vermedi (HTTP $code). İnternet bağlantınızı kontrol edin.")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val treeArr = json.optJSONArray("tree") ?: JSONArray()
            val wavList = mutableListOf<RepoTreeWavEntry>()
            for (i in 0 until treeArr.length()) {
                val item = treeArr.getJSONObject(i)
                if (item.optString("type") != "blob") continue
                val path = item.optString("path")
                if (path.endsWith(".wav", ignoreCase = true)) {
                    wavList.add(RepoTreeWavEntry(path = path, sizeBytes = item.optLong("size", 0L)))
                }
            }
            synchronized(repoTreeCache) { repoTreeCache[cacheKey] = wavList }
            return wavList
        } finally {
            conn.disconnect()
        }
    }

    private fun buildRawGitHubUrl(owner: String, repo: String, branch: String, path: String): String {
        val encoded = path.split('/').joinToString("/") { seg ->
            URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
        }
        return "https://raw.githubusercontent.com/$owner/$repo/$branch/$encoded"
    }

    private fun streamUrlToFile(urlStr: String, outFile: File, maxBytes: Long) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "PerdeNota-Android")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            val contentLength = conn.contentLengthLong
            if (contentLength > maxBytes) {
                throw IllegalStateException("Dosya çok büyük (${contentLength / 1_048_576} MB).")
            }
            conn.inputStream.use { input ->
                copyLimited(input, outFile, maxBytes)
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun copyLimited(input: InputStream, outFile: File, maxBytes: Long) {
        FileOutputStream(outFile).use { out ->
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) throw IllegalStateException("Dosya boyutu sınırı aşıldı.")
                out.write(buf, 0, read)
            }
        }
    }

    private fun copyLimitedNoClose(input: InputStream, outFile: File, maxBytes: Long) {
        FileOutputStream(outFile).use { out ->
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) throw IllegalStateException("Dosya boyutu sınırı aşıldı.")
                out.write(buf, 0, read)
            }
        }
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9._#\\-() ]"), "_").trim()
        return cleaned.ifBlank { "sample.wav" }
    }

    private fun resolveDisplayName(cr: ContentResolver, uri: Uri): String {
        runCatching {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx) ?: "sample.wav"
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "sample.wav"
    }
}
