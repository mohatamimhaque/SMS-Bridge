package com.mohatamim.smsbridge

import com.mohatamim.smsbridge.data.inbox.DeviceSmsMessage
import com.mohatamim.smsbridge.ui.inbox.SmsInboxUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsInboxUiStateTest {

    private val sampleMessages = listOf(
        DeviceSmsMessage(id = 1L, sender = "+15550001", body = "Older from Alice", receivedAt = 1_000L, simSlot = 1),
        DeviceSmsMessage(id = 2L, sender = " +15550001 ", body = "Newer from Alice", receivedAt = 3_000L, simSlot = 1),
        DeviceSmsMessage(id = 3L, sender = "+15550002", body = "Hello from Bob", receivedAt = 2_000L, simSlot = 2)
    )

    @Test
    fun `senderGroups groups normalized senders sorted by latest message`() {
        val state = SmsInboxUiState(allMessages = sampleMessages)

        val groups = state.senderGroups
        assertEquals(2, groups.size)
        assertEquals("+15550001", groups[0].key)
        assertEquals(2, groups[0].count)
        assertEquals(2L, groups[0].latestMessage.id)
        assertEquals("+15550002", groups[1].key)
        assertEquals(1, groups[1].count)
    }

    @Test
    fun `visibleSelectableMessageIds and allVisibleSelected scope to active sender thread`() {
        val inThread = SmsInboxUiState(
            allMessages = sampleMessages,
            selectedSenderKey = "+15550001",
            isSelectionMode = true,
            selectedMessageIds = setOf(1L)
        )

        assertEquals(setOf(1L, 2L), inThread.visibleSelectableMessageIds)
        assertFalse(inThread.allVisibleSelected)

        val allThreadSelected = inThread.copy(selectedMessageIds = setOf(1L, 2L))
        assertTrue(allThreadSelected.allVisibleSelected)
    }

    @Test
    fun `allVisibleSelected on sender list tracks all matching groups`() {
        val state = SmsInboxUiState(
            allMessages = sampleMessages,
            isSelectionMode = true,
            searchQuery = "Alice",
            selectedMessageIds = setOf(1L, 2L)
        )

        assertEquals(setOf(1L, 2L), state.visibleSelectableMessageIds)
        assertTrue(state.allVisibleSelected)
    }
}
