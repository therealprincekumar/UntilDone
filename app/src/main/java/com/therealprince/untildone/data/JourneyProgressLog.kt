package com.therealprince.untildone.data

data class JourneyProgressLog(
    val id: Long = 0,
    val userId: Long,
    val journeyId: Long,
    val date: String,
    val progressLogged: Int = 0
)
