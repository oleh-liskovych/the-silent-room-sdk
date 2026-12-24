package com.silentroom.sdk.repository

import com.silentroom.sdk.testutil.apiWith
import com.silentroom.sdk.testutil.contactJson
import com.silentroom.sdk.testutil.requestBodyText
import com.silentroom.sdk.testutil.respondJson
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContactRepositoryTest {

    @Test
    fun getContactsParsesContactList() = runTest {
        val repository = ContactRepository(apiWith { request ->
            assertEquals("/api/contacts", request.url.encodedPath)
            respondJson("[${contactJson()}]")
        })

        val contacts = repository.getContacts()

        assertEquals(1, contacts.size)
        assertEquals("friend", contacts.first().contactUsername)
        assertEquals("ACCEPTED", contacts.first().status)
    }

    @Test
    fun getIncomingInvitationsTargetsIncomingPath() = runTest {
        val repository = ContactRepository(apiWith { request ->
            assertEquals("/api/contacts/invitations/incoming", request.url.encodedPath)
            respondJson("[${contactJson(status = "PENDING")}]")
        })

        val invitations = repository.getIncomingInvitations()

        assertEquals("PENDING", invitations.single().status)
    }

    @Test
    fun getOutgoingInvitationsTargetsOutgoingPath() = runTest {
        val repository = ContactRepository(apiWith { request ->
            assertEquals("/api/contacts/invitations/outgoing", request.url.encodedPath)
            respondJson("[]")
        })

        val invitations = repository.getOutgoingInvitations()

        assertTrue(invitations.isEmpty())
    }

    @Test
    fun sendInvitationPostsUsername() = runTest {
        val repository = ContactRepository(apiWith { request ->
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("/api/contacts/invite", request.url.encodedPath)
            assertEquals("""{"username":"friend"}""", requestBodyText(request))
            respondJson(contactJson(status = "PENDING"))
        })

        val contact = repository.sendInvitation("friend")

        assertEquals("PENDING", contact.status)
    }

    @Test
    fun respondToInvitationPostsAcceptance() = runTest {
        val repository = ContactRepository(apiWith { request ->
            assertEquals("/api/contacts/invitations/c1/respond", request.url.encodedPath)
            assertEquals("""{"accept":true}""", requestBodyText(request))
            respondJson(contactJson())
        })

        val contact = repository.respondToInvitation("c1", accept = true)

        assertEquals("ACCEPTED", contact.status)
    }

    @Test
    fun removeContactDeletesById() = runTest {
        var deletedPath: String? = null
        val repository = ContactRepository(apiWith { request ->
            assertEquals(HttpMethod.Delete, request.method)
            deletedPath = request.url.encodedPath
            respondJson("")
        })

        repository.removeContact("c1")

        assertEquals("/api/contacts/c1", deletedPath)
    }
}
