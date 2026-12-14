package io.github.hotline404x.openaurum

// Android's input IDs are not USB addresses. Never persist a grant across attachments.
internal data class Attachment(val name: String, val id: Int, val revision: Int)

internal enum class ClaimPlan { NORMAL, READ_TRIAL, VERIFIED }

internal class InterfaceAccess {
    private var offered: Attachment? = null
    private var readable: Attachment? = null
    private var verified: Attachment? = null

    fun reset() {
        offered = null
        verified = null
        readable = null
    }

    fun blocked(target: Attachment) {
        reset()
        offered = target
    }

    fun canTest(target: Attachment) = offered == target
    fun canWrite(target: Attachment) = readable == target
    fun active(target: Attachment) = verified == target

    // The confirmation for a trial can only authorize INFO. A later write needs
    // its own confirmation, checked by the controller against the same attachment.
    fun plan(target: Attachment, trial: Boolean, test: Probe?, writing: Boolean): ClaimPlan {
        if (trial) {
            require(canTest(target) && test == Probe.INFO && !writing)
            offered = null
            return ClaimPlan.READ_TRIAL
        }
        if (writing) require(canWrite(target))
        return if (active(target) && (writing || test == Probe.INFO || test == Probe.CLAIM))
            ClaimPlan.VERIFIED else ClaimPlan.NORMAL
    }

    fun readCompleted(target: Attachment, plan: ClaimPlan, usedFallback: Boolean) {
        readable = target
        if (plan == ClaimPlan.READ_TRIAL && usedFallback) verified = target
        if (offered == target) offered = null
    }
}

internal data class InterfaceSpec(
    val id: Int, val alt: Int, val type: Int, val subclass: Int, val protocol: Int,
    val endpoints: List<EndpointSpec>
)

// Do not detach a boot interface, an ambiguous alternate or a shared endpoint.
internal fun eligibleForTrial(vid: Int, pid: Int, configs: Int, interfaces: List<InterfaceSpec>): Boolean {
    if (!matchesV60(vid, pid) || configs != 1) return false
    val config = interfaces.singleOrNull { it.id == Protocol.INTERFACE_ID } ?: return false
    if (config.alt != 0 || config.type != 3 || config.subclass != 0 || config.protocol != 0) return false
    if (hidRoute(config.endpoints) == null) return false
    val others = interfaces.filter { it.id != config.id }
    if (others.none { it.id in 0..1 && it.type == 3 && it.subclass == 1 && it.protocol == 1 }) return false
    return config.endpoints.all { ep ->
        ep.address in 1..255 && ep.address and 0x70 == 0 &&
            others.none { other -> other.endpoints.any { it.address == ep.address } }
    }
}

internal enum class ClaimResult { NORMAL, EXCLUSIVE, BLOCKED, REFUSED }

// Exactly one optional fallback before any HID traffic. Never retry a transfer here.
internal fun claimConfiguration(plan: ClaimPlan, eligible: Boolean, claim: (Boolean) -> Boolean): ClaimResult {
    if (claim(false)) return ClaimResult.NORMAL
    if (!eligible || plan == ClaimPlan.NORMAL) return ClaimResult.BLOCKED
    return if (claim(true)) ClaimResult.EXCLUSIVE else ClaimResult.REFUSED
}

// Never carry permission for an automatic trial over to a probe, write or new device.
internal fun retryConnection(request: Attachment?, device: Attachment, test: Probe?, writing: Boolean,
    trial: Boolean, blockedBeforeTransfer: Boolean, generation: Int, demo: Boolean): Boolean =
    request == device && test == Probe.INFO && !writing && !trial && blockedBeforeTransfer &&
        device.revision == generation && !demo
