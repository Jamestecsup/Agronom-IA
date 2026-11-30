package com.agronomia.ui.settings

import com.agronomia.data.remote.*
import kotlinx.coroutines.Dispatchers
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response

class AiSettingsViewModelTest {

    private open class FakeDjangoApiService : DjangoApiService {
        var providersList = mutableListOf(
            AiProviderDto(
                id = "prov-1",
                name = "Nemotron Test",
                baseUrl = "https://openrouter.ai/api/v1",
                model = "nvidia/nemotron",
                status = "activo",
                latencyMs = 120,
                keySuffix = "1234"
            )
        )
        var activeProviderId: String? = "prov-1"
        var selectedConsent: Boolean? = null
        var testCalledForId: String? = null
        var deletedId: String? = null

        override suspend fun aiPresets(): AiPresetsResponse = AiPresetsResponse(
            presets = listOf(
                AiPresetDto(name = "Google Gemini", baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai/", model = "gemini-1.5-flash"),
                AiPresetDto(name = "Nemotron Preset", baseUrl = "https://openrouter.ai/api/v1", model = "nvidia/nemotron"),
                AiPresetDto(name = "OpenAI Preset", baseUrl = "https://api.openai.com/v1", model = "gpt-4o-mini")
            )
        )

        override suspend fun aiProviders(): AiProvidersResponse = AiProvidersResponse(
            activeId = activeProviderId,
            providers = providersList
        )

        override suspend fun createAiProvider(request: CreateAiProviderRequest): AiProviderDto {
            val created = AiProviderDto(
                id = "prov-new",
                name = request.name,
                baseUrl = request.baseUrl,
                model = request.model,
                status = "pendiente",
                keySuffix = "9999"
            )
            providersList.add(created)
            return created
        }

        override suspend fun updateAiProvider(id: String, request: UpdateAiProviderRequest): AiProviderDto {
            val existing = providersList.first { it.id == id }
            val updated = existing.copy(
                name = request.name ?: existing.name,
                baseUrl = request.baseUrl ?: existing.baseUrl,
                model = request.model ?: existing.model
            )
            providersList.removeIf { it.id == id }
            providersList.add(updated)
            return updated
        }

        override suspend fun deleteAiProvider(id: String): Response<Unit> {
            deletedId = id
            providersList.removeIf { it.id == id }
            if (activeProviderId == id) activeProviderId = null
            return Response.success(Unit)
        }

        override suspend fun testAiProvider(id: String): AiProviderDto {
            testCalledForId = id
            val existing = providersList.first { it.id == id }
            val tested = existing.copy(status = "activo", latencyMs = 95, supportsVision = true)
            providersList.removeIf { it.id == id }
            providersList.add(tested)
            return tested
        }

        override suspend fun selectAiProvider(request: SelectAiProviderRequest): Response<Unit> {
            activeProviderId = request.providerId
            selectedConsent = request.consent
            return Response.success(Unit)
        }

        // Métodos no usados en estas pruebas
        override suspend fun login(credentials: DjangoLoginRequest) = throw UnsupportedOperationException()
        override suspend fun register(credentials: DjangoRegisterRequest) = throw UnsupportedOperationException()
        override suspend fun uploadImages(url: String, photos: List<MultipartBody.Part>) = throw UnsupportedOperationException()
        override suspend fun identify(url: String, batchId: RequestBody, organ: RequestBody) = throw UnsupportedOperationException()
        override suspend fun confirm(url: String, batchId: RequestBody, scientificName: RequestBody) = throw UnsupportedOperationException()
        override suspend fun identifiedPlants() = throw UnsupportedOperationException()
        override suspend fun chatHistory(plantId: String) = throw UnsupportedOperationException()
        override suspend fun chatProgressImages(plantId: String) = throw UnsupportedOperationException()
        override suspend fun chat(url: String, message: RequestBody, plantId: RequestBody, image: MultipartBody.Part?) = throw UnsupportedOperationException()
        override suspend fun importSchedulePdf(pdf: MultipartBody.Part) = throw UnsupportedOperationException()
        override suspend fun weeklySchedule() = throw UnsupportedOperationException()
        override suspend fun pendingScheduleImport(importId: String) = throw UnsupportedOperationException()
        override suspend fun confirmScheduleImport(importId: String, request: ScheduleClassesRequest) = throw UnsupportedOperationException()
        override suspend fun cancelScheduleImport(importId: String) = throw UnsupportedOperationException()
        override suspend fun draftCarePlan() = throw UnsupportedOperationException()
        override suspend fun confirmCarePlan(request: CarePlanRequest) = throw UnsupportedOperationException()
        override suspend fun rescheduleCareTask(taskId: String, request: CareTaskTimeRequest) = throw UnsupportedOperationException()
        override suspend fun deleteCareTask(taskId: String) = throw UnsupportedOperationException()
    }

    @Test
    fun testInitialLoadPopulatesProvidersAndPresets() {
        val fakeApi = FakeDjangoApiService()
        val viewModel = AiSettingsViewModel(fakeApi, Dispatchers.Unconfined)

        // Verificamos estado inicial sincronizado
        val state = viewModel.uiState.value
        assertEquals("prov-1", state.activeId)
        assertEquals(1, state.providers.size)
        assertEquals("Nemotron Test", state.providers[0].name)
        assertEquals(3, state.presets.size)
        assertEquals("Google Gemini", state.presets[0].name)
    }

    @Test
    fun testRemotePresetsWithoutGeminiPrependsGeminiPreset() {
        val fakeApi = object : FakeDjangoApiService() {
            override suspend fun aiPresets(): AiPresetsResponse = AiPresetsResponse(
                presets = listOf(
                    AiPresetDto(name = "Legacy Model", baseUrl = "https://legacy.ai/api", model = "legacy-model")
                )
            )
        }
        val viewModel = AiSettingsViewModel(fakeApi, Dispatchers.Unconfined)
        val state = viewModel.uiState.value
        assertEquals(2, state.presets.size)
        assertEquals("Google Gemini", state.presets[0].name)
        assertEquals("Legacy Model", state.presets[1].name)
    }

    @Test
    fun testUseSystemModelSwitchesToNullProvider() {
        val fakeApi = FakeDjangoApiService()
        val viewModel = AiSettingsViewModel(fakeApi, Dispatchers.Unconfined)

        viewModel.useSystemModel()

        assertNull(fakeApi.activeProviderId)
        assertEquals(false, fakeApi.selectedConsent)
        assertEquals("Modelo del sistema activo.", viewModel.uiState.value.notice)
    }

    @Test
    fun testProbeProviderExecutesTest() {
        val fakeApi = FakeDjangoApiService()
        val viewModel = AiSettingsViewModel(fakeApi, Dispatchers.Unconfined)

        viewModel.testProvider("prov-1")

        assertEquals("prov-1", fakeApi.testCalledForId)
        assertEquals("Prueba de conexión terminada.", viewModel.uiState.value.notice)
    }

    @Test
    fun testConfirmActivationActivatesWithConsent() {
        val fakeApi = FakeDjangoApiService()
        val viewModel = AiSettingsViewModel(fakeApi, Dispatchers.Unconfined)
        val provider = fakeApi.providersList.first()

        viewModel.requestActivation(provider)
        assertTrue(viewModel.uiState.value.confirmDialog is AiConfirmDialog.Activate)

        viewModel.confirmActivation(provider)
        assertEquals("prov-1", fakeApi.activeProviderId)
        assertEquals(true, fakeApi.selectedConsent)
        assertNull(viewModel.uiState.value.confirmDialog)
        assertEquals("Proveedor activo.", viewModel.uiState.value.notice)
    }

    @Test
    fun testCreateAndEditProvider() {
        val fakeApi = FakeDjangoApiService()
        val viewModel = AiSettingsViewModel(fakeApi, Dispatchers.Unconfined)

        // Crear nuevo
        viewModel.saveProvider(
            name = "Nuevo Agente",
            baseUrl = "https://api.openai.com/v1",
            model = "gpt-4o",
            apiKey = "sk-12345678",
            contextWindow = 16384,
            maxOutputTokens = 2048,
            maxConcurrency = 2
        )

        assertEquals(2, fakeApi.providersList.size)
        val created = fakeApi.providersList.first { it.id == "prov-new" }
        assertEquals("Nuevo Agente", created.name)

        // Editar
        viewModel.startEdit(created)
        assertEquals(created, viewModel.uiState.value.editingProvider)

        viewModel.saveProvider(
            name = "Agente Editado",
            baseUrl = "https://api.openai.com/v1",
            model = "gpt-4o",
            apiKey = "",
            contextWindow = 16384,
            maxOutputTokens = 2048,
            maxConcurrency = 2
        )

        val edited = fakeApi.providersList.first { it.id == "prov-new" }
        assertEquals("Agente Editado", edited.name)
        assertNull(viewModel.uiState.value.editingProvider)
    }

    @Test
    fun testDeleteProvider() {
        val fakeApi = FakeDjangoApiService()
        val viewModel = AiSettingsViewModel(fakeApi, Dispatchers.Unconfined)
        val provider = fakeApi.providersList.first()

        viewModel.requestDelete(provider)
        assertTrue(viewModel.uiState.value.confirmDialog is AiConfirmDialog.Remove)

        viewModel.confirmDelete(provider)
        assertEquals("prov-1", fakeApi.deletedId)
        assertTrue(fakeApi.providersList.isEmpty())
        assertNull(viewModel.uiState.value.confirmDialog)
        assertEquals("Eliminación completada.", viewModel.uiState.value.notice)
    }
}
