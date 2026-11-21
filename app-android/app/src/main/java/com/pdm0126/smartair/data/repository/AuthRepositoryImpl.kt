package com.pdm0126.smartair.data.repository

import com.pdm0126.smartair.data.api.ApiService
import com.pdm0126.smartair.data.local.SessionManager
import com.pdm0126.smartair.model.AuthResponse
import com.pdm0126.smartair.model.LoginRequest
import com.pdm0126.smartair.model.RegisterRequest
import com.pdm0126.smartair.model.User
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AuthRepositoryImpl(
    private val api: ApiService,
    private val session: SessionManager
) : AuthRepository {

    override val token: Flow<String?> = session.token

    override val isLoggedIn: Flow<Boolean> = session.token.map { !it.isNullOrBlank() }

    override val currentUser: Flow<User?> = session.user

    override suspend fun register(
        name: String,
        email: String,
        password: String
    ): Result<User> = authenticate {
        api.register(RegisterRequest(name.trim(), email.trim(), password))
    }

    override suspend fun login(
        email: String,
        password: String
    ): Result<User> = authenticate {
        api.login(LoginRequest(email.trim(), password))
    }

    override suspend fun logout() {
        session.clearSession()
    }

    // Llama al backend y, si todo sale bien, guarda token y usuario en DataStore
    private suspend fun authenticate(call: suspend () -> AuthResponse): Result<User> {
        return try {
            val response = call()
            val token = response.token
            val user = response.user

            if (response.success && token != null && user != null) {
                session.saveSession(token, user)
                Result.success(user)
            } else {
                Result.failure(
                    Exception(response.message.ifBlank { "No se pudo completar la solicitud" })
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                Exception("No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.")
            )
        }
    }
}