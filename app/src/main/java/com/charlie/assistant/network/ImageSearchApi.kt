package com.charlie.assistant.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

data class OpenverseResult(
    val title: String?,
    val url: String?,
    val thumbnail: String?,
    val foreign_landing_url: String?
)

data class OpenverseResponse(val results: List<OpenverseResult>?)

interface ImageSearchApi {
    // Se mantiene Openverse (misma API pública sin clave que usaba el prototipo web).
    // Cambiar por Google Custom Search Image API / Unsplash es tan simple como
    // implementar otra interfaz Retrofit con la misma forma de retorno.
    @GET("v1/images/")
    suspend fun search(
        @Query("q") query: String,
        @Query("page_size") pageSize: Int = 15
    ): Response<OpenverseResponse>
}
