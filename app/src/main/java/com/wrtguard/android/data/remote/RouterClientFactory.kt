package com.wrtguard.android.data.remote

import com.wrtguard.android.domain.model.RouterProfile
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.net.ssl.HostnameVerifier

class RouterClientFactory(
    private val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true; isLenient = true },
    private val enableLogging: Boolean = false,
) {
    fun createApiService(
        profile: RouterProfile,
        tokenProvider: () -> String?,
    ): WrtGuardApiService {
        val builder = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(Interceptor { chain ->
                val reqBuilder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                val token = tokenProvider()
                if (!token.isNullOrBlank()) {
                    reqBuilder.header("Authorization", "Bearer $token")
                    reqBuilder.header("X-WrtGuard-Token", token)
                }
                chain.proceed(reqBuilder.build())
            })

        if (enableLogging) {
            builder.addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
        }

        if (profile.protocol == com.wrtguard.android.domain.model.ProtocolType.HTTPS) {
            val (sslSocketFactory, trustManager) = SslTrustHelper.createSslSocketFactory(
                trustSelfSigned = profile.trustSelfSigned,
                pinnedSha256 = profile.trustedCertSha256,
            )
            builder.sslSocketFactory(sslSocketFactory, trustManager)
            if (profile.trustSelfSigned || !profile.trustedCertSha256.isNullOrBlank()) {
                builder.hostnameVerifier(HostnameVerifier { _, _ -> true })
            }
        }

        val retrofit = Retrofit.Builder()
            .baseUrl(profile.baseUrl())
            .client(builder.build())
            .addConverterFactory(json.asConverterFactory("application/json; charset=utf-8".toMediaType()))
            .build()

        return retrofit.create(WrtGuardApiService::class.java)
    }

    fun createGitHubService(): GitHubApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(Interceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "WrtGuard-Android")
                    .build()
                chain.proceed(req)
            })
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        return retrofit.create(GitHubApiService::class.java)
    }
}
