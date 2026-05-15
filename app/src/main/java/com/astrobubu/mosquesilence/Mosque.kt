package com.astrobubu.mosquesilence

data class Mosque(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val source: MosqueSource,
)

enum class MosqueSource {
    Bundled,
    Manual,
}

data class NearestMosque(
    val mosque: Mosque,
    val distanceMeters: Float,
)
