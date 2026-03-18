package eu.exerlog.app.data.network.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FriendshipDto(
    @Json(name = "id") val id: String,
    @Json(name = "requester_id") val requesterId: String,
    @Json(name = "addressee_id") val addresseeId: String,
    @Json(name = "status") val status: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "friend_display_name") val friendDisplayName: String?,
    @Json(name = "friend_email") val friendEmail: String?
)

@JsonClass(generateAdapter = true)
data class SendFriendRequestBody(
    @Json(name = "email") val email: String
)

@JsonClass(generateAdapter = true)
data class UserSearchResultDto(
    @Json(name = "id") val id: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "email") val email: String
)
