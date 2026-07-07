package com.charlie.assistant.data

import com.charlie.assistant.network.NetworkModule

data class ImagenResultado(val thumbnailUrl: String, val landingUrl: String, val titulo: String)

sealed class ImagenBusquedaResultado {
    data class Ok(val items: List<ImagenResultado>) : ImagenBusquedaResultado()
    object SinResultados : ImagenBusquedaResultado()
    data class Error(val mensaje: String) : ImagenBusquedaResultado()
}

class ImageRepository {
    suspend fun buscar(query: String): ImagenBusquedaResultado {
        return try {
            val response = NetworkModule.imageSearchApi.search(query)
            if (!response.isSuccessful) return ImagenBusquedaResultado.Error("HTTP ${response.code()}")
            val items = response.body()?.results.orEmpty()
                .filter { !it.thumbnail.isNullOrBlank() || !it.url.isNullOrBlank() }
                .map {
                    ImagenResultado(
                        thumbnailUrl = it.thumbnail ?: it.url ?: "",
                        landingUrl = it.foreign_landing_url ?: it.url ?: "",
                        titulo = it.title ?: query
                    )
                }
            if (items.isEmpty()) ImagenBusquedaResultado.SinResultados else ImagenBusquedaResultado.Ok(items)
        } catch (e: Exception) {
            ImagenBusquedaResultado.Error(e.message ?: "fallo de red")
        }
    }
}
