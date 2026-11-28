package tech.darkx.remote.data

/** A TV on the local network. [host] doubles as the unique id. */
data class TvDevice(val host: String, val name: String, val type: String)

enum class LinkState { UNKNOWN, CHECKING, READY, NEEDS_PAIRING, OFFLINE }
