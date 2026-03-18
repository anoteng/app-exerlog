package eu.exerlog.app.data.repository

import eu.exerlog.app.data.network.ApiService
import eu.exerlog.app.data.network.dto.LoginRequest
import eu.exerlog.app.data.network.dto.LogoutRequest
import eu.exerlog.app.data.network.dto.PasskeyLoginOptionsRequest
import eu.exerlog.app.data.network.dto.RefreshRequest
import eu.exerlog.app.data.network.dto.RegisterRequest
import eu.exerlog.app.data.network.dto.TokenResponse
import eu.exerlog.app.data.network.dto.UserResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

interface AuthRepository {
    val isLoggedIn: Flow<Boolean>
    suspend fun login(email: String, password: String): Result<UserResponse>
    suspend fun register(email: String, displayName: String, password: String): Result<UserResponse>
    suspend fun logout()
    suspend fun refreshToken(): Result<TokenResponse>
    suspend fun getPasskeyLoginOptions(email: String? = null): Result<String>
    suspend fun verifyPasskeyLogin(credentialJson: String): Result<Unit>
    suspend fun getPasskeyRegisterOptions(): Result<String>
    suspend fun verifyPasskeyRegister(credentialJson: String, deviceName: String?): Result<Unit>
}

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val tokenRepository: TokenRepository
) : AuthRepository {

    private val _isLoggedIn = MutableStateFlow(tokenRepository.getRefreshToken() != null)
    override val isLoggedIn: Flow<Boolean> = _isLoggedIn.asStateFlow()

    override suspend fun login(email: String, password: String): Result<UserResponse> {
        return try {
            val tokenResponse = apiService.login(LoginRequest(email, password))
            tokenRepository.saveTokens(tokenResponse.accessToken, tokenResponse.refreshToken)
            _isLoggedIn.value = true
            val user = apiService.getMe()
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun register(
        email: String,
        displayName: String,
        password: String
    ): Result<UserResponse> {
        return try {
            val tokenResponse = apiService.register(RegisterRequest(email, displayName, password))
            tokenRepository.saveTokens(tokenResponse.accessToken, tokenResponse.refreshToken)
            _isLoggedIn.value = true
            val user = apiService.getMe()
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        try {
            val refreshToken = tokenRepository.getRefreshToken()
            if (refreshToken != null) {
                apiService.logout(LogoutRequest(refreshToken))
            }
        } catch (_: Exception) {
            // Ignore errors on logout — clear tokens regardless
        } finally {
            tokenRepository.clearTokens()
            _isLoggedIn.value = false
        }
    }

    override suspend fun refreshToken(): Result<TokenResponse> {
        return try {
            val refreshToken = tokenRepository.getRefreshToken()
                ?: return Result.failure(IllegalStateException("No refresh token available"))
            val response = apiService.refresh(RefreshRequest(refreshToken))
            tokenRepository.saveTokens(response.accessToken, response.refreshToken)
            Result.success(response)
        } catch (e: Exception) {
            tokenRepository.clearTokens()
            _isLoggedIn.value = false
            Result.failure(e)
        }
    }

    override suspend fun getPasskeyLoginOptions(email: String?): Result<String> {
        return try {
            val body = apiService.getPasskeyLoginOptions(PasskeyLoginOptionsRequest(email))
            Result.success(body.string())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun verifyPasskeyLogin(credentialJson: String): Result<Unit> {
        return try {
            val body = """{"credential":$credentialJson}""".toRequestBody("application/json".toMediaType())
            val response = apiService.verifyPasskeyLogin(body)
            tokenRepository.saveTokens(response.accessToken, response.refreshToken)
            _isLoggedIn.value = true
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPasskeyRegisterOptions(): Result<String> {
        return try {
            val body = apiService.getPasskeyRegisterOptions()
            Result.success(body.string())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun verifyPasskeyRegister(credentialJson: String, deviceName: String?): Result<Unit> {
        return try {
            val deviceNameJson = if (deviceName != null) """"$deviceName"""" else "null"
            val body = """{"credential":$credentialJson,"device_name":$deviceNameJson}"""
                .toRequestBody("application/json".toMediaType())
            apiService.verifyPasskeyRegister(body)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
