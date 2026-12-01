package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CloudRenderService
import com.example.data.CompletedRender
import com.example.data.RenderRecord
import com.example.data.RenderRepository
import com.example.model.AspectRatioOption
import com.example.model.LightingPreset
import com.example.model.MaterialPreset
import com.example.model.RenderModelTier
import com.example.model.RenderStyle
import com.example.model.ResolutionOption
import com.example.model.SampleScene
import com.example.model.SampleScenes
import com.example.model.SceneAnalysisResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "RenderStudioViewModel"

enum class StudioTab {
    STUDIO,
    GALLERY
}

sealed interface RenderPipelineState {
    data object Idle : RenderPipelineState
    data class Rendering(val elapsedSeconds: Int, val stageLabel: String) : RenderPipelineState
    data class Success(val result: CompletedRender) : RenderPipelineState
    data class Error(val message: String) : RenderPipelineState
}

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data object Analyzing : AnalysisUiState
    data class Done(val analysis: SceneAnalysisResult) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

sealed interface StudioUiEvent {
    data class ShowMessage(val text: String) : StudioUiEvent
    data class ShareImage(val uri: Uri) : StudioUiEvent
}

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.STUDIO,
    val baseBitmap: Bitmap? = null,
    val baseSourceLabel: String = "",
    val activeSampleId: String? = null,
    val selectedStyle: RenderStyle = RenderStyle.STUDIO_PHOTOREAL,
    val selectedLighting: LightingPreset = LightingPreset.GOLDEN_HOUR,
    val selectedMaterial: MaterialPreset = MaterialPreset.AUTO_FROM_SCENE,
    val selectedModelTier: RenderModelTier = RenderModelTier.EFFICIENT,
    val selectedAspectRatio: AspectRatioOption = AspectRatioOption.LANDSCAPE_4_3,
    val selectedResolution: ResolutionOption = ResolutionOption.RES_1K,
    val customPrompt: String = "",
    val pipelineState: RenderPipelineState = RenderPipelineState.Idle,
    val analysisState: AnalysisUiState = AnalysisUiState.Idle,
    val inspectingRender: CompletedRender? = null,
    val isExporting: Boolean = false
)

class RenderStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val cloudRenderService = CloudRenderService()
    private val repository = RenderRepository(
        context = application.applicationContext,
        cloudRenderService = cloudRenderService
    )

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val renderHistory: StateFlow<List<RenderRecord>> = repository.renderHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    private val _events = MutableSharedFlow<StudioUiEvent>()
    val events: SharedFlow<StudioUiEvent> = _events.asSharedFlow()

    private var activeRenderJob: Job? = null

    init {
        // Load first sample scene on startup so the studio viewport is immediately rich & testable
        selectSampleScene(SampleScenes.items.first())
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun onUserImageSelected(uri: Uri) {
        viewModelScope.launch {
            try {
                val bitmap = repository.loadBitmapFromUri(uri)
                val inferredRatio = inferClosestAspectRatio(bitmap.width, bitmap.height)
                _uiState.update {
                    it.copy(
                        baseBitmap = bitmap,
                        baseSourceLabel = "Gambar Unggahan (${bitmap.width}×${bitmap.height})",
                        activeSampleId = null,
                        selectedAspectRatio = inferredRatio,
                        pipelineState = RenderPipelineState.Idle,
                        analysisState = AnalysisUiState.Idle
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load picked image", e)
                _events.emit(
                    StudioUiEvent.ShowMessage(
                        e.localizedMessage ?: "Gagal memuat gambar dari galeri."
                    )
                )
            }
        }
    }

    fun selectSampleScene(sample: SampleScene) {
        viewModelScope.launch {
            try {
                val bitmap = repository.loadBitmapFromDrawable(sample.drawableRes)
                _uiState.update {
                    it.copy(
                        baseBitmap = bitmap,
                        baseSourceLabel = sample.title,
                        activeSampleId = sample.id,
                        selectedStyle = sample.suggestedStyle,
                        selectedLighting = sample.suggestedLighting,
                        selectedMaterial = sample.suggestedMaterial,
                        selectedAspectRatio = sample.suggestedAspectRatio,
                        pipelineState = RenderPipelineState.Idle,
                        analysisState = AnalysisUiState.Idle
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load sample scene", e)
                _events.emit(StudioUiEvent.ShowMessage("Gagal memuat model contoh."))
            }
        }
    }

    fun updateStyle(style: RenderStyle) {
        _uiState.update { it.copy(selectedStyle = style) }
    }

    fun updateLighting(lighting: LightingPreset) {
        _uiState.update { it.copy(selectedLighting = lighting) }
    }

    fun updateMaterial(material: MaterialPreset) {
        _uiState.update { it.copy(selectedMaterial = material) }
    }

    fun updateModelTier(tier: RenderModelTier) {
        _uiState.update { it.copy(selectedModelTier = tier) }
    }

    fun updateAspectRatio(ratio: AspectRatioOption) {
        _uiState.update { it.copy(selectedAspectRatio = ratio) }
    }

    fun updateResolution(resolution: ResolutionOption) {
        _uiState.update { it.copy(selectedResolution = resolution) }
    }

    fun updateCustomPrompt(prompt: String) {
        _uiState.update { it.copy(customPrompt = prompt) }
    }

    fun analyzeCurrentBaseImage() {
        val bitmap = _uiState.value.baseBitmap ?: return
        if (_uiState.value.analysisState is AnalysisUiState.Analyzing) return

        viewModelScope.launch {
            _uiState.update { it.copy(analysisState = AnalysisUiState.Analyzing) }
            try {
                val analysis = repository.analyzeScene(bitmap)
                val matchedStyle = RenderStyle.entries.find { it.id == analysis.recommendedStyleId }
                val matchedLighting = LightingPreset.entries.find { it.id == analysis.recommendedLightingId }
                val matchedMaterial = MaterialPreset.entries.find { it.id == analysis.recommendedMaterialId }

                _uiState.update { state ->
                    state.copy(
                        selectedStyle = matchedStyle ?: state.selectedStyle,
                        selectedLighting = matchedLighting ?: state.selectedLighting,
                        selectedMaterial = matchedMaterial ?: state.selectedMaterial,
                        customPrompt = if (analysis.recommendedPrompt.isNotBlank()) {
                            analysis.recommendedPrompt
                        } else {
                            state.customPrompt
                        },
                        analysisState = AnalysisUiState.Done(analysis)
                    )
                }
                _events.emit(
                    StudioUiEvent.ShowMessage(
                        "AI mendeteksi: ${analysis.detectedSubject}. Pengaturan disesuaikan."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene analysis failed", e)
                val msg = e.localizedMessage ?: "Gagal menganalisis gambar dasar."
                _uiState.update { it.copy(analysisState = AnalysisUiState.Error(msg)) }
                _events.emit(StudioUiEvent.ShowMessage(msg))
            }
        }
    }

    fun startPhotorealisticRender() {
        val state = _uiState.value
        val bitmap = state.baseBitmap
        if (bitmap == null) {
            viewModelScope.launch {
                _events.emit(StudioUiEvent.ShowMessage("Unggah atau pilih gambar dasar 3D terlebih dahulu."))
            }
            return
        }

        activeRenderJob?.cancel()
        activeRenderJob = viewModelScope.launch {
            val tickerJob = launch {
                var seconds = 0
                while (isActive) {
                    val stage = when {
                        seconds < 4 -> "Mengoptimalkan geometri & unggah terenkripsi…"
                        seconds < 14 -> "Memproses pencahayaan global & ray-tracing cloud…"
                        seconds < 28 -> "Mensintesis tekstur PBR & refleksi fotorealistis…"
                        else -> "Menyelesaikan detail mikro & komposisi akhir…"
                    }
                    _uiState.update {
                        it.copy(pipelineState = RenderPipelineState.Rendering(seconds, stage))
                    }
                    delay(1_000L)
                    seconds++
                }
            }

            try {
                val bundle = cloudRenderService.buildRenderPrompt(
                    style = state.selectedStyle,
                    lighting = state.selectedLighting,
                    material = state.selectedMaterial,
                    modelTier = state.selectedModelTier,
                    aspectRatio = state.selectedAspectRatio,
                    resolution = state.selectedResolution,
                    customPrompt = state.customPrompt
                )

                val completed = repository.renderAndSave(
                    baseBitmap = bitmap,
                    sourceLabel = state.baseSourceLabel.ifBlank { "Gambar Dasar 3D" },
                    bundle = bundle
                )
                tickerJob.cancel()
                _uiState.update {
                    it.copy(pipelineState = RenderPipelineState.Success(completed))
                }
                _events.emit(StudioUiEvent.ShowMessage("Render fotorealistis selesai & tersimpan ke Galeri."))
            } catch (e: CancellationException) {
                tickerJob.cancel()
                throw e
            } catch (e: Exception) {
                tickerJob.cancel()
                Log.e(TAG, "Render failed", e)
                _uiState.update {
                    it.copy(
                        pipelineState = RenderPipelineState.Error(
                            e.localizedMessage ?: "Terjadi kesalahan saat rendering cloud."
                        )
                    )
                }
            }
        }
    }

    fun cancelActiveRender() {
        activeRenderJob?.cancel()
        activeRenderJob = null
        _uiState.update { it.copy(pipelineState = RenderPipelineState.Idle) }
    }

    fun resetToBasePreview() {
        _uiState.update { it.copy(pipelineState = RenderPipelineState.Idle) }
    }

    fun openRenderInspector(completed: CompletedRender) {
        _uiState.update { it.copy(inspectingRender = completed) }
    }

    fun openHistoryRecordInspector(record: RenderRecord) {
        viewModelScope.launch {
            val input = repository.loadBitmapFromPath(record.inputImagePath)
            val output = repository.loadBitmapFromPath(record.outputImagePath)
            if (input != null && output != null) {
                _uiState.update {
                    it.copy(
                        inspectingRender = CompletedRender(
                            record = record,
                            inputBitmap = input,
                            outputBitmap = output
                        )
                    )
                }
            } else {
                _events.emit(StudioUiEvent.ShowMessage("File gambar hasil render tidak ditemukan."))
            }
        }
    }

    fun closeRenderInspector() {
        _uiState.update { it.copy(inspectingRender = null) }
    }

    fun reuseSettingsFromRecord(record: RenderRecord) {
        viewModelScope.launch {
            val input = repository.loadBitmapFromPath(record.inputImagePath)
            _uiState.update { state ->
                state.copy(
                    activeTab = StudioTab.STUDIO,
                    baseBitmap = input ?: state.baseBitmap,
                    baseSourceLabel = if (input != null) record.sourceLabel else state.baseSourceLabel,
                    activeSampleId = null,
                    selectedStyle = RenderStyle.entries.find { it.id == record.styleId } ?: state.selectedStyle,
                    selectedLighting = LightingPreset.entries.find { it.id == record.lightingId } ?: state.selectedLighting,
                    selectedMaterial = MaterialPreset.entries.find { it.id == record.materialId } ?: state.selectedMaterial,
                    selectedModelTier = RenderModelTier.entries.find { it.id == record.modelTierId } ?: state.selectedModelTier,
                    selectedAspectRatio = AspectRatioOption.entries.find { it.id == record.aspectRatioId } ?: state.selectedAspectRatio,
                    selectedResolution = ResolutionOption.entries.find { it.id == record.resolutionId } ?: state.selectedResolution,
                    customPrompt = record.customPrompt,
                    pipelineState = RenderPipelineState.Idle,
                    inspectingRender = null
                )
            }
            _events.emit(StudioUiEvent.ShowMessage("Pengaturan render dimuat ke Studio."))
        }
    }

    fun saveRenderToGallery(bitmap: Bitmap) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val savedPath = repository.saveBitmapToDeviceGallery(bitmap)
                _events.emit(StudioUiEvent.ShowMessage("Tersimpan ke $savedPath"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to export render", e)
                _events.emit(StudioUiEvent.ShowMessage("Gagal menyimpan gambar: ${e.localizedMessage}"))
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun shareRender(bitmap: Bitmap) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val uri = repository.createShareUri(bitmap)
                _events.emit(StudioUiEvent.ShareImage(uri))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to share render", e)
                _events.emit(StudioUiEvent.ShowMessage("Gagal menyiapkan gambar untuk dibagikan."))
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun deleteHistoryRecord(record: RenderRecord) {
        viewModelScope.launch {
            repository.deleteRecord(record)
            _events.emit(StudioUiEvent.ShowMessage("Render dihapus dari riwayat."))
        }
    }

    private fun inferClosestAspectRatio(width: Int, height: Int): AspectRatioOption {
        if (width <= 0 || height <= 0) return AspectRatioOption.SQUARE_1_1
        val ratio = width.toFloat() / height.toFloat()
        return AspectRatioOption.entries.minByOrNull { kotlin.math.abs(it.ratioValue - ratio) }
            ?: AspectRatioOption.SQUARE_1_1
    }
}
