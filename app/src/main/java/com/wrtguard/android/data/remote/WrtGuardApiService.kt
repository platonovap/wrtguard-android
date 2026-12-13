package com.wrtguard.android.data.remote

import com.wrtguard.android.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface WrtGuardApiService {

    @GET("cgi-bin/wrtguard-api/v1/ping")
    suspend fun ping(): Response<PingResponseDto>

    @GET("cgi-bin/wrtguard-api/v1/version")
    suspend fun version(): Response<VersionResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<LoginResponseDto>

    @GET("cgi-bin/wrtguard-api/v1/devices")
    suspend fun getDevices(): Response<DevicesResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/groups")
    suspend fun saveGroup(@Body request: GroupSaveRequestDto): Response<GroupSaveResponseDto>

    @DELETE("cgi-bin/wrtguard-api/v1/groups/{id}")
    suspend fun deleteGroup(@Path("id") id: String): Response<DeleteResponseDto>

    @GET("cgi-bin/wrtguard-api/v1/rules")
    suspend fun getRules(): Response<RulesResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/rules/validate")
    suspend fun validateRule(@Body rule: RuleDto): Response<RuleSaveResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/rules")
    suspend fun createRule(@Body rule: RuleDto): Response<RuleSaveResponseDto>

    @PUT("cgi-bin/wrtguard-api/v1/rules/{id}")
    suspend fun updateRule(@Path("id") id: String, @Body rule: RuleDto): Response<RuleSaveResponseDto>

    @DELETE("cgi-bin/wrtguard-api/v1/rules/{id}")
    suspend fun deleteRule(@Path("id") id: String): Response<DeleteResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/rules/{id}/toggle")
    suspend fun toggleRule(
        @Path("id") id: String,
        @Body request: RuleToggleRequestDto,
    ): Response<RuleToggleResponseDto>

    @GET("cgi-bin/wrtguard-api/v1/presets")
    suspend fun getPresets(): Response<PresetsResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/presets")
    suspend fun savePreset(@Body request: PresetSaveRequestDto): Response<PresetSaveResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/presets/apply")
    suspend fun applyPreset(@Body request: PresetApplyRequestDto): Response<RuleSaveResponseDto>

    @GET("cgi-bin/wrtguard-api/v1/quota")
    suspend fun getQuota(@Query("rule_id") ruleId: String? = null): Response<QuotaResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/quota/bonus")
    suspend fun grantBonus(@Body request: BonusRequestDto): Response<BonusResponseDto>

    @GET("cgi-bin/wrtguard-api/v1/stats")
    suspend fun getStats(
        @Query("date_from") dateFrom: String? = null,
        @Query("date_to") dateTo: String? = null,
        @Query("device") device: String? = null,
        @Query("service") service: String? = null,
    ): Response<StatsResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/stats/clear")
    suspend fun clearStats(@Body request: StatsClearRequestDto): Response<SimpleOkResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/stats/flush")
    suspend fun flushStats(): Response<StatsFlushResponseDto>

    @GET("cgi-bin/wrtguard-api/v1/system/status")
    suspend fun getSystemStatus(): Response<SystemStatusResponseDto>

    @PUT("cgi-bin/wrtguard-api/v1/system/settings")
    suspend fun updateSystemSettings(@Body settings: SystemSettingsUpdateDto): Response<SystemStatusResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/system/update/check")
    suspend fun checkRouterUpdate(@Body request: UpdateCheckRequestDto): Response<UpdateCheckResponseDto>

    @POST("cgi-bin/wrtguard-api/v1/system/update/apply")
    suspend fun applyRouterUpdate(@Body request: UpdateApplyRequestDto): Response<UpdateApplyResponseDto>

    @GET("cgi-bin/wrtguard-api/v1/logs")
    suspend fun getLogs(
        @Query("lines") lines: Int? = null,
        @Query("level") level: String? = null,
    ): Response<LogsResponseDto>

    @DELETE("cgi-bin/wrtguard-api/v1/logs")
    suspend fun clearLogs(): Response<SimpleOkResponseDto>
}
