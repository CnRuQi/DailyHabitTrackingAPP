package com.example.dailyhabittrackingapp.domain.model

data class User(
    val id: Long,
    val username: String
)

data class Session(
    val userId: Long,
    val username: String
)
