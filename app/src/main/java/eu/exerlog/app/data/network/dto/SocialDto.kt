package eu.exerlog.app.data.network.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FriendDto(
    @Json(name = "id") val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "email") val email: String,
    @Json(name = "since") val since: String
)

@JsonClass(generateAdapter = true)
data class FriendRequestDto(
    @Json(name = "id") val id: String,
    @Json(name = "from_user_id") val fromUserId: String,
    @Json(name = "from_display_name") val fromDisplayName: String,
    @Json(name = "from_email") val fromEmail: String,
    @Json(name = "created_at") val createdAt: String
)

@JsonClass(generateAdapter = true)
data class SendFriendRequestRequest(
    @Json(name = "target_user_id") val targetUserId: String
)

@JsonClass(generateAdapter = true)
data class UserSearchResultDto(
    @Json(name = "id") val id: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "email") val email: String
)
