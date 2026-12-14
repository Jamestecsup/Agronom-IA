package com.agronomia.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable data class AiProvidersResponse(@SerialName("active_id") val activeId: String? = null, val providers: List<AiProviderDto> = emptyList())
@Serializable data class AiProviderDto(val id: String = "", val name: String = "", @SerialName("base_url") val baseUrl: String = "", val model: String = "", @SerialName("context_window") val contextWindow: Int = 0, @SerialName("max_output_tokens") val maxOutputTokens: Int = 0, @SerialName("supports_vision") val supportsVision: Boolean = false, @SerialName("supports_json_mode") val supportsJsonMode: Boolean = false, val status: String = "", @SerialName("latency_ms") val latencyMs: Long? = null, @SerialName("key_suffix") val keySuffix: String = "")
@Serializable data class AiPresetsResponse(val presets: List<AiPresetDto> = emptyList())
@Serializable data class AiPresetDto(val name: String = "", @SerialName("base_url") val baseUrl: String = "", val model: String = "")
@Serializable data class AiProviderRequest(val name: String, @SerialName("base_url") val baseUrl: String, val model: String, @SerialName("api_key") val apiKey: String? = null, @SerialName("context_window") val contextWindow: Int = 8192, @SerialName("max_output_tokens") val maxOutputTokens: Int = 768, @SerialName("max_concurrency") val maxConcurrency: Int = 2)
@Serializable data class AiSelectionRequest(@SerialName("provider_id") val providerId: String? = null, val consent: Boolean = false)
@Serializable data class PlantNetKeyDto(@SerialName("user_configured") val userConfigured: Boolean = false, @SerialName("system_configured") val systemConfigured: Boolean = false, val source: String = "none", @SerialName("key_suffix") val keySuffix: String = "")
@Serializable data class PlantNetKeyRequest(@SerialName("api_key") val apiKey: String)
@Serializable data class PlantNetTestDto(val ok: Boolean = false, val source: String = "", val account: String = "", val plan: String = "", val status: String = "", @SerialName("latency_ms") val latencyMs: Long = 0)

/*
 * DTOs del backend Spring Boot (servicio de usuario).
 *
 * El cliente móvil Spring Boot comparte identificación, configuración y privacidad
 * con la web; el servidor devuelve las fichas ya armadas.
 */

// ---------- Subida de imágenes ----------

@Serializable
data class UploadResponse(
    val success: Boolean = false,
    @SerialName("batch_id") val batchId: String = "",
    val images: List<UploadedImageDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class UserApiLoginRequest(
    val username: String,
    val password: String
)

@Serializable
data class UserApiRegisterRequest(
    val username: String,
    val password: String,
    val email: String? = null
)

@Serializable
data class UserApiRegisterResponse(
    val success: Boolean = false,
    val username: String = "",
    val role: String = "user",
    val error: String? = null
)

@Serializable
data class UserApiLoginResponse(
    val success: Boolean = false,
    val username: String = "",
    val role: String = "user",
    val token: String = "",
    val error: String? = null
)

@Serializable
data class UploadedImageDto(
    val id: String = "",
    val path: String = "",
    @SerialName("mime_type") val mimeType: String = "",
    val size: Long = 0
)

// ---------- Ficha ----------

@Serializable
data class UserApiTermDto(
    val word: String = "",
    val meaning: String = ""
)

@Serializable
data class UserApiMaterialDto(
    val name: String = "",
    val detail: String = ""
)

@Serializable
data class UserApiSectionDto(
    val key: String = "",
    val title: String = "",
    val body: String = "",
    val terms: List<UserApiTermDto> = emptyList(),
    val materials: List<UserApiMaterialDto> = emptyList()
)

@Serializable
data class UserApiPlantDto(
    @SerialName("common_name") val commonName: String = "",
    @SerialName("scientific_name") val scientificName: String = "",
    val authorship: String = "",
    val family: String = "",
    val confidence: Double = 0.0,
    val sections: List<UserApiSectionDto> = emptyList()
)

@Serializable
data class UserApiCandidateDto(
    @SerialName("scientific_name") val scientificName: String = "",
    @SerialName("common_names") val commonNames: List<String> = emptyList(),
    val family: String = "",
    val confidence: Double = 0.0,
    val hint: String = "",
    val terms: List<UserApiTermDto> = emptyList()
)

@Serializable
data class IdentifyResponse(
    val success: Boolean = false,
    val status: String = "",
    val plant: UserApiPlantDto? = null,
    val candidates: List<UserApiCandidateDto> = emptyList(),
    @SerialName("plant_name") val plantName: String = "",
    val message: String? = null,
    val error: String? = null
)

@Serializable
data class IdentifiedPlantDto(
    val id: String = "",
    @SerialName("common_name") val commonName: String = "",
    @SerialName("scientific_name") val scientificName: String = "",
    val family: String = "",
    val confidence: Double = 0.0,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("image_url") val imageUrl: String = ""
)

@Serializable
data class IdentifiedPlantsResponse(
    val success: Boolean = false,
    val plants: List<IdentifiedPlantDto> = emptyList(),
    val error: String? = null
)

// ---------- Chat ----------

@Serializable
data class UserApiChatMessageDto(
    val id: String = "",
    val role: String = "",
    val content: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("image_url") val imageUrl: String? = null
)

@Serializable
data class ChatProgressImageDto(
    val id: String = "",
    @SerialName("image_url") val imageUrl: String = "",
    val caption: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class ChatProgressImagesResponse(
    val success: Boolean = false,
    val images: List<ChatProgressImageDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class UserApiChatHistoryResponse(
    val success: Boolean = false,
    val messages: List<UserApiChatMessageDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class UserApiChatResponse(
    val success: Boolean = false,
    val reply: String = "",
    val error: String? = null
)

@Serializable
data class WeeklyClassDto(
    @SerialName("course_code") val courseCode: String = "",
    @SerialName("course_name") val courseName: String = "",
    @SerialName("day_of_week") val dayOfWeek: Int = 1,
    @SerialName("start_time") val startTime: String = "08:00",
    @SerialName("end_time") val endTime: String = "09:00",
    val section: String = ""
)

@Serializable
data class CarePlanTaskDto(
    val id: String = "",
    @SerialName("plant_id") val plantId: String = "",
    @SerialName("plant_name") val plantName: String = "",
    val title: String = "",
    val instructions: String = "",
    @SerialName("day_of_week") val dayOfWeek: Int = 1,
    @SerialName("start_time") val startTime: String = "08:00",
    @SerialName("duration_minutes") val durationMinutes: Int = 20
)

@Serializable
data class PendingScheduleDto(
    val id: String = "",
    val classes: List<WeeklyClassDto> = emptyList()
)

@Serializable
data class WeeklyScheduleResponse(
    val success: Boolean = false,
    val classes: List<WeeklyClassDto> = emptyList(),
    @SerialName("care_tasks") val careTasks: List<CarePlanTaskDto> = emptyList(),
    @SerialName("pending_import") val pendingImport: PendingScheduleDto? = null,
    val error: String? = null
)

@Serializable
data class ScheduleImportResponse(
    val success: Boolean = false,
    @SerialName("import_id") val importId: String = "",
    val classes: List<WeeklyClassDto> = emptyList(),
    @SerialName("pdf_removed") val pdfRemoved: Boolean = false,
    val error: String? = null
)

@Serializable
data class ScheduleClassesRequest(val classes: List<WeeklyClassDto>)

@Serializable
data class CarePlanRequest(val tasks: List<CarePlanTaskDto>, @SerialName("plant_id") val plantId: String = "")

@Serializable
data class CarePlanResponse(
    val success: Boolean = false,
    val tasks: List<CarePlanTaskDto> = emptyList(),
    @SerialName("care_tasks") val careTasks: List<CarePlanTaskDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class CareTaskTimeRequest(
    @SerialName("day_of_week") val dayOfWeek: Int,
    @SerialName("start_time") val startTime: String
)

@Serializable
data class CarePlanTaskResponse(
    val success: Boolean = false,
    @SerialName("care_task") val careTask: CarePlanTaskDto? = null,
    val error: String? = null
)

@Serializable
data class SimpleActionResponse(val success: Boolean = false, val error: String? = null)


