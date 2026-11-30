package com.example.ghbugtracker.data.remote

import com.example.ghbugtracker.data.local.Issue
import retrofit2.Response
import retrofit2.http.*

interface IssueApi {

    @GET("issues")
    suspend fun getIssues(): List<Issue>

    @GET("issues/{id}")
    suspend fun getIssue(
        @Path("id") id: String
    ): Issue

    @POST("issues")
    suspend fun createIssue(
        @Body issue: Issue
    ): Issue

    @PUT("issues/{id}")
    suspend fun updateIssue(
        @Path("id") id: String,
        @Body issue: Issue
    ): Issue

    @DELETE("issues/{id}")
    suspend fun deleteIssue(
        @Path("id") id: String
    ): Response<Unit>
}