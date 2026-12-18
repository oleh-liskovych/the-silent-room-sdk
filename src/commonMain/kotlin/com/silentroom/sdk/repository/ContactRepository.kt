package com.silentroom.sdk.repository

import com.silentroom.sdk.api.SilentRoomApi
import com.silentroom.sdk.model.Contact
import com.silentroom.sdk.model.InvitationResponse
import com.silentroom.sdk.model.InviteRequest

class ContactRepository(private val api: SilentRoomApi) {

    suspend fun getContacts(): List<Contact> = api.getContacts()

    suspend fun getIncomingInvitations(): List<Contact> = api.getIncomingInvitations()

    suspend fun getOutgoingInvitations(): List<Contact> = api.getOutgoingInvitations()

    suspend fun sendInvitation(username: String): Contact =
        api.sendInvitation(InviteRequest(username))

    suspend fun respondToInvitation(id: String, accept: Boolean): Contact =
        api.respondToInvitation(id, InvitationResponse(accept))

    suspend fun removeContact(id: String) = api.removeContact(id)
}
