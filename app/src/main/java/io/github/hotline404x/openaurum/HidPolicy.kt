package io.github.hotline404x.openaurum

// Only for the unique 36ae:fe9c device, after selecting HID interface 2, alt 0.
internal data class EndpointSpec(val address: Int, val type: Int, val size: Int)
internal data class HidRoute(val input: Int, val output: Int?) {
    val method get() = if (output == null) "SET_REPORT(Output) + INT IN" else "INT OUT + INT IN"
}

internal fun hidRoute(endpoints: List<EndpointSpec>): HidRoute? {
    if (endpoints.size !in 1..2 || endpoints.any {
            it.size != Protocol.REPORT_SIZE || it.type != 3 || it.address and 15 == 0
        }) return null
    val input = endpoints.singleOrNull { it.address and 128 != 0 } ?: return null
    val output = endpoints.singleOrNull { it.address and 128 == 0 }
    return HidRoute(input.address, output?.address)
}

// USB HID 1.11 §7.2.2. Linux hidraw falls back to this Output report when
// usbhid_output_report returns -ENOSYS (no interrupt OUT). Not a Feature report.
internal object OutputReport {
    const val REQUEST_TYPE = 0x21
    const val SET_REPORT = 0x09
    const val VALUE = 0x0200
}

internal fun responseFor(packet: ByteArray, reply: ByteArray): Boolean {
    val code = packet[1].toInt() and 255
    if (!Protocol.matches(reply, code)) return false
    return when (code) {
        0x13, 0x14 -> reply.size >= 5 && reply[3] == packet[3] && reply[4] == packet[4]
        0x16 -> reply.size >= 16 && reply[7] == packet[7]
        0x05 -> reply.size >= 19
        0x0a -> reply.size >= 8
        0x0b -> reply.size >= 16
        else -> false
    }
}

internal fun ByteArray.hex(): String = joinToString(" ") {
    (it.toInt() and 255).toString(16).padStart(2, '0').uppercase()
}

internal enum class Probe(val br: String, val en: String, val light: Lighting? = null) {
    PERMISSION("Verificar permissão", "Check permission"),
    OPEN("Abrir conexão USB", "Open USB connection"),
    CLAIM("Verificar interface 2", "Check interface 2"),
    INFO("Ler firmware e modo", "Read firmware and mode"),
    RED("Vermelho", "Red", Lighting(color = 0xff0000)),
    GREEN("Verde", "Green", Lighting(color = 0x00ff00)),
    BLUE("Azul", "Blue", Lighting(color = 0x0000ff)),
    WHITE("Branco", "White", Lighting(color = 0xffffff)),
    BREATH("Respiração vermelha", "Red breathing", Lighting(mode = 2, color = 0xff0000))
}

internal fun verifySettings(sent: ByteArray, stored: ByteArray): Boolean {
    if (sent.size != 64 || sent[1].toInt() != 11 || !Protocol.matches(stored, 22) || stored.size < 16) return false
    if (sent[7] != stored[7]) return false
    if (sent[7].toInt() in listOf(0, 16)) return true // mode only; the per-key table is checked separately
    if (sent[11] != stored[11] || sent[9] != stored[9]) return false
    // XX is normalized by firmware. BR has no effect in mono and HSV is ignored in RGB.
    return if (sent[11].toInt() == 1) (13..15).all { stored[it] == sent[it] }
    else stored[8] == sent[8]
}
