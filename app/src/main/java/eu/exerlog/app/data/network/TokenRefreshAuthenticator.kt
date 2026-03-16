package eu.exerlog.app.data.network

import com.squareup.moshi.Moshi
import eu.exerlog.app.data.network.dto.RefreshRequest
import eu.exerlog.app.data.repository.TokenRepository
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import javax.inject.Inject
import javax.inject.Provider

class TokenRefreshAuthenticator @Inject constructor(
    private val tokenRepository: TokenRepository,
    // Using Provider to avoid circular dependency with Retrofit/ApiService
    private val apiServiceProvider: Provider<ApiService>
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // If we've already retried, give up
        if (response.request.header("Authorization-Retry") != null) {
            return null
        }

        val newTokens = runBlocking {
            mutex.withLock {
                val currentRefreshToken = tokenRepository.getRefreshToken() ?: return@withLock null

                // Check if another coroutine already refreshed the token while we were waiting
                val currentAccessInHeader = response.request.header("Authorization")
                    ?.removePrefix("Bearer ")
                val storedAccess = tokenRepository.getAccessToken()
                if (storedAccess != null && storedAccess != currentAccessInHeader) {
                    // Token was already refreshed by another request
                    return@withLock storedAccess to currentRefreshToken
                }

                try {
                    val refreshResponse = apiServiceProvider.get()
                        .refresh(RefreshRequest(currentRefreshToken))
                    tokenRepository.saveTokens(
                        refreshResponse.accessToken,
                        refreshResponse.refreshToken
                    )
                    refreshResponse.accessToken to refreshResponse.refreshToken
                } catch (e: Exception) {
                    tokenRepository.clearTokens()
                    null
                }
            }
        }

        return newTokens?.let { (newAccessToken, _) ->
            response.request.newBuilder()
                .header("Authorization", "Bearer $newAccessToken")
                .header("Authorization-Retry", "true")
                .build()
        }
    }

    companion object {
        private val mutex = Mutex()
    }
}
