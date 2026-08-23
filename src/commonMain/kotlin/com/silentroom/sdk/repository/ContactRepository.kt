package com.silentroom.sdk.repository

import com.silentroom.sdk.api.RestApi
import com.silentroom.sdk.model.Contact
import com.silentroom.sdk.model.InviteRequest
import com.silentroom.sdk.model.RespondInvitationRequest

class ContactRepository(private val api: RestApi) {

    suspend fun getContacts(): List<Contact> = api.getContacts()

    suspend fun getIncomingInvitations(): List<Contact> = api.getIncomingInvitations()

    suspend fun getOutgoingInvitations(): List<Contact> = api.getOutgoingInvitations()

    suspend fun sendInvitation(username: String): Contact =
        api.sendInvitation(InviteRequest(username))

    /** Accepting creates the pair's direct room on the backend. */
    suspend fun respondToInvitation(id: String, accept: Boolean): Contact =
        api.respondToInvitation(id, RespondInvitationRequest(accept))

    suspend fun removeContact(id: String) = api.removeContact(id)
}