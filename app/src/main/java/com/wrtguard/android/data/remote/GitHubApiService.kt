package com.wrtguard.android.data.remote

import com.wrtguard.android.data.remote.dto.GitHubReleaseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Url

interface GitHubApiService {
    @GET
    suspend fun getLatestRelease(@Url url: String): Response<GitHubReleaseDto>
}
