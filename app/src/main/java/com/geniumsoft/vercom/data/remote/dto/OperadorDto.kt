package com.geniumsoft.vercom.data.remote.dto

import java.util.Date

data class OperadorDto(
    val roleName: String,
    val userID: Int,
    val userName: String,
    val password: String,
    val email: String,
    val isApproved: Boolean,
    val inactive: Boolean,
)
