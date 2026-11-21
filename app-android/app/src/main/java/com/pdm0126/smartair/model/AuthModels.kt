package com.pdm0126.smartair.model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: String,
    val name: String,
    val email: String
)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

// Así responde tu backend en /register y /login:
// { success, message, token, user }
// En los errores solo vienen success y message, por eso token y user son opcionales.
@Serializable
data class AuthResponse(
    val success: Boolean = false,
    val message: String = "",
    val token: String? = null,
    val user: User? = null
)