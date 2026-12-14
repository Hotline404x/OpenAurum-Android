package io.github.hotline404x.openaurum

internal enum class LinkState { DEMO, DETECTED, REQUESTING, DENIED, AUTHORIZED, BUSY, FAILED, VERIFIED, APPLIED }

internal fun linkState(
    demo: Boolean, granted: Boolean, pending: Boolean, denied: Boolean, busy: Boolean,
    failed: Boolean, verified: Boolean, applied: Boolean
): LinkState = when {
    demo -> LinkState.DEMO
    !granted && pending -> LinkState.REQUESTING
    !granted && denied -> LinkState.DENIED
    !granted -> LinkState.DETECTED
    busy -> LinkState.BUSY
    failed -> LinkState.FAILED
    applied -> LinkState.APPLIED
    verified -> LinkState.VERIFIED
    else -> LinkState.AUTHORIZED
}

// OpenAurum protocol.py, Keyboard.current_mode(). Read only, never retry a write.
internal fun confirmedMode(exchange: (ByteArray, Int) -> ByteArray): Int {
    val reply = exchange(Protocol.currentMode(), 0x0a)
    require(Protocol.matches(reply, 0x0a) && reply.size >= 8) { "HID 06 0A" }
    return (reply[7].toInt() and 255).also { require(it in modes.indices) { "HID mode $it" } }
}

internal fun readFirmware(exchange: (ByteArray, Int) -> ByteArray): Int {
    val reply = exchange(Protocol.info(), 0x05)
    require(Protocol.matches(reply, 0x05) && reply.size >= 19) { "HID 06 05" }
    return (reply[9].toInt() and 255) or ((reply[10].toInt() and 255) shl 8)
}
