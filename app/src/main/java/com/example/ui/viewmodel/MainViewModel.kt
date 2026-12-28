package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MicPitchMonitor
import com.example.audio.PackDownloadState
import com.example.audio.PlayResult
import com.example.audio.SampleAudioEngine
import com.example.audio.SamplePackCatalog
import com.example.audio.SamplePackManager
import com.example.audio.TunerEvaluator
import com.example.audio.TunerReading
import java.io.File
import com.example.data.json.TheoryJsonLoader
import com.example.data.local.EngineSettings
import com.example.data.local.GameStatsEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.local.PerdeNotaDatabase
import com.example.data.local.ProgressRepository
import com.example.data.local.SavedMelodyEntity
import com.example.data.local.SettingsRepository
import com.example.data.local.UserProgressEntity
import com.example.data.local.WeakQuestionEntity
import com.example.data.model.ActiveNoteDisplay
import com.example.data.model.AhenkProfile
import com.example.data.model.BadgeCatalog
import com.example.data.model.DortluPattern
import com.example.data.model.EarQuestion
import com.example.data.model.InstrumentStatus
import com.example.data.model.KomaViewMode
import com.example.data.model.MelodyCodec
import com.example.data.model.MusicMath
import com.example.data.model.MusicSection
import com.example.data.model.PerdeDefinition
import com.example.data.model.RecordedNoteEvent
import com.example.data.model.RhythmLibrary
import com.example.data.model.SingTarget
import com.example.data.model.TurkishCurriculum
import com.example.data.model.TurkishLesson
import com.example.data.model.TurkishTheoryData
import com.example.ui.components.DronePitchOption
import com.example.ui.components.turkishDroneOptions
import com.example.ui.components.westernDroneOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    HOME, WESTERN, TURKISH, TOOLS, STUDIO
}

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isWarning: Boolean = false) : UiEvent
}

data class MainUiState(
    val isLoading: Boolean = true,
    val destination: AppDestination = AppDestination.HOME,
    val settings: EngineSettings = EngineSettings(),
    val userProgress: UserProgressEntity = UserProgressEntity(),
    val lessonProgressMap: Map<String, LessonProgressEntity> = emptyMap(),
    val weakQuestions: List<WeakQuestionEntity> = emptyList(),
    val instrumentStatuses: List<InstrumentStatus> = emptyList(),
    val turkishTheory: TurkishTheoryData? = null,
    val turkishLessons: List<TurkishLesson> = emptyList(),
    val manifestRawJson: String = "",
    val readmeGuideText: String = "",
    val activeWesternNotes: Map<Int, ActiveNoteDisplay> = emptyMap(),
    val activeTurkishNotes: Map<Int, ActiveNoteDisplay> = emptyMap(),
    val lastWesternNote: ActiveNoteDisplay? = null,
    val lastTurkishNote: ActiveNoteDisplay? = null,
    val selectedDortluId: String? = null,
    val showBesliExtension: Boolean = false,
    val activeVoiceCount: Int = 0,
    val lastSampleFeedback: String? = null,
    val lastMissingInstrumentId: String? = null,
    val westernOctaveStart: Int = 3, // C3..B4 default visible 2 octaves
    val openWesternLessonId: String? = null,
    val openTurkishLessonId: String? = null,
    val openWeakReviewMode: Boolean = false,
    val isPlayingSequence: Boolean = false,
    // Stage 4: Tuner, Usul/Metronome, Drone, Melody Recorder
    val isMicListening: Boolean = false,
    val tunerTurkishMode: Boolean = true,
    val tunerToleranceCents: Float = 8f,
    val tunerReading: TunerReading? = null,
    val micError: String? = null,
    val isUsulPlaying: Boolean = false,
    val usulPatternId: String = "tr_sofyan",
    val usulBpm: Int = 92,
    val usulActiveBeatIndex: Int = -1,
    val usulHapticEnabled: Boolean = true,
    val loadedPercussionCount: Int = 0,
    val isDroneActive: Boolean = false,
    val droneTurkishMode: Boolean = true,
    val dronePitchId: String = "tr_rast",
    val droneAddFifth: Boolean = true,
    val droneInstrumentId: String = "ney",
    val isRecordingMelody: Boolean = false,
    val recorderDraftEvents: List<RecordedNoteEvent> = emptyList(),
    val savedMelodies: List<SavedMelodyEntity> = emptyList(),
    // Stage 5: Games & Badges
    val openGamesMode: Boolean = false,
    val gameStats: GameStatsEntity = GameStatsEntity(),
    val unlockedBadgeIds: Set<String> = emptySet(),
    // CC0 Sample Pack Downloader & Offline Cache
    val settingsLoaded: Boolean = false,
    val packStates: Map<String, PackDownloadState> = emptyMap()
) {
    val westernInstruments: List<InstrumentStatus>
        get() = instrumentStatuses.filter { it.manifest.section == MusicSection.WESTERN }

    val turkishInstruments: List<InstrumentStatus>
        get() = instrumentStatuses.filter { it.manifest.section == MusicSection.TURKISH }

    val currentWesternStatus: InstrumentStatus?
        get() = westernInstruments.find { it.manifest.id == settings.selectedWesternInstrument }
            ?: westernInstruments.firstOrNull()

    val currentTurkishStatus: InstrumentStatus?
        get() = turkishInstruments.find { it.manifest.id == settings.selectedTurkishInstrument }
            ?: turkishInstruments.firstOrNull()

    val currentAhenk: AhenkProfile
        get() = turkishTheory?.ahenkler?.find { it.id == settings.selectedAhenkId }
            ?: turkishTheory?.ahenkler?.firstOrNull()
            ?: AhenkProfile(
                id = "bolahenk",
                nameTr = "Bolahenk",
                semitoneOffsetFromWritten = 0,
                commaOffsetFromWritten = 0,
                description = "Varsayılan başlangıç düzeni",
                kontrolEdilmeli = true,
                kontrolNotu = "Ahenk JSON verisi henüz yüklenmedi."
            )

    val selectedDortlu: DortluPattern?
        get() = turkishTheory?.dortluler?.find { it.id == selectedDortluId }

    val readyInstrumentCount: Int
        get() = instrumentStatuses.count { it.hasSamples }

    val showFirstLaunchSampleSetup: Boolean
        get() = !isLoading && settingsLoaded && !settings.sampleSetupDismissed && readyInstrumentCount == 0
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val jsonLoader = TheoryJsonLoader(application.assets)
    private val database = PerdeNotaDatabase.getInstance(application)
    private val progressRepo = ProgressRepository(database.progressDao())
    private val samplesCacheDir = File(application.filesDir, "samples")
    private val samplePackManager = SamplePackManager(samplesCacheDir)
    private val audioEngine = SampleAudioEngine(
        assets = application.assets,
        internalSamplesDir = samplesCacheDir
    )
    private val micMonitor = MicPitchMonitor()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var lastMissingToastTime = 0L
    private var sequenceJob: Job? = null
    private var usulJob: Job? = null
    private var recordingStartMs = 0L
    private val pendingRecordNotes = mutableMapOf<String, Pair<Long, RecordedNoteEvent>>()
    private val packDownloadJobs = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch {
            progressRepo.ensureInitialized()
        }
        viewModelScope.launch {
            progressRepo.userProgress.collect { progress ->
                if (progress != null) {
                    _uiState.update { it.copy(userProgress = progress) }
                }
            }
        }
        viewModelScope.launch {
            progressRepo.lessons.collect { list ->
                _uiState.update { it.copy(lessonProgressMap = list.associateBy { e -> e.lessonId }) }
            }
        }
        viewModelScope.launch {
            progressRepo.weakQuestions.collect { list ->
                _uiState.update { it.copy(weakQuestions = list) }
            }
        }
        viewModelScope.launch {
            progressRepo.savedMelodies.collect { list ->
                _uiState.update { it.copy(savedMelodies = list) }
            }
        }
        viewModelScope.launch {
            progressRepo.gameStats.collect { stats ->
                if (stats != null) {
                    _uiState.update { it.copy(gameStats = stats) }
                }
            }
        }
        viewModelScope.launch {
            progressRepo.unlockedBadges.collect { list ->
                _uiState.update { it.copy(unlockedBadgeIds = list.map { b -> b.badgeId }.toSet()) }
            }
        }
        viewModelScope.launch {
            micMonitor.isListening.collect { listening ->
                _uiState.update { it.copy(isMicListening = listening) }
            }
        }
        viewModelScope.launch {
            micMonitor.errorMessage.collect { err ->
                _uiState.update { it.copy(micError = err) }
            }
        }
        viewModelScope.launch {
            micMonitor.latestEstimate.collect { est ->
                val s = _uiState.value
                val reading = est?.let {
                    TunerEvaluator.evaluate(
                        estimate = it,
                        isTurkishMode = s.tunerTurkishMode,
                        referenceA4Hz = s.settings.referenceA4Hz,
                        ahenk = s.currentAhenk,
                        turkishTheory = s.turkishTheory,
                        toleranceCents = s.tunerToleranceCents.toDouble()
                    )
                }
                _uiState.update { it.copy(tunerReading = reading) }
            }
        }
        viewModelScope.launch {
            settingsRepo.settings.collect { settings ->
                audioEngine.masterVolume = settings.masterVolume
                audioEngine.attackScale = settings.attackScale
                audioEngine.releaseScale = settings.releaseScale
                _uiState.update { it.copy(settings = settings, settingsLoaded = true) }
            }
        }
        loadAssetsAndScanSamples()
    }

    fun loadAssetsAndScanSamples() {
        viewModelScope.launch(Dispatchers.IO) {
            val manifests = runCatching { jsonLoader.loadInstrumentManifests() }.getOrDefault(emptyList())
            val theory = runCatching { jsonLoader.loadTurkishTheory() }.getOrNull()
            val builtTurkishLessons = if (theory != null) TurkishCurriculum.buildLessons(theory) else emptyList()
            val rawManifest = runCatching { jsonLoader.loadSamplesManifestRaw() }.getOrDefault("")
            val readme = runCatching { jsonLoader.loadReadmeGuide() }.getOrDefault("")
            val statuses = audioEngine.scanAndLoadAll(manifests)
            val updatedPackStates = computePackStates(statuses)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    instrumentStatuses = statuses,
                    turkishTheory = theory,
                    turkishLessons = builtTurkishLessons,
                    manifestRawJson = rawManifest,
                    readmeGuideText = readme,
                    activeVoiceCount = audioEngine.getActiveVoiceCount(),
                    loadedPercussionCount = audioEngine.loadedPercussionCount,
                    packStates = updatedPackStates
                )
            }
        }
    }

    private fun computePackStates(statuses: List<InstrumentStatus>): Map<String, PackDownloadState> {
        val internalStats = samplePackManager.scanPackStats()
        val currentMap = _uiState.value.packStates
        val statusById = statuses.associateBy { it.manifest.id }
        return SamplePackCatalog.packs.associate { pack ->
            val id = pack.instrumentId
            val existing = currentMap[id]
            val state = when {
                existing is PackDownloadState.Downloading -> existing
                internalStats.containsKey(id) -> {
                    val st = internalStats.getValue(id)
                    PackDownloadState.Ready(
                        fileCount = st.fileCount,
                        sizeBytes = st.sizeBytes,
                        sourceLabel = st.sourceLabel,
                        licenseLabel = st.licenseLabel,
                        isInternalStorage = true
                    )
                }
                id == "percussion" && audioEngine.loadedPercussionCount > 0 -> {
                    PackDownloadState.Ready(
                        fileCount = audioEngine.loadedPercussionCount,
                        sizeBytes = 0L,
                        sourceLabel = "Uygulama İçi (assets)",
                        licenseLabel = "Paket",
                        isInternalStorage = false
                    )
                }
                statusById[id]?.hasSamples == true -> {
                    PackDownloadState.Ready(
                        fileCount = statusById.getValue(id).loadedSampleCount,
                        sizeBytes = 0L,
                        sourceLabel = "Uygulama İçi (assets)",
                        licenseLabel = "Paket",
                        isInternalStorage = false
                    )
                }
                existing is PackDownloadState.Error -> existing
                else -> PackDownloadState.NotDownloaded
            }
            id to state
        }
    }

    fun dismissFirstLaunchSetup() {
        viewModelScope.launch {
            settingsRepo.setSampleSetupDismissed(true)
        }
    }

    fun downloadSamplePack(instrumentId: String) {
        val pack = SamplePackCatalog.find(instrumentId) ?: return
        if (packDownloadJobs[instrumentId]?.isActive == true) return
        val job = viewModelScope.launch {
            setPackState(instrumentId, PackDownloadState.Downloading(0.02f, "Başlatılıyor…"))
            val result = samplePackManager.downloadPack(pack) { progress, file ->
                setPackState(instrumentId, PackDownloadState.Downloading(progress, file))
            }
            result.onSuccess { stats ->
                setPackState(
                    instrumentId,
                    PackDownloadState.Ready(
                        fileCount = stats.fileCount,
                        sizeBytes = stats.sizeBytes,
                        sourceLabel = stats.sourceLabel,
                        licenseLabel = stats.licenseLabel,
                        isInternalStorage = true
                    )
                )
                loadAssetsAndScanSamples()
                _events.tryEmit(UiEvent.ShowMessage("${pack.titleTr} indirildi ve çevrimdışı kullanıma hazır (${stats.fileCount} WAV)."))
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) {
                    setPackState(instrumentId, PackDownloadState.NotDownloaded)
                } else {
                    val msg = err.message ?: "İndirme başarısız. Bağlantınızı kontrol edin."
                    setPackState(instrumentId, PackDownloadState.Error(msg))
                    _events.tryEmit(UiEvent.ShowMessage("${pack.titleTr}: $msg", isWarning = true))
                }
            }
            packDownloadJobs.remove(instrumentId)
        }
        packDownloadJobs[instrumentId] = job
    }

    fun downloadAllWesternPacks() {
        val westernIds = listOf("piano", "violin", "cello", "guitar")
        westernIds.forEach { id ->
            val st = _uiState.value.packStates[id]
            if (st !is PackDownloadState.Ready && st !is PackDownloadState.Downloading) {
                downloadSamplePack(id)
            }
        }
    }

    fun cancelPackDownload(instrumentId: String) {
        packDownloadJobs[instrumentId]?.cancel()
        packDownloadJobs.remove(instrumentId)
        setPackState(instrumentId, PackDownloadState.NotDownloaded)
        _events.tryEmit(UiEvent.ShowMessage("İndirme iptal edildi."))
    }

    fun deleteDownloadedPack(instrumentId: String) {
        packDownloadJobs[instrumentId]?.cancel()
        packDownloadJobs.remove(instrumentId)
        viewModelScope.launch(Dispatchers.IO) {
            stopAllNotes()
            samplePackManager.deletePack(instrumentId)
            setPackState(instrumentId, PackDownloadState.NotDownloaded)
            loadAssetsAndScanSamples()
            _events.tryEmit(UiEvent.ShowMessage("İndirilen ses paketi cihazdan silindi."))
        }
    }

    fun importLocalSampleUris(instrumentId: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val pack = SamplePackCatalog.find(instrumentId)
        viewModelScope.launch {
            setPackState(instrumentId, PackDownloadState.Downloading(0.1f, "Dosyalar doğrulanıyor…"))
            val result = samplePackManager.importLocalUris(
                instrumentId = instrumentId,
                uris = uris,
                contentResolver = getApplication<Application>().contentResolver
            ) { progress, file ->
                setPackState(instrumentId, PackDownloadState.Downloading(progress, file))
            }
            result.onSuccess { stats ->
                setPackState(
                    instrumentId,
                    PackDownloadState.Ready(
                        fileCount = stats.fileCount,
                        sizeBytes = stats.sizeBytes,
                        sourceLabel = stats.sourceLabel,
                        licenseLabel = stats.licenseLabel,
                        isInternalStorage = true
                    )
                )
                loadAssetsAndScanSamples()
                _events.tryEmit(
                    UiEvent.ShowMessage("${pack?.titleTr ?: instrumentId}: ${stats.fileCount} WAV eklendi ve çevrimdışı hazır.")
                )
            }.onFailure { err ->
                val msg = err.message ?: "Dosya içe aktarılamadı."
                setPackState(instrumentId, PackDownloadState.Error(msg))
                _events.tryEmit(UiEvent.ShowMessage(msg, isWarning = true))
            }
        }
    }

    fun downloadPackFromCustomUrl(instrumentId: String, url: String) {
        val pack = SamplePackCatalog.find(instrumentId)
        val job = viewModelScope.launch {
            setPackState(instrumentId, PackDownloadState.Downloading(0.05f, "Bağlanılıyor…"))
            val result = samplePackManager.downloadFromCustomUrl(instrumentId, url) { progress, file ->
                setPackState(instrumentId, PackDownloadState.Downloading(progress, file))
            }
            result.onSuccess { stats ->
                setPackState(
                    instrumentId,
                    PackDownloadState.Ready(
                        fileCount = stats.fileCount,
                        sizeBytes = stats.sizeBytes,
                        sourceLabel = stats.sourceLabel,
                        licenseLabel = stats.licenseLabel,
                        isInternalStorage = true
                    )
                )
                loadAssetsAndScanSamples()
                _events.tryEmit(
                    UiEvent.ShowMessage("${pack?.titleTr ?: instrumentId}: ${stats.fileCount} WAV bağlantıdan eklendi.")
                )
            }.onFailure { err ->
                val msg = err.message ?: "Bağlantıdan indirilemedi."
                setPackState(instrumentId, PackDownloadState.Error(msg))
                _events.tryEmit(UiEvent.ShowMessage(msg, isWarning = true))
            }
            packDownloadJobs.remove(instrumentId)
        }
        packDownloadJobs[instrumentId] = job
    }

    private fun setPackState(instrumentId: String, state: PackDownloadState) {
        _uiState.update { it.copy(packStates = it.packStates + (instrumentId to state)) }
    }

    fun navigateTo(destination: AppDestination) {
        if (_uiState.value.destination != destination || _uiState.value.openGamesMode || _uiState.value.openWeakReviewMode) {
            stopAllNotes()
            stopMicTuner()
            setUsulPlaying(false)
            stopDrone()
            _uiState.update {
                it.copy(
                    destination = destination,
                    openGamesMode = false,
                    openWeakReviewMode = false
                )
            }
        }
    }

    fun setGamesOpen(open: Boolean) {
        stopAllNotes()
        stopMicTuner()
        _uiState.update { it.copy(openGamesMode = open) }
    }

    fun selectWesternInstrument(id: String) {
        stopAllNotes()
        viewModelScope.launch { settingsRepo.setWesternInstrument(id) }
    }

    fun selectTurkishInstrument(id: String) {
        stopAllNotes()
        viewModelScope.launch { settingsRepo.setTurkishInstrument(id) }
    }

    fun setReferenceA4Hz(hz: Double) {
        viewModelScope.launch { settingsRepo.setReferenceA4Hz(hz) }
    }

    fun setAhenkId(id: String) {
        viewModelScope.launch { settingsRepo.setAhenkId(id) }
    }

    fun setMasterVolume(volume: Float) {
        audioEngine.masterVolume = volume
        viewModelScope.launch { settingsRepo.setMasterVolume(volume) }
    }

    fun setAttackScale(scale: Float) {
        audioEngine.attackScale = scale
        viewModelScope.launch { settingsRepo.setAttackScale(scale) }
    }

    fun setReleaseScale(scale: Float) {
        audioEngine.releaseScale = scale
        viewModelScope.launch { settingsRepo.setReleaseScale(scale) }
    }

    fun setKomaViewMode(mode: KomaViewMode) {
        viewModelScope.launch { settingsRepo.setKomaViewMode(mode) }
    }

    fun shiftWesternOctave(delta: Int) {
        _uiState.update {
            it.copy(westernOctaveStart = (it.westernOctaveStart + delta).coerceIn(2, 5))
        }
    }

    fun selectDortlu(dortluId: String?) {
        _uiState.update { current ->
            val next = if (current.selectedDortluId == dortluId) null else dortluId
            current.copy(selectedDortluId = next)
        }
    }

    fun toggleBesliExtension() {
        _uiState.update { it.copy(showBesliExtension = !it.showBesliExtension) }
    }

    fun onWesternNoteDown(midi: Int) {
        val state = _uiState.value
        val display = MusicMath.westernNoteToDisplay(midi, state.settings.referenceA4Hz)
        val instrumentId = state.settings.selectedWesternInstrument
        val result = audioEngine.noteOn(instrumentId, "w_$midi", display.frequencyHz)

        _uiState.update {
            it.copy(
                activeWesternNotes = it.activeWesternNotes + (midi to display),
                lastWesternNote = display,
                activeVoiceCount = audioEngine.getActiveVoiceCount()
            )
        }
        if (state.isRecordingMelody) {
            val offset = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
            pendingRecordNotes["w_$midi"] = offset to RecordedNoteEvent(
                offsetMs = offset,
                durationMs = 360L,
                labelTr = display.labelTr,
                frequencyHz = display.frequencyHz,
                isTurkish = false,
                pitchKey = midi,
                diatonicStaffStep = display.diatonicStaffStep,
                accidentalSymbol = display.accidentalSymbol
            )
        }
        handlePlayResult(result, MusicSection.WESTERN.id, instrumentId, display)
    }

    fun onWesternNoteUp(midi: Int) {
        audioEngine.noteOff("w_$midi")
        finalizeRecordedNote("w_$midi")
        _uiState.update {
            it.copy(
                activeWesternNotes = it.activeWesternNotes - midi,
                activeVoiceCount = audioEngine.getActiveVoiceCount()
            )
        }
    }

    fun onTurkishPerdeDown(commaFromRast: Int, perde: PerdeDefinition) {
        val state = _uiState.value
        val display = MusicMath.turkishPerdeToDisplay(
            commaFromRast = commaFromRast,
            perde = perde,
            referenceA4Hz = state.settings.referenceA4Hz,
            ahenk = state.currentAhenk
        )
        val instrumentId = state.settings.selectedTurkishInstrument
        val result = audioEngine.noteOn(instrumentId, "t_$commaFromRast", display.frequencyHz)

        _uiState.update {
            it.copy(
                activeTurkishNotes = it.activeTurkishNotes + (commaFromRast to display),
                lastTurkishNote = display,
                activeVoiceCount = audioEngine.getActiveVoiceCount()
            )
        }
        if (state.isRecordingMelody) {
            val offset = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
            pendingRecordNotes["t_$commaFromRast"] = offset to RecordedNoteEvent(
                offsetMs = offset,
                durationMs = 420L,
                labelTr = display.labelTr,
                frequencyHz = display.frequencyHz,
                isTurkish = true,
                pitchKey = commaFromRast,
                diatonicStaffStep = display.diatonicStaffStep,
                accidentalSymbol = display.accidentalSymbol
            )
        }
        handlePlayResult(result, MusicSection.TURKISH.id, instrumentId, display)
    }

    fun onTurkishPerdeUp(commaFromRast: Int) {
        audioEngine.noteOff("t_$commaFromRast")
        finalizeRecordedNote("t_$commaFromRast")
        _uiState.update {
            it.copy(
                activeTurkishNotes = it.activeTurkishNotes - commaFromRast,
                activeVoiceCount = audioEngine.getActiveVoiceCount()
            )
        }
    }

    fun testInstrument(instrumentId: String) {
        val state = _uiState.value
        val hz = state.settings.referenceA4Hz
        val result = audioEngine.noteOn(instrumentId, "test_$instrumentId", hz)
        when (result) {
            is PlayResult.Playing -> {
                _events.tryEmit(
                    UiEvent.ShowMessage("Çalınıyor: ${result.usedSampleFile} (${String.format("%.1f", hz)} Hz)")
                )
                viewModelScope.launch {
                    kotlinx.coroutines.delay(900)
                    audioEngine.noteOff("test_$instrumentId")
                }
            }
            is PlayResult.MissingSamples -> {
                _events.tryEmit(
                    UiEvent.ShowMessage(
                        "${result.instrumentNameTr}: assets/samples/${result.instrumentId}/ içinde WAV örneği bulunamadı.",
                        isWarning = true
                    )
                )
            }
            is PlayResult.UnsupportedFormat -> {
                _events.tryEmit(
                    UiEvent.ShowMessage("${result.file}: ${result.reason}", isWarning = true)
                )
            }
        }
    }

    fun openWesternLesson(lessonId: String?) {
        stopAllNotes()
        _uiState.update { it.copy(openWesternLessonId = lessonId) }
    }

    /**
     * Plays a sequence of chords/notes through the real-sample engine,
     * animating Staff + Instrument Visualizer + Piano simultaneously.
     * If samples are missing, still animates visually and notifies honestly (no fake tones).
     */
    fun playWesternSteps(stepsMidi: List<List<Int>>, stepDelayMs: Long = 520L) {
        if (stepsMidi.isEmpty()) return
        sequenceJob?.cancel()
        audioEngine.stopAll()

        sequenceJob = viewModelScope.launch {
            _uiState.update { it.copy(isPlayingSequence = true) }
            var notifiedMissing = false
            try {
                for (chord in stepsMidi) {
                    val state = _uiState.value
                    val instrumentId = state.settings.selectedWesternInstrument
                    val refHz = state.settings.referenceA4Hz
                    val activeMap = linkedMapOf<Int, ActiveNoteDisplay>()

                    chord.forEach { midi ->
                        val display = MusicMath.westernNoteToDisplay(midi, refHz)
                        activeMap[midi] = display
                        val res = audioEngine.noteOn(instrumentId, "seq_$midi", display.frequencyHz)
                        if (res is PlayResult.MissingSamples && !notifiedMissing) {
                            notifiedMissing = true
                            val now = System.currentTimeMillis()
                            if (now - lastMissingToastTime > 2800L) {
                                lastMissingToastTime = now
                                _events.tryEmit(
                                    UiEvent.ShowMessage(
                                        "${res.instrumentNameTr} örneği eksik — görsel olarak gösteriliyor (sentetik ses yok).",
                                        isWarning = true
                                    )
                                )
                            }
                        }
                    }

                    _uiState.update {
                        it.copy(
                            activeWesternNotes = activeMap,
                            lastWesternNote = activeMap.values.firstOrNull(),
                            activeVoiceCount = audioEngine.getActiveVoiceCount()
                        )
                    }

                    delay(stepDelayMs.coerceAtLeast(180L))

                    chord.forEach { midi -> audioEngine.noteOff("seq_$midi") }
                    delay(45L)
                }
            } finally {
                _uiState.update {
                    it.copy(
                        isPlayingSequence = false,
                        activeWesternNotes = emptyMap(),
                        activeVoiceCount = audioEngine.getActiveVoiceCount()
                    )
                }
            }
        }
    }

    fun openTurkishLesson(lessonId: String?) {
        stopAllNotes()
        _uiState.update { it.copy(openTurkishLessonId = lessonId) }
    }

    fun setWeakReviewOpen(open: Boolean) {
        stopAllNotes()
        _uiState.update { it.copy(openWeakReviewMode = open) }
    }

    fun previewTurkishComma(comma: Int, durationMs: Long = 620L) {
        val state = _uiState.value
        val theory = state.turkishTheory ?: return
        val perde = theory.findPerde(comma)
        val display = MusicMath.turkishPerdeToDisplay(
            commaFromRast = comma,
            perde = perde,
            referenceA4Hz = state.settings.referenceA4Hz,
            ahenk = state.currentAhenk
        )
        sequenceJob?.cancel()
        audioEngine.stopAll()

        sequenceJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeTurkishNotes = mapOf(comma to display),
                    lastTurkishNote = display,
                    activeVoiceCount = audioEngine.getActiveVoiceCount()
                )
            }
            val res = audioEngine.noteOn(state.settings.selectedTurkishInstrument, "t_prev_$comma", display.frequencyHz)
            if (res is PlayResult.MissingSamples) {
                notifyMissingOnce(res.instrumentNameTr)
            }
            delay(durationMs.coerceAtLeast(180L))
            audioEngine.noteOff("t_prev_$comma")
            _uiState.update {
                it.copy(
                    activeTurkishNotes = emptyMap(),
                    activeVoiceCount = audioEngine.getActiveVoiceCount()
                )
            }
        }
    }

    fun playTurkishCommas(commas: List<Int>, stepDelayMs: Long = 460L) {
        if (commas.isEmpty()) return
        val theory = _uiState.value.turkishTheory ?: return
        sequenceJob?.cancel()
        audioEngine.stopAll()

        sequenceJob = viewModelScope.launch {
            _uiState.update { it.copy(isPlayingSequence = true) }
            var notifiedMissing = false
            try {
                for (comma in commas) {
                    val state = _uiState.value
                    val perde = theory.findPerde(comma)
                    val display = MusicMath.turkishPerdeToDisplay(
                        commaFromRast = comma,
                        perde = perde,
                        referenceA4Hz = state.settings.referenceA4Hz,
                        ahenk = state.currentAhenk
                    )
                    val res = audioEngine.noteOn(
                        state.settings.selectedTurkishInstrument,
                        "t_seq_$comma",
                        display.frequencyHz
                    )
                    if (res is PlayResult.MissingSamples && !notifiedMissing) {
                        notifiedMissing = true
                        notifyMissingOnce(res.instrumentNameTr)
                    }
                    _uiState.update {
                        it.copy(
                            activeTurkishNotes = mapOf(comma to display),
                            lastTurkishNote = display,
                            activeVoiceCount = audioEngine.getActiveVoiceCount()
                        )
                    }
                    delay(stepDelayMs.coerceAtLeast(180L))
                    audioEngine.noteOff("t_seq_$comma")
                    delay(35L)
                }
            } finally {
                _uiState.update {
                    it.copy(
                        isPlayingSequence = false,
                        activeTurkishNotes = emptyMap(),
                        activeVoiceCount = audioEngine.getActiveVoiceCount()
                    )
                }
            }
        }
    }

    fun playComparisonTone(useTurkishInstrument: Boolean, targetHz: Double, label: String) {
        val state = _uiState.value
        val instrumentId = if (useTurkishInstrument) {
            state.settings.selectedTurkishInstrument
        } else {
            state.settings.selectedWesternInstrument
        }
        sequenceJob?.cancel()
        audioEngine.stopAll()

        sequenceJob = viewModelScope.launch {
            val res = audioEngine.noteOn(instrumentId, "cmp_tone", targetHz)
            when (res) {
                is PlayResult.MissingSamples -> notifyMissingOnce(res.instrumentNameTr)
                is PlayResult.Playing -> {
                    _events.tryEmit(
                        UiEvent.ShowMessage("$label: ${String.format("%.2f", targetHz)} Hz (${res.usedSampleFile})")
                    )
                }
                is PlayResult.UnsupportedFormat -> Unit
            }
            delay(850L)
            audioEngine.noteOff("cmp_tone")
        }
    }

    private fun notifyMissingOnce(instrumentNameTr: String) {
        val now = System.currentTimeMillis()
        if (now - lastMissingToastTime > 2800L) {
            lastMissingToastTime = now
            _events.tryEmit(
                UiEvent.ShowMessage(
                    "$instrumentNameTr örneği eksik — görsel olarak gösteriliyor (sentetik ses yok).",
                    isWarning = true
                )
            )
        }
    }

    fun completeWesternLesson(lessonId: String, scorePercent: Int, xpReward: Int) {
        completeLessonInternal(lessonId, MusicSection.WESTERN.id, scorePercent, xpReward)
    }

    fun completeTurkishLesson(lessonId: String, scorePercent: Int, xpReward: Int) {
        completeLessonInternal(lessonId, MusicSection.TURKISH.id, scorePercent, xpReward)
    }

    private fun completeLessonInternal(lessonId: String, section: String, scorePercent: Int, xpReward: Int) {
        val current = _uiState.value
        val existingBest = current.lessonProgressMap[lessonId]?.bestScore
        viewModelScope.launch(Dispatchers.IO) {
            progressRepo.completeLesson(
                lessonId = lessonId,
                section = section,
                scorePercent = scorePercent,
                xpReward = xpReward,
                existingBestScore = existingBest,
                current = current.userProgress
            )
            val gainedText = if (existingBest == null) "+${xpReward + if (scorePercent == 100) 10 else 0} XP" else "+5 XP (tekrar)"
            _events.tryEmit(UiEvent.ShowMessage("Ders tamamlandı! Skor: %$scorePercent · $gainedText"))
        }
    }

    fun recordWrongQuestion(
        questionId: String,
        section: String,
        topicLabel: String,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanationText: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            progressRepo.recordWrongQuestion(
                questionId = questionId,
                section = section,
                topicLabel = topicLabel,
                questionText = questionText,
                options = options,
                correctIndex = correctIndex,
                explanationText = explanationText
            )
        }
    }

    fun resolveWeakQuestion(questionId: String, answeredCorrectly: Boolean) {
        val current = _uiState.value.userProgress
        viewModelScope.launch(Dispatchers.IO) {
            progressRepo.resolveWeakQuestion(questionId, answeredCorrectly)
            if (answeredCorrectly) {
                progressRepo.awardXp(8, current)
            }
        }
    }

    fun awardQuizXp(points: Int) {
        val current = _uiState.value.userProgress
        viewModelScope.launch(Dispatchers.IO) {
            progressRepo.awardXp(points, current)
        }
    }

    // ---- Stage 4: Tuner, Usul/Metronome, Drone, Melody Recorder ----

    fun startMicTuner() {
        micMonitor.start()
    }

    fun stopMicTuner() {
        micMonitor.stop()
        _uiState.update { it.copy(tunerReading = null, isMicListening = false) }
    }

    fun setTunerTurkishMode(turkish: Boolean) {
        _uiState.update { it.copy(tunerTurkishMode = turkish) }
    }

    fun setTunerToleranceCents(cents: Float) {
        _uiState.update { it.copy(tunerToleranceCents = cents.coerceIn(2f, 25f)) }
    }

    fun selectUsulPattern(patternId: String) {
        val pattern = RhythmLibrary.patterns.find { it.id == patternId } ?: return
        _uiState.update {
            it.copy(
                usulPatternId = pattern.id,
                usulBpm = pattern.defaultBpm,
                usulActiveBeatIndex = -1
            )
        }
        if (_uiState.value.isUsulPlaying) {
            startUsulLoop()
        }
    }

    fun setUsulBpm(bpm: Int) {
        _uiState.update { it.copy(usulBpm = bpm.coerceIn(40, 208)) }
    }

    fun setUsulHapticEnabled(enabled: Boolean) {
        _uiState.update { it.copy(usulHapticEnabled = enabled) }
    }

    fun setUsulPlaying(playing: Boolean) {
        if (playing) {
            _uiState.update { it.copy(isUsulPlaying = true) }
            startUsulLoop()
        } else {
            usulJob?.cancel()
            usulJob = null
            _uiState.update { it.copy(isUsulPlaying = false, usulActiveBeatIndex = -1) }
        }
    }

    private fun startUsulLoop() {
        usulJob?.cancel()
        usulJob = viewModelScope.launch {
            var idx = 0
            while (_uiState.value.isUsulPlaying) {
                val state = _uiState.value
                val pattern = RhythmLibrary.patterns.find { it.id == state.usulPatternId }
                    ?: RhythmLibrary.patterns.first()
                val safeIdx = idx % pattern.beats.size
                val beat = pattern.beats[safeIdx]
                _uiState.update { it.copy(usulActiveBeatIndex = safeIdx) }
                audioEngine.playPercussion(beat.stroke.id, beat.stroke.isStrong)
                val unitMs = RhythmLibrary.unitDurationMs(pattern, state.usulBpm)
                delay(unitMs * beat.units)
                idx = (safeIdx + 1) % pattern.beats.size
            }
        }
    }

    fun setDroneTurkishMode(turkish: Boolean) {
        val defaultOption = if (turkish) turkishDroneOptions.first() else westernDroneOptions.first()
        val defaultInst = if (turkish) "ney" else "cello"
        _uiState.update {
            it.copy(
                droneTurkishMode = turkish,
                dronePitchId = defaultOption.id,
                droneInstrumentId = defaultInst
            )
        }
        if (_uiState.value.isDroneActive) {
            playDroneVoices(defaultOption)
        }
    }

    fun selectDroneInstrument(instrumentId: String) {
        _uiState.update { it.copy(droneInstrumentId = instrumentId) }
        if (_uiState.value.isDroneActive) {
            currentDroneOption()?.let(::playDroneVoices)
        }
    }

    fun selectDronePitch(option: DronePitchOption) {
        _uiState.update { it.copy(dronePitchId = option.id) }
        if (_uiState.value.isDroneActive) {
            playDroneVoices(option)
        }
    }

    fun toggleDroneFifth(enabled: Boolean) {
        _uiState.update { it.copy(droneAddFifth = enabled) }
        if (_uiState.value.isDroneActive) {
            currentDroneOption()?.let(::playDroneVoices)
        }
    }

    fun toggleDroneActive(option: DronePitchOption) {
        if (_uiState.value.isDroneActive) {
            stopDrone()
        } else {
            _uiState.update { it.copy(dronePitchId = option.id, isDroneActive = true) }
            playDroneVoices(option)
        }
    }

    private fun currentDroneOption(): DronePitchOption? {
        val s = _uiState.value
        val pool = if (s.droneTurkishMode) turkishDroneOptions else westernDroneOptions
        return pool.find { it.id == s.dronePitchId } ?: pool.firstOrNull()
    }

    private fun playDroneVoices(option: DronePitchOption) {
        val s = _uiState.value
        audioEngine.noteOff("drone_root")
        audioEngine.noteOff("drone_fifth")
        val rootHz = if (option.isTurkish) {
            MusicMath.turkishCommaToHz(option.pitchKey, s.settings.referenceA4Hz, s.currentAhenk.commaOffsetFromWritten)
        } else {
            MusicMath.midiToHz(option.pitchKey, s.settings.referenceA4Hz)
        }
        val res = audioEngine.noteOn(s.droneInstrumentId, "drone_root", rootHz, velocity = 0.72f)
        if (res is PlayResult.MissingSamples) {
            notifyMissingOnce(res.instrumentNameTr)
        }
        if (s.droneAddFifth) {
            val fifthHz = if (option.isTurkish) {
                MusicMath.turkishCommaToHz(option.pitchKey + 31, s.settings.referenceA4Hz, s.currentAhenk.commaOffsetFromWritten)
            } else {
                MusicMath.midiToHz(option.pitchKey + 7, s.settings.referenceA4Hz)
            }
            audioEngine.noteOn(s.droneInstrumentId, "drone_fifth", fifthHz, velocity = 0.45f)
        }
        _uiState.update { it.copy(isDroneActive = true, activeVoiceCount = audioEngine.getActiveVoiceCount()) }
    }

    fun stopDrone() {
        audioEngine.noteOff("drone_root")
        audioEngine.noteOff("drone_fifth")
        _uiState.update { it.copy(isDroneActive = false, activeVoiceCount = audioEngine.getActiveVoiceCount()) }
    }

    fun startMelodyRecording(isTurkish: Boolean) {
        stopAllNotes()
        recordingStartMs = System.currentTimeMillis()
        pendingRecordNotes.clear()
        _uiState.update {
            it.copy(
                isRecordingMelody = true,
                recorderDraftEvents = emptyList()
            )
        }
    }

    fun stopMelodyRecording() {
        pendingRecordNotes.keys.toList().forEach(::finalizeRecordedNote)
        _uiState.update { it.copy(isRecordingMelody = false) }
    }

    private fun finalizeRecordedNote(key: String) {
        val entry = pendingRecordNotes.remove(key) ?: return
        val nowOffset = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(entry.first)
        val dur = (nowOffset - entry.first).coerceIn(140L, 4000L)
        val completed = entry.second.copy(durationMs = dur)
        _uiState.update {
            it.copy(recorderDraftEvents = (it.recorderDraftEvents + completed).sortedBy { e -> e.offsetMs })
        }
    }

    fun clearMelodyDraft() {
        pendingRecordNotes.clear()
        _uiState.update { it.copy(recorderDraftEvents = emptyList(), isRecordingMelody = false) }
    }

    fun saveMelodyDraft(title: String, isTurkish: Boolean) {
        val s = _uiState.value
        val events = s.recorderDraftEvents
        if (events.isEmpty()) return
        val normalizedStart = events.first().offsetMs
        val normalized = events.map { it.copy(offsetMs = it.offsetMs - normalizedStart) }
        val durationMs = normalized.maxOf { it.offsetMs + it.durationMs }.coerceAtLeast(250L)
        val json = MelodyCodec.encode(normalized)
        val instId = if (isTurkish) s.settings.selectedTurkishInstrument else s.settings.selectedWesternInstrument
        val sec = if (isTurkish) MusicSection.TURKISH.id else MusicSection.WESTERN.id
        viewModelScope.launch(Dispatchers.IO) {
            progressRepo.saveMelody(
                title = title,
                section = sec,
                instrumentId = instId,
                durationMs = durationMs,
                noteCount = normalized.size,
                eventsJson = json
            )
            _events.tryEmit(UiEvent.ShowMessage("Ezgi cihazdaki Room veritabanına kaydedildi."))
        }
        _uiState.update { it.copy(recorderDraftEvents = emptyList()) }
    }

    fun playMelodyDraft(speed: Float) {
        val events = _uiState.value.recorderDraftEvents
        if (events.isEmpty()) return
        val base = events.first().offsetMs
        playRecordedEvents(
            events.map { it.copy(offsetMs = it.offsetMs - base) },
            speed,
            null
        )
    }

    fun playSavedMelody(melody: SavedMelodyEntity, speed: Float) {
        val events = MelodyCodec.decode(melody.eventsJson)
        if (events.isEmpty()) return
        playRecordedEvents(events, speed, melody.instrumentId)
    }

    private fun playRecordedEvents(events: List<RecordedNoteEvent>, speed: Float, overrideInstrumentId: String?) {
        sequenceJob?.cancel()
        audioEngine.stopAll()
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)

        sequenceJob = viewModelScope.launch {
            _uiState.update { it.copy(isPlayingSequence = true) }
            var notifiedMissing = false
            try {
                var prevOffset = 0L
                for (ev in events.sortedBy { it.offsetMs }) {
                    val waitMs = ((ev.offsetMs - prevOffset).coerceAtLeast(0L) / safeSpeed).toLong()
                    if (waitMs > 0) delay(waitMs)
                    prevOffset = ev.offsetMs

                    val s = _uiState.value
                    val instId = overrideInstrumentId
                        ?: if (ev.isTurkish) s.settings.selectedTurkishInstrument else s.settings.selectedWesternInstrument
                    val res = audioEngine.noteOn(instId, "rec_${ev.pitchKey}", ev.frequencyHz)
                    if (res is PlayResult.MissingSamples && !notifiedMissing) {
                        notifiedMissing = true
                        notifyMissingOnce(res.instrumentNameTr)
                    }

                    val disp = ActiveNoteDisplay(
                        id = "rec_${ev.pitchKey}",
                        labelTr = ev.labelTr,
                        subtitle = if (ev.isTurkish) "Koma ${ev.pitchKey}" else "MIDI ${ev.pitchKey}",
                        frequencyHz = ev.frequencyHz,
                        midiLikePitch = ev.pitchKey.toDouble(),
                        diatonicStaffStep = ev.diatonicStaffStep,
                        accidentalSymbol = ev.accidentalSymbol,
                        isTurkish = ev.isTurkish,
                        commaIndexInOctave = if (ev.isTurkish) ((ev.pitchKey % 53) + 53) % 53 else null
                    )
                    _uiState.update {
                        if (ev.isTurkish) {
                            it.copy(activeTurkishNotes = mapOf(ev.pitchKey to disp), lastTurkishNote = disp)
                        } else {
                            it.copy(activeWesternNotes = mapOf(ev.pitchKey to disp), lastWesternNote = disp)
                        }
                    }

                    val playDur = (ev.durationMs / safeSpeed).toLong().coerceIn(120L, 2500L)
                    delay(playDur)
                    audioEngine.noteOff("rec_${ev.pitchKey}")
                }
            } finally {
                _uiState.update {
                    it.copy(
                        isPlayingSequence = false,
                        activeWesternNotes = emptyMap(),
                        activeTurkishNotes = emptyMap(),
                        activeVoiceCount = audioEngine.getActiveVoiceCount()
                    )
                }
            }
        }
    }

    fun deleteSavedMelody(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            progressRepo.deleteMelody(id)
        }
    }

    // ---- Stage 5: Games, Daily Challenge & Badges ----

    fun playEarQuestion(q: EarQuestion) {
        if (q.isTurkish) {
            playTurkishCommas(q.turkishCommas, 460L)
        } else {
            playWesternSteps(q.westernStepsMidi, 480L)
        }
    }

    fun playSingTarget(target: SingTarget) {
        if (target.isTurkish) {
            previewTurkishComma(target.pitchKey, 900L)
        } else {
            playWesternSteps(listOf(listOf(target.pitchKey)), 900L)
        }
    }

    fun onEarQuestionAnswered(correct: Boolean, q: EarQuestion) {
        val s = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            val updated = progressRepo.recordEarResult(correct, s.gameStats)
            if (correct) {
                progressRepo.awardXp(10, s.userProgress)
            } else {
                progressRepo.recordWrongQuestion(
                    questionId = q.id,
                    section = if (q.isTurkish) MusicSection.TURKISH.id else MusicSection.WESTERN.id,
                    topicLabel = "Kulak: ${q.category.labelTr}",
                    questionText = q.promptTr,
                    options = q.options,
                    correctIndex = q.correctIndex,
                    explanationText = q.explanationTr
                )
            }
            checkAndUnlockBadges(s.userProgress, s.lessonProgressMap.values.toList(), updated)
        }
    }

    fun onCompleteDailyChallenge(dateKey: String, scorePercent: Int) {
        val s = _uiState.value
        val alreadyToday = s.gameStats.lastDailyDate == dateKey
        viewModelScope.launch(Dispatchers.IO) {
            val updated = progressRepo.recordDailyComplete(dateKey, s.gameStats)
            if (!alreadyToday) {
                progressRepo.awardXp(50, s.userProgress)
                _events.tryEmit(UiEvent.ShowMessage("Günlük görev tamamlandı! Skor: %$scorePercent · +50 XP"))
            } else {
                _events.tryEmit(UiEvent.ShowMessage("Günlük tekrar tamamlandı! Skor: %$scorePercent"))
            }
            checkAndUnlockBadges(s.userProgress, s.lessonProgressMap.values.toList(), updated)
        }
    }

    fun onEchoWin() {
        val s = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            val updated = progressRepo.recordEchoWin(s.gameStats)
            progressRepo.awardXp(20, s.userProgress)
            _events.tryEmit(UiEvent.ShowMessage("Harika yankı! +20 XP"))
            checkAndUnlockBadges(s.userProgress, s.lessonProgressMap.values.toList(), updated)
        }
    }

    fun onSingWin() {
        val s = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            val updated = progressRepo.recordSingWin(s.gameStats)
            progressRepo.awardXp(25, s.userProgress)
            _events.tryEmit(UiEvent.ShowMessage("Hedef ses tutturuldu! +25 XP"))
            checkAndUnlockBadges(s.userProgress, s.lessonProgressMap.values.toList(), updated)
        }
    }

    private suspend fun checkAndUnlockBadges(
        user: UserProgressEntity,
        lessons: List<LessonProgressEntity>,
        stats: GameStatsEntity
    ) {
        val currentIds = _uiState.value.unlockedBadgeIds
        BadgeCatalog.badges.forEach { badge ->
            if (badge.id !in currentIds && badge.isUnlocked(user, lessons, stats)) {
                progressRepo.unlockBadge(badge.id)
                _events.tryEmit(UiEvent.ShowMessage("Yeni rozet açıldı: ${badge.titleTr}!"))
            }
        }
    }

    fun stopAllNotes() {
        sequenceJob?.cancel()
        sequenceJob = null
        audioEngine.stopAll()
        _uiState.update {
            it.copy(
                activeWesternNotes = emptyMap(),
                activeTurkishNotes = emptyMap(),
                isPlayingSequence = false,
                isDroneActive = false,
                activeVoiceCount = audioEngine.getActiveVoiceCount()
            )
        }
    }

    private fun handlePlayResult(
        result: PlayResult,
        section: String,
        instrumentId: String,
        display: ActiveNoteDisplay
    ) {
        when (result) {
            is PlayResult.Playing -> {
                _uiState.update {
                    it.copy(
                        lastSampleFeedback = "${result.usedSampleFile} → ${String.format("%.1f", result.targetHz)} Hz",
                        lastMissingInstrumentId = null
                    )
                }
                viewModelScope.launch(Dispatchers.IO) {
                    progressRepo.recordNotePlayed(
                        section = section,
                        instrumentId = instrumentId,
                        noteLabel = display.labelTr,
                        frequencyHz = display.frequencyHz,
                        current = _uiState.value.userProgress
                    )
                }
            }
            is PlayResult.MissingSamples -> {
                _uiState.update {
                    it.copy(
                        lastSampleFeedback = "Örnek eksik: assets/samples/${result.instrumentId}/ (sentetik ses çalınmadı)",
                        lastMissingInstrumentId = result.instrumentId
                    )
                }
                val now = System.currentTimeMillis()
                if (now - lastMissingToastTime > 2800L) {
                    lastMissingToastTime = now
                    _events.tryEmit(
                        UiEvent.ShowMessage(
                            "${result.instrumentNameTr} örneği eksik — assets/samples/${result.instrumentId}/ klasörüne WAV ekleyin.",
                            isWarning = true
                        )
                    )
                }
            }
            is PlayResult.UnsupportedFormat -> {
                _uiState.update {
                    it.copy(lastSampleFeedback = "${result.file}: ${result.reason}")
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        micMonitor.stop()
        usulJob?.cancel()
        audioEngine.release()
    }
}
