package com.agronomia.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agronomia.data.remote.AiPresetDto
import com.agronomia.data.remote.AiProviderDto
import com.agronomia.data.remote.CreateAiProviderRequest
import com.agronomia.data.remote.DjangoApiService
import com.agronomia.data.remote.NetworkModule
import com.agronomia.data.remote.SelectAiProviderRequest
import com.agronomia.data.remote.UpdateAiProviderRequest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

sealed interface AiConfirmDialog {
    data class Activate(val provider: AiProviderDto) : AiConfirmDialog
    data class Remove(val provider: AiProviderDto) : AiConfirmDialog
}

data class AiSettingsUiState(
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val activeId: String? = null,
    val providers: List<AiProviderDto> = emptyList(),
    val presets: List<AiPresetDto> = emptyList(),
    val editingProvider: AiProviderDto? = null,
    val notice: String? = null,
    val error: String? = null,
    val confirmDialog: AiConfirmDialog? = null
)

class AiSettingsViewModel(
    private val api: DjangoApiService = NetworkModule.djangoApiService,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    companion object {
        val DEFAULT_PRESETS = listOf(
            AiPresetDto(
                name = "Google Gemini",
                baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai/",
                model = "gemini-1.5-flash"
            ),
            AiPresetDto(
                name = "Nemotron Lightning",
                baseUrl = "https://openrouter.ai/api/v1",
                model = "nvidia/nemotron-3.5-lightning:free"
            ),
            AiPresetDto(
                name = "OpenAI",
                baseUrl = "https://api.openai.com/v1",
                model = "gpt-4o-mini"
            )
        )
    }

    private val _uiState = MutableStateFlow(AiSettingsUiState(presets = DEFAULT_PRESETS))
    val uiState: StateFlow<AiSettingsUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch(dispatcher) {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val providersResponse = api.aiProviders()
                val presetsResponse = try {
                    api.aiPresets()
                } catch (_: Exception) {
                    null
                }
                val remotePresets = presetsResponse?.presets.orEmpty()
                val loadedPresets = if (remotePresets.isEmpty()) {
                    DEFAULT_PRESETS
                } else {
                    val list = remotePresets.toMutableList()
                    val hasGemini = list.any { it.name.contains("Gemini", ignoreCase = true) }
                    if (!hasGemini) {
                        list.add(0, DEFAULT_PRESETS.first { it.name.contains("Gemini", ignoreCase = true) })
                    }
                    list
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    activeId = providersResponse.activeId,
                    providers = providersResponse.providers,
                    presets = loadedPresets,
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = parseError(e)
                )
            }
        }
    }

    fun useSystemModel() {
        if (_uiState.value.isBusy) return
        viewModelScope.launch(dispatcher) {
            _uiState.value = _uiState.value.copy(isBusy = true, notice = null, error = null)
            try {
                api.selectAiProvider(SelectAiProviderRequest(providerId = null, consent = false))
                val updated = api.aiProviders()
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    activeId = updated.activeId,
                    providers = updated.providers,
                    notice = "Modelo del sistema activo."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    error = parseError(e)
                )
            }
        }
    }

    fun testProvider(id: String) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch(dispatcher) {
            _uiState.value = _uiState.value.copy(isBusy = true, notice = null, error = null)
            try {
                api.testAiProvider(id)
                val updated = api.aiProviders()
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    activeId = updated.activeId,
                    providers = updated.providers,
                    notice = "Prueba de conexión terminada."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    error = parseError(e)
                )
            }
        }
    }

    fun requestActivation(provider: AiProviderDto) {
        _uiState.value = _uiState.value.copy(confirmDialog = AiConfirmDialog.Activate(provider))
    }

    fun confirmActivation(provider: AiProviderDto) {
        _uiState.value = _uiState.value.copy(confirmDialog = null, isBusy = true, notice = null, error = null)
        viewModelScope.launch(dispatcher) {
            try {
                api.selectAiProvider(SelectAiProviderRequest(providerId = provider.id, consent = true))
                val updated = api.aiProviders()
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    activeId = updated.activeId,
                    providers = updated.providers,
                    notice = "Proveedor activo."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    error = parseError(e)
                )
            }
        }
    }

    fun requestDelete(provider: AiProviderDto) {
        _uiState.value = _uiState.value.copy(confirmDialog = AiConfirmDialog.Remove(provider))
    }

    fun confirmDelete(provider: AiProviderDto) {
        _uiState.value = _uiState.value.copy(confirmDialog = null, isBusy = true, notice = null, error = null)
        viewModelScope.launch(dispatcher) {
            try {
                api.deleteAiProvider(provider.id)
                val updated = api.aiProviders()
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    activeId = updated.activeId,
                    providers = updated.providers,
                    notice = "Eliminación completada."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    error = parseError(e)
                )
            }
        }
    }

    fun startEdit(provider: AiProviderDto) {
        _uiState.value = _uiState.value.copy(editingProvider = provider, error = null, notice = null)
    }

    fun cancelEdit() {
        _uiState.value = _uiState.value.copy(editingProvider = null)
    }

    fun dismissDialog() {
        _uiState.value = _uiState.value.copy(confirmDialog = null)
    }

    fun saveProvider(
        name: String,
        baseUrl: String,
        model: String,
        apiKey: String,
        contextWindow: Int?,
        maxOutputTokens: Int?,
        maxConcurrency: Int?
    ) {
        if (_uiState.value.isBusy) return
        val editing = _uiState.value.editingProvider
        viewModelScope.launch(dispatcher) {
            _uiState.value = _uiState.value.copy(isBusy = true, notice = null, error = null)
            try {
                if (editing != null) {
                    api.updateAiProvider(
                        id = editing.id,
                        request = UpdateAiProviderRequest(
                            name = name.takeIf { it.isNotBlank() },
                            baseUrl = baseUrl.takeIf { it.isNotBlank() },
                            model = model.takeIf { it.isNotBlank() },
                            apiKey = apiKey.takeIf { it.isNotBlank() },
                            contextWindow = contextWindow,
                            maxOutputTokens = maxOutputTokens,
                            maxConcurrency = maxConcurrency
                        )
                    )
                } else {
                    api.createAiProvider(
                        CreateAiProviderRequest(
                            name = name.trim(),
                            baseUrl = baseUrl.trim(),
                            model = model.trim(),
                            apiKey = apiKey.trim(),
                            contextWindow = contextWindow,
                            maxOutputTokens = maxOutputTokens,
                            maxConcurrency = maxConcurrency
                        )
                    )
                }
                val updated = api.aiProviders()
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    editingProvider = null,
                    activeId = updated.activeId,
                    providers = updated.providers,
                    notice = "Proveedor guardado. Prueba la conexión antes de activarlo."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    error = parseError(e)
                )
            }
        }
    }

    fun clearNotice() {
        _uiState.value = _uiState.value.copy(notice = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    private fun parseError(e: Exception): String {
        if (e is HttpException) {
            val code = e.code()
            val raw = try { e.response()?.errorBody()?.string() } catch (_: Exception) { null }
            if (raw != null) {
                val match = Regex("\"(?:error|message)\"\\s*:\\s*\"([^\"]+)\"").find(raw)
                if (match != null) {
                    return match.groupValues[1]
                }
            }
            return when (code) {
                502 -> "El proveedor no pudo completar la consulta. Puedes volver a intentarlo."
                400 -> "No pudimos procesar la solicitud. Revisa la información e inténtalo de nuevo."
                401 -> "Tu sesión terminó. Inicia sesión nuevamente."
                403 -> "No tienes permiso para realizar esta acción."
                404 -> "No encontramos la información solicitada. Vuelve a intentarlo."
                else -> "Ocurrió un problema con el proveedor (Código $code)."
            }
        }
        return e.message ?: "Error de conexión. Revisa tu red."
    }
}
