package com.agronomia.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Query
import retrofit2.http.Url

/**
 * Servicio del backend Django (servicio de usuario).
 *
 * La URL completa se pasa con [Url] porque la base se configura en
 * `local.properties` (BACKEND_BASE_URL), distinta en emulador y móvil físico.
 */
interface DjangoApiService {

    /** Inicia sesión para que Django asocie fotos, identificaciones y chat. */
    @POST("agronomia-api/api/login")
    suspend fun login(@Body credentials: DjangoLoginRequest): DjangoLoginResponse

    /** Crea una cuenta de usuario para la identidad compartida con Django. */
    @POST("agronomia-api/api/register")
    suspend fun register(@Body credentials: DjangoRegisterRequest): DjangoRegisterResponse

    /** Sube 1 a 5 fotos como `photos[]` y devuelve el `batch_id`. */
    @Multipart
    @POST
    suspend fun uploadImages(
        @Url url: String,
        @Part photos: List<MultipartBody.Part>
    ): UploadResponse

    /** Ejecuta Pl@ntNet + Gemini con las skills y devuelve la ficha. */
    @Multipart
    @POST
    suspend fun identify(
        @Url url: String,
        @Part("batch_id") batchId: RequestBody,
        @Part("organ") organ: RequestBody
    ): IdentifyResponse

    /** Genera la ficha de la candidata elegida por el agricultor. */
    @Multipart
    @POST
    suspend fun confirm(
        @Url url: String,
        @Part("batch_id") batchId: RequestBody,
        @Part("scientific_name") scientificName: RequestBody
    ): IdentifyResponse

    /** Lista las identificaciones guardadas para la cuenta autenticada. */
    @GET("agronomia-api/api/plants")
    suspend fun identifiedPlants(): IdentifiedPlantsResponse

    /** Recupera el historial persistente de una planta del usuario. */
    @GET("agronomia-api/api/chat/history")
    suspend fun chatHistory(
        @Query("plant_id") plantId: String
    ): DjangoChatHistoryResponse

    /** Fotos de progreso adjuntas a la conversación de una planta. */
    @GET("agronomia-api/api/chat/images")
    suspend fun chatProgressImages(
        @Query("plant_id") plantId: String
    ): ChatProgressImagesResponse

    /** Chat post-detección (Django usa la skill chat-assistant). */
    @Multipart
    @POST
    suspend fun chat(
        @Url url: String,
        @Part("message") message: RequestBody,
        @Part("plant_id") plantId: RequestBody,
        @Part image: MultipartBody.Part? = null
    ): DjangoChatResponse

    @Multipart
    @POST("agronomia-api/api/schedule/import")
    suspend fun importSchedulePdf(@Part pdf: MultipartBody.Part): ScheduleImportResponse

    @GET("agronomia-api/api/schedule")
    suspend fun weeklySchedule(): WeeklyScheduleResponse

    @GET("agronomia-api/api/schedule/import/{importId}")
    suspend fun pendingScheduleImport(@Path("importId") importId: String): ScheduleImportResponse

    @POST("agronomia-api/api/schedule/import/{importId}")
    suspend fun confirmScheduleImport(
        @Path("importId") importId: String,
        @Body request: ScheduleClassesRequest
    ): ScheduleImportResponse

    @DELETE("agronomia-api/api/schedule/import/{importId}")
    suspend fun cancelScheduleImport(@Path("importId") importId: String): SimpleActionResponse

    @POST("agronomia-api/api/schedule/care-plan/draft")
    suspend fun draftCarePlan(): CarePlanResponse

    @POST("agronomia-api/api/schedule/care-plan/confirm")
    suspend fun confirmCarePlan(@Body request: CarePlanRequest): CarePlanResponse

    @PATCH("agronomia-api/api/schedule/care-plan/tasks/{taskId}")
    suspend fun rescheduleCareTask(
        @Path("taskId") taskId: String,
        @Body request: CareTaskTimeRequest
    ): CarePlanTaskResponse

    @DELETE("agronomia-api/api/schedule/care-plan/tasks/{taskId}")
    suspend fun deleteCareTask(@Path("taskId") taskId: String): SimpleActionResponse

    // ---------- Proveedores de IA propios ----------

    @GET("agronomia-api/api/ai/presets")
    suspend fun aiPresets(): AiPresetsResponse

    @GET("agronomia-api/api/ai/providers")
    suspend fun aiProviders(): AiProvidersResponse

    @POST("agronomia-api/api/ai/providers")
    suspend fun createAiProvider(@Body request: CreateAiProviderRequest): AiProviderDto

    @PATCH("agronomia-api/api/ai/providers/{id}")
    suspend fun updateAiProvider(
        @Path("id") id: String,
        @Body request: UpdateAiProviderRequest
    ): AiProviderDto

    @DELETE("agronomia-api/api/ai/providers/{id}")
    suspend fun deleteAiProvider(@Path("id") id: String): Response<Unit>

    @POST("agronomia-api/api/ai/providers/{id}/test")
    suspend fun testAiProvider(@Path("id") id: String): AiProviderDto

    @PUT("agronomia-api/api/ai/selection")
    suspend fun selectAiProvider(@Body request: SelectAiProviderRequest): Response<Unit>
}
