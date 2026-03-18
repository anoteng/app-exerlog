package eu.exerlog.app.data.network

import eu.exerlog.app.data.network.dto.AddSetRequest
import eu.exerlog.app.data.network.dto.CategoryDto
import eu.exerlog.app.data.network.dto.CreateExerciseRequest
import eu.exerlog.app.data.network.dto.CreateProgrammeRequest
import eu.exerlog.app.data.network.dto.ExerciseDto
import eu.exerlog.app.data.network.dto.ExerciseHistoryItemDto
import eu.exerlog.app.data.network.dto.ForgotPasswordRequest
import eu.exerlog.app.data.network.dto.PasskeyLoginOptionsRequest
import eu.exerlog.app.data.network.dto.FriendDto
import eu.exerlog.app.data.network.dto.FriendRequestDto
import eu.exerlog.app.data.network.dto.LoginRequest
import eu.exerlog.app.data.network.dto.LogoutRequest
import eu.exerlog.app.data.network.dto.MuscleGroupDto
import eu.exerlog.app.data.network.dto.PaginatedExerciseResponse
import eu.exerlog.app.data.network.dto.PaginatedProgrammeResponse
import eu.exerlog.app.data.network.dto.PaginatedWorkoutResponse
import eu.exerlog.app.data.network.dto.ProgrammeDto
import eu.exerlog.app.data.network.dto.ProgrammeShareDto
import eu.exerlog.app.data.network.dto.RefreshRequest
import eu.exerlog.app.data.network.dto.RegisterRequest
import eu.exerlog.app.data.network.dto.ResetPasswordRequest
import eu.exerlog.app.data.network.dto.SendFriendRequestRequest
import eu.exerlog.app.data.network.dto.ShareProgrammeRequest
import eu.exerlog.app.data.network.dto.StartWorkoutRequest
import eu.exerlog.app.data.network.dto.TokenResponse
import eu.exerlog.app.data.network.dto.UpdateSetRequest
import eu.exerlog.app.data.network.dto.UpdateWorkoutRequest
import eu.exerlog.app.data.network.dto.PasskeyDto
import eu.exerlog.app.data.network.dto.UserResponse
import eu.exerlog.app.data.network.dto.UserSearchResultDto
import eu.exerlog.app.data.network.dto.WeightSuggestionDto
import eu.exerlog.app.data.network.dto.WorkoutDto
import eu.exerlog.app.data.network.dto.WorkoutSetDto
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // ─── Auth ────────────────────────────────────────────────────────────────

    @POST("v1/auth/login")
    suspend fun login(@Body request: LoginRequest): TokenResponse

    @POST("v1/auth/register")
    suspend fun register(@Body request: RegisterRequest): TokenResponse

    @POST("v1/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): TokenResponse

    @POST("v1/auth/logout")
    suspend fun logout(@Body request: LogoutRequest): Response<Unit>

    @POST("v1/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<Unit>

    @POST("v1/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<Unit>

    @POST("v1/auth/passkey/login/options")
    suspend fun getPasskeyLoginOptions(@Body request: PasskeyLoginOptionsRequest): ResponseBody

    @POST("v1/auth/passkey/login/verify")
    suspend fun verifyPasskeyLogin(@Body body: RequestBody): TokenResponse

    @POST("v1/auth/passkey/register/options")
    suspend fun getPasskeyRegisterOptions(): ResponseBody

    @POST("v1/auth/passkey/register/verify")
    suspend fun verifyPasskeyRegister(@Body body: RequestBody): ResponseBody

    // ─── User ─────────────────────────────────────────────────────────────────

    @GET("v1/users/me")
    suspend fun getMe(): UserResponse

    @PATCH("v1/users/me")
    suspend fun updateMe(@Body body: Map<String, String>): UserResponse

    @POST("v1/users/me/change-password")
    suspend fun changePassword(@Body body: Map<String, String>): Response<Unit>

    @GET("v1/users/me/passkeys")
    suspend fun listPasskeys(): List<PasskeyDto>

    @DELETE("v1/users/me/passkeys/{id}")
    suspend fun deletePasskey(@Path("id") id: String): Response<Unit>

    // ─── Exercises ────────────────────────────────────────────────────────────

    @GET("v1/exercises/categories")
    suspend fun getCategories(): List<CategoryDto>

    @GET("v1/exercises/muscle-groups")
    suspend fun getMuscleGroups(): List<MuscleGroupDto>

    @GET("v1/exercises/")
    suspend fun getExercises(
        @Query("search") search: String? = null,
        @Query("category_id") categoryId: String? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 50
    ): PaginatedExerciseResponse

    @POST("v1/exercises")
    suspend fun createExercise(@Body request: CreateExerciseRequest): ExerciseDto

    // ─── Programmes ───────────────────────────────────────────────────────────

    @GET("v1/programmes/")
    suspend fun getProgrammes(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 50
    ): PaginatedProgrammeResponse

    @GET("v1/programmes/{id}")
    suspend fun getProgramme(@Path("id") id: String): ProgrammeDto

    @POST("v1/programmes")
    suspend fun createProgramme(@Body request: CreateProgrammeRequest): ProgrammeDto

    @PUT("v1/programmes/{id}")
    suspend fun updateProgramme(
        @Path("id") id: String,
        @Body request: CreateProgrammeRequest
    ): ProgrammeDto

    @DELETE("v1/programmes/{id}")
    suspend fun deleteProgramme(@Path("id") id: String): Response<Unit>

    @POST("v1/programmes/{id}/share")
    suspend fun shareProgramme(
        @Path("id") id: String,
        @Body request: ShareProgrammeRequest
    ): Response<Unit>

    @GET("v1/programmes/shared-with-me")
    suspend fun getSharedWithMe(): List<ProgrammeShareDto>

    @POST("v1/programmes/shares/{shareId}/accept")
    suspend fun acceptShare(@Path("shareId") shareId: String): Response<Unit>

    @POST("v1/programmes/shares/{shareId}/decline")
    suspend fun declineShare(@Path("shareId") shareId: String): Response<Unit>

    // ─── Workouts ─────────────────────────────────────────────────────────────

    @POST("v1/workouts")
    suspend fun startWorkout(@Body request: StartWorkoutRequest): WorkoutDto

    @GET("v1/workouts/{id}")
    suspend fun getWorkout(@Path("id") id: String): WorkoutDto

    @GET("v1/workouts/")
    suspend fun listWorkouts(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): PaginatedWorkoutResponse

    @PATCH("v1/workouts/{id}")
    suspend fun updateWorkout(
        @Path("id") id: String,
        @Body request: UpdateWorkoutRequest
    ): WorkoutDto

    @DELETE("v1/workouts/{id}")
    suspend fun deleteWorkout(@Path("id") id: String): Response<Unit>

    @POST("v1/workouts/{id}/sets")
    suspend fun addSet(
        @Path("id") workoutId: String,
        @Body request: AddSetRequest
    ): WorkoutSetDto

    @PATCH("v1/workouts/{workoutId}/sets/{setId}")
    suspend fun updateSet(
        @Path("workoutId") workoutId: String,
        @Path("setId") setId: String,
        @Body request: UpdateSetRequest
    ): WorkoutSetDto

    @DELETE("v1/workouts/{workoutId}/sets/{setId}")
    suspend fun deleteSet(
        @Path("workoutId") workoutId: String,
        @Path("setId") setId: String
    ): Response<Unit>

    @DELETE("v1/workouts/{workoutId}/exercises/{exerciseId}")
    suspend fun deleteExercise(
        @Path("workoutId") workoutId: String,
        @Path("exerciseId") exerciseId: String
    ): Response<Unit>

    @GET("v1/workouts/suggestions/{exerciseId}")
    suspend fun getSuggestion(@Path("exerciseId") exerciseId: String): WeightSuggestionDto

    @GET("v1/workouts/history/{exerciseId}")
    suspend fun getExerciseHistory(
        @Path("exerciseId") exerciseId: String,
        @Query("limit") limit: Int = 10
    ): List<ExerciseHistoryItemDto>

    // ─── Social ───────────────────────────────────────────────────────────────

    @GET("v1/social/friends")
    suspend fun getFriends(): List<FriendDto>

    @GET("v1/social/friend-requests")
    suspend fun getFriendRequests(): List<FriendRequestDto>

    @POST("v1/social/friend-requests")
    suspend fun sendFriendRequest(@Body request: SendFriendRequestRequest): Response<Unit>

    @POST("v1/social/friend-requests/{requestId}/accept")
    suspend fun acceptFriend(@Path("requestId") requestId: String): Response<Unit>

    @POST("v1/social/friend-requests/{requestId}/decline")
    suspend fun declineFriend(@Path("requestId") requestId: String): Response<Unit>

    @DELETE("v1/social/friends/{friendId}")
    suspend fun removeFriend(@Path("friendId") friendId: String): Response<Unit>

    @GET("v1/social/search")
    suspend fun searchUsers(@Query("query") query: String): List<UserSearchResultDto>
}
