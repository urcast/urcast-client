package com.example.urcast

/**
 * Backend node status semantics.
 *
 * The API returns one of three values:
 *  - "active"   -> the node is online and reporting
 *  - "offline"  -> the node has stopped reporting
 *  - "inactive" -> the node has never sent a reading
 *
 * Only "active" counts as online. "inactive" must never be rendered as online.
 */
enum class NodeStatus(val raw: String, val label: String) {
    ACTIVE("active", "Online"),
    OFFLINE("offline", "Offline"),
    INACTIVE("inactive", "Inactive"),
    UNKNOWN("unknown", "Unknown");

    val isOnline: Boolean get() = this == ACTIVE

    companion object {
        fun from(raw: String?): NodeStatus = when (raw?.trim()?.lowercase()) {
            "active", "online" -> ACTIVE
            "offline" -> OFFLINE
            "inactive" -> INACTIVE
            else -> UNKNOWN
        }
    }
}
