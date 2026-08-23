package com.silentroom.sdk.model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: String,
    val username: String,
    val displayName: String,
    val email: String,
    val profilePictureUrl: String? = null,
    val createdAt: String
)

@Serializable
data class TokenResponse(
    val accessToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long
)

@Serializable
data class Contact(
    val id: String,
    val userId: String,
    val contactId: String,
    val contactUsername: String,
    val contactDisplayName: String,
    val contactProfilePictureUrl: String? = null,
    val status: String,
    val createdAt: String
)

@Serializable
data class Room(
    val id: String,
    val name: String? = null,
    val isGroup: Boolean,
    val members: List<RoomMember>,
    val lastMessage: Message? = null,
    val createdAt: String
)

@Serializable
data class RoomMember(
    val userId: String,
    val username: String,
    val displayName: String,
    val profilePictureUrl: String? = null
)

@Serializable
data class Message(
    val id: String,
    val roomId: String,
    val senderId: String,
    val senderUsername: String,
    val senderDisplayName: String,
    val content: String,
    val messageType: String = "TEXT",
    val status: String,
    val createdAt: String
)

@Serializable
data class MessagePage(
    val messages: List<Message>,
    val page: Int,
    val pageSize: Int,
    val totalPages: Int,
    val totalCount: Long
)

// Request models
@Serializable
data class CreateUserRequest(
    val username: String,
    val displayName: String,
    val email: String,
    val password: String
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class UpdateUserRequest(
    val displayName: String? = null,
    val email: String? = null,
    val password: String? = null
)

@Serializable
data class InviteRequest(
    val username: String
)

@Serializable
data class RespondInvitationRequest(
    val accept: Boolean
)
