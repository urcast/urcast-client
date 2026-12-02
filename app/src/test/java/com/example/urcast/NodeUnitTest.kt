package com.example.urcast

import com.example.urcast.data.remote.dto.NodeDto
import com.example.urcast.data.remote.dto.UpdateNodeRequest
import org.junit.Assert.assertEquals
import org.junit.Test

class NodeUnitTest {

    @Test
    fun testUpdateNodeRequestCreation() {
        val request = UpdateNodeRequest(
            node_name = "Updated Station",
            latitude = 53.3498,
            longitude = -6.2603,
            location_name = "Dublin City Center",
            status = "Active"
        )

        assertEquals("Updated Station", request.node_name)
        assertEquals(53.3498, request.latitude, 0.0001)
        assertEquals(-6.2603, request.longitude, 0.0001)
        assertEquals("Dublin City Center", request.location_name)
        assertEquals("Active", request.status)
    }

    @Test
    fun testNodeOwnershipMatching() {
        val node = NodeDto(
            node_name = "Test Node",
            latitude = 54.0,
            longitude = -6.4,
            location_name = "Dundalk",
            node_id = 101,
            user_id = 42,
            status = "Online",
            installed_at = "2024-01-01",
            last_seen = "2024-01-02"
        )

        val currentUserId = 42
        val isOwner = (node.user_id == currentUserId)
        assertEquals(true, isOwner)

        val otherUserId = 99
        val isOtherOwner = (node.user_id == otherUserId)
        assertEquals(false, isOtherOwner)
    }
}
