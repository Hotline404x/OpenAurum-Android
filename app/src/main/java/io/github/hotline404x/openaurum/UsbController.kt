package io.github.hotline404x.openaurum

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Parcelable
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class UsbController(private val context: Context, private val changed: () -> Unit) {
    private val usb = context.getSystemService(UsbManager::class.java)
    private val worker = Executors.newSingleThreadExecutor()
    private val journal = UsbJournal(context.getString(R.string.started))
    private val actionPermission = "${context.packageName}.USB_PERMISSION"
    private var pendingDevice: Attachment? = null
    private var connectionRequest: Attachment? = null
    private val permissionTimeout = Runnable {
        if (pendingDevice != null) {
            pendingDevice = null
            connectionRequest = null
            failure = t("Tempo de autorização esgotado", "Permission timed out")
            record(failure!!)
        }
    }
    var receipt = 0
        private set
    var writing = false
        private set

    // Connect grants one read-only retry on the exact V60 selected by the user.
    internal fun connect(expectedRevision: Int, expectedId: Int?, allowExclusive: Boolean) {
        if (busy || requesting || demo) return
        val current = aurum
        if (current == null || current.deviceId != expectedId || revision != expectedRevision) {
            failure = context.getString(R.string.no_keyboard)
            record(failure!!)
            return
        }
        access.reset()
        applied = null
        askVisual = false
        denied = false
        failure = null
        connectionRequest = current.attachment().takeIf { allowExclusive }
        requestPermission(current)
    }

    fun disconnect() {
        if (busy) return
        generation++
        requestId++
        connectionRequest = null
        pendingDevice = null
        handler.removeCallbacks(permissionTimeout)
        access.reset()
        askVisual = false
        failure = null
        denied = false
        applied = null
        firmware = null
        activeMode = null
        result = ""
        record("USB Host • session ended")
    }
    private var requestId = 0
    private val pt get() = context.resources.configuration.locales[0].language == "pt"
    private fun t(br: String, en: String) = if (pt) br else en
    @Volatile var result = ""
        private set
    @Volatile var askVisual = false
        private set
    val revision get() = generation
    private val access = InterfaceAccess()
    var offerNumber = 0
        private set
    var lastExclusive = ""
        private set
    internal fun canWrite(device: UsbDevice) = !demo && access.canWrite(device.attachment())
    private fun UsbDevice.attachment() = Attachment(deviceName, deviceId, revision)
    internal fun canTestExclusive(device: UsbDevice) = access.canTest(device.attachment())
    internal fun exclusive(device: UsbDevice) = access.active(device.attachment())

    internal fun disableExclusive() {
        if (busy) return
        access.reset()
        result = t("Acesso exclusivo desativado. Teste a conexão.", "Exclusive access disabled. Test the connection.")
        record("USB Host • claim(false) only")
    }

    internal fun testExclusive(expectedRevision: Int, expectedId: Int?) {
        execute(Probe.INFO, null, expectedRevision, expectedId, trial = true)
    }

    fun visual(yes: Boolean) {
        if (!askVisual) return
        askVisual = false
        result += if (yes) t(" • LEDs confirmados pelo usuário", " • User confirmed LEDs")
            else t(" • Usuário não viu o efeito", " • User did not see effect")
        record(result)
    }
    val requesting: Boolean get() = pendingDevice != null
    @Volatile var firmware: Int? = null
        private set
    @Volatile var activeMode: Int? = null
        private set
    @Volatile private var generation = 0
    @Volatile var busy = false
        private set
    @Volatile var demo = false
        private set
    @Volatile var denied = false
        private set
    @Volatile var failure: String? = null
        private set
    @Volatile var applied: Lighting? = null
        private set

    fun demo(enabled: Boolean) {
        if (busy) return
        if (enabled && !demo) disconnect()
        demo = enabled
        changed()
    }

    fun clear() {
        result = ""
        failure = null
        lastExclusive = ""
        journal.clear()
        changed()
    }

    fun resumePermission() {
        val pending = pendingDevice ?: return
        val current = aurum ?: return
        if (current.attachment() == pending && usb.hasPermission(current)) finishPermission()
    }

    private fun finishPermission() {
        val pending = pendingDevice ?: return
        pendingDevice = null
        handler.removeCallbacks(permissionTimeout)
        val current = aurum
        if (current == null || current.attachment() != pending || demo) {
            connectionRequest = null
            record(context.getString(R.string.disconnected_log))
            return
        }
        // Android's actual grant for the currently connected V60 is authoritative.
        denied = !usb.hasPermission(current)
        if (denied) { access.reset(); connectionRequest = null }
        record(context.getString(if (denied) R.string.permission_denied else R.string.permission_granted))
        result = context.getString(if (denied) R.string.permission_denied else R.string.permission_granted)
        if (!denied) execute(Probe.INFO, null, revision, current.deviceId)
    }

    fun refresh() {
        resumePermission()
        record("Android API " + Build.VERSION.SDK_INT + " • USB: " + devices.size)
        changed()
    }

    fun report(inputV60: Boolean) = buildString {
        val snapshot = devices
        appendLine("InputDevice V60=$inputV60 | UsbManager V60=${snapshot.count { it.isV60() }}")
        val exclusive = snapshot.singleOrNull { it.isV60() }?.let { exclusive(it) } == true
        appendLine("USB Host • HID interface 2 • exclusive fallback=$exclusive • 64 B • report ID absent")
        appendLine("WebHID reference: 36AE:FE9C FF00:0002 • Output ID 0")
        appendLine("Last exclusive test=$lastExclusive")
        appendLine("Result=$result | Error=$failure | Busy=$busy")
        appendLine("OpenAurum ${BuildConfig.VERSION_NAME} | API " + Build.VERSION.SDK_INT)
        appendLine("USB Host: " + context.packageManager.hasSystemFeature("android.hardware.usb.host"))
        appendLine("Demo: $demo | 36AE:FE9C | devices: " + snapshot.size)
        snapshot.forEach {
            // Do not include identifying strings from unrelated phones or peripherals.
            appendLine(describe(it, includeNames = it.isV60()))
            appendLine("Permission: " + usb.hasPermission(it))
        }
        append(log)
    }

    val lastCommand get() = journal.lastCommand
    val recent: String get() = journal.recent
    val log: String get() = journal.log
    val devices: List<UsbDevice> get() = usb.deviceList.values.sortedBy { it.deviceName }
    val aurum: UsbDevice? get() = devices.singleOrNull { it.isV60() }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val settle = Runnable { changed() }
    private fun topologyChanged(device: UsbDevice?) {
        if (device == null || device.isV60()) {
            generation++
            handler.removeCallbacks(permissionTimeout)
            connectionRequest = null
            lastExclusive = ""
            access.reset()
            result = ""
            askVisual = false
            denied = false
            failure = null
            applied = null
            firmware = null
            activeMode = null
            pendingDevice = null
        }
        handler.removeCallbacks(settle)
        handler.postDelayed(settle, 850)
        changed()
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val device = intent.device()
            when (intent.action) {
                actionPermission -> {
                    if (intent.getIntExtra("requestId", -1) == requestId) finishPermission()
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    topologyChanged(device)
                    record(context.getString(R.string.connected_log))
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    topologyChanged(device)
                    record(context.getString(R.string.disconnected_log))
                    changed()
                }
            }
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(actionPermission)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        changed()
    }

    fun hasPermission(device: UsbDevice) = usb.hasPermission(device)

    private fun requestPermission(device: UsbDevice) {
        if (usb.hasPermission(device)) {
            pendingDevice = null
            return execute(Probe.INFO, null, revision, device.deviceId)
        }
        failure = null
        denied = false
        access.reset()
        pendingDevice = device.attachment()
        handler.postDelayed(permissionTimeout, 45000)
        requestId++
        val intent = Intent(actionPermission).setPackage(context.packageName).putExtra("requestId", requestId)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT
        try {
            usb.requestPermission(device, PendingIntent.getBroadcast(context, requestId, intent, flags))
        } catch (e: Exception) {
            pendingDevice = null
            handler.removeCallbacks(permissionTimeout)
            connectionRequest = null
            failure = e.javaClass.simpleName
            return record(context.getString(R.string.error_log, failure))
        }
        record(context.getString(R.string.permission_requested))
    }

    fun describe(device: UsbDevice, includeNames: Boolean = true): String = buildString {
        val pt = context.resources.configuration.locales[0].language == "pt"
        appendLine(if (device.isV60()) "Aurum V60" else device.roles().label(pt))
        appendLine("VID %04X / PID %04X".format(device.vendorId, device.productId))
        appendLine("${context.getString(R.string.device_id)}: ${device.deviceId}")
        if (includeNames) {
            appendLine("${context.getString(R.string.manufacturer)}: ${runCatching { device.manufacturerName }.getOrNull() ?: "—"}")
            appendLine("${context.getString(R.string.product)}: ${runCatching { device.productName }.getOrNull() ?: "—"}")
        }
        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            appendLine("\nInterface ${iface.id} · class ${iface.interfaceClass} · subclass ${iface.interfaceSubclass} · protocol ${iface.interfaceProtocol}")
            for (j in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(j)
                val direction = if (ep.direction == UsbConstants.USB_DIR_IN) "IN" else "OUT"
                appendLine("  Endpoint 0x%02X · %s · type %d · max %d · interval %d".format(ep.address, direction, ep.type, ep.maxPacketSize, ep.interval))
            }
        }
    }

    fun readInfo() = probe(Probe.INFO)

    internal fun probe(test: Probe) {
        require(test.light == null)
        execute(test, null, revision)
    }

    internal fun apply(light: Lighting, expectedRevision: Int, expectedId: Int?, test: Probe? = null) {
        if (light.previewOnly) return
        require(test == null || test.light == light)
        execute(test, light, expectedRevision, expectedId)
    }

    private fun execute(test: Probe?, light: Lighting?, expectedGeneration: Int, expectedId: Int? = null, trial: Boolean = false) {
        if (busy || requesting) return
        val requested = connectionRequest
        connectionRequest = null
        val title = test?.let { t(it.br, it.en) } ?: effectName(requireNotNull(light).mode, pt)
        fun stop(message: String) {
            result = "$title • $message"
            if (light != null || test == Probe.INFO) {
                failure = result
                applied = null
                access.reset()
            }
            record(result)
        }
        if (demo) return stop(t("Demonstração ativa", "Demo enabled"))
        if (generation != expectedGeneration) return stop(context.getString(R.string.disconnected_log))
        val device = aurum ?: return stop(t("É necessário um único V60 no USB", "Exactly one USB V60 required"))
        if ((light != null || trial || expectedId != null) && device.deviceId != expectedId) return stop(context.getString(R.string.disconnected_log))
        askVisual = false
        failure = null
        val granted = usb.hasPermission(device)
        trace("BEGIN $title • UsbManager 36AE:FE9C id=${device.deviceId} hasPermission=$granted")
        if (!granted) {
            access.reset()
            return stop(context.getString(R.string.need_permission))
        }
        val attachment = device.attachment()
        if (trial && !access.canTest(attachment)) return stop(context.getString(R.string.disconnected_log))
        if (light != null && !access.canWrite(attachment)) return stop(
            t("Leia firmware e modo antes de aplicar.", "Read firmware and mode before applying."))
        val plan = access.plan(attachment, trial, test, light != null)
        if (trial) {
            lastExclusive = ""
            trace("READ_TRIAL confirmed • 06 05 + 06 0A only")
        }
        if (test == Probe.PERMISSION) return stop(context.getString(R.string.permission_granted))
        pendingDevice = null
        denied = false
        writing = light != null
        busy = true
        failure = null
        if (light != null || test == Probe.INFO) applied = null
        result = "$title …"
        changed()
        worker.execute {
            var stage = "UsbManager"
            fun connected() {
                check(expectedGeneration == generation && !demo) { context.getString(R.string.disconnected_log) }
            }
            fun step(value: String) {
                stage = value
                trace("$title • $stage")
            }
            var offerTrial = false
            var claimResult: ClaimResult? = null
            var outcome = ""
            var confirmed: Lighting? = null
            var version: Int? = null
            var mode: Int? = null
            try {
                connected()
                check(aurum?.deviceName == device.deviceName && usb.hasPermission(device)) {
                    context.getString(R.string.disconnected_log)
                }
                trace(describe(device))
                step("openDevice")
                val connection = usb.openDevice(device)
                trace("openDevice=${if (connection == null) "null" else "OK"}")
                checkNotNull(connection) { context.getString(R.string.open_failed) }
                try {
                    outcome = t("Conexão aberta", "Connection opened")
                    if (test != Probe.OPEN) {
                        step("HID #2")
                        val iface = (0 until device.interfaceCount).map(device::getInterface)
                            .singleOrNull { it.id == Protocol.INTERFACE_ID &&
                                it.interfaceClass == UsbConstants.USB_CLASS_HID && it.alternateSetting == 0 &&
                                it.interfaceProtocol == 0 && it.interfaceSubclass == 0 }
                            ?: error(context.getString(R.string.interface_missing))
                        val endpoints = (0 until iface.endpointCount).map(iface::getEndpoint)
                        val route = hidRoute(endpoints.map { EndpointSpec(it.address, it.type, it.maxPacketSize) })
                            ?: error(context.getString(R.string.endpoint_missing))
                        val input = endpoints.single { it.address == route.input }
                        val output = endpoints.singleOrNull { it.address == route.output }
                        trace("HID #2 OK • ${route.method}")
                        connected()
                        val interfaces = (0 until device.interfaceCount).map { i ->
                            val f = device.getInterface(i)
                            InterfaceSpec(f.id, f.alternateSetting, f.interfaceClass, f.interfaceSubclass,
                                f.interfaceProtocol, (0 until f.endpointCount).map { j ->
                                    val ep = f.getEndpoint(j)
                                    EndpointSpec(ep.address, ep.type, ep.maxPacketSize)
                                })
                        }
                        val eligible = eligibleForTrial(device.vendorId, device.productId,
                            device.configurationCount, interfaces)
                        trace("USB Host • plan=$plan eligible=$eligible")
                        claimResult = claimConfiguration(plan, eligible) { force ->
                            connected()
                            if (force) {
                                check(aurum?.attachment() == attachment && usb.hasPermission(device)) {
                                    context.getString(R.string.disconnected_log)
                                }
                            }
                            step("claimInterface(2,$force)")
                            connection.claimInterface(iface, force).also { trace("$stage=$it") }
                        }
                        if (claimResult == ClaimResult.BLOCKED) {
                            offerTrial = eligible && plan == ClaimPlan.NORMAL
                            error(context.getString(R.string.claim_failed))
                        }
                        if (claimResult == ClaimResult.REFUSED) {
                            error(t("O Android não liberou a interface 2. Reconecte o V60 e exporte o TXT.",
                                "Android refused interface 2. Reconnect the V60 and export TXT."))
                        }
                        try {
                            connected()
                            outcome = t("Interface 2 reivindicada", "Interface 2 claimed") + " • " + route.method
                            val session = HidSession(connection, input, output, ::connected, ::trace)
                            if (test == Probe.INFO || light != null) {
                                step("HID 06 05")
                                version = readFirmware(session::command)
                                trace(context.getString(R.string.firmware_log, version))
                                val sent = if (light != null) {
                                    step("HID RGB")
                                    LightingSession(session::command).apply(light).also {
                                        trace("ACK 06 0B OK • ${modes[light.mode]}")
                                    }
                                } else null
                                step("HID 06 0A")
                                mode = confirmedMode(session::command)
                                trace("MODE=${modes[mode]}")
                                outcome = "Firmware $version • ${effectName(mode, pt)}"
                                if (sent != null && light != null) {
                                    check(mode == light.mode) { context.getString(R.string.mode_mismatch, effectName(mode, pt)) }
                                    step("HID 06 16 • readback")
                                    val stored = session.command(Protocol.stored(mode), 0x16)
                                    check(verifySettings(sent, stored)) {
                                        t("Ajustes lidos não conferem", "Settings readback mismatch")
                                    }
                                    outcome = t("Eco, modo e leitura conferidos", "Echo, mode and readback matched")
                                    confirmed = light
                                }
                            }
                        } finally {
                            val released = connection.releaseInterface(iface)
                            trace("releaseInterface(2)=$released")
                            if (!released) {
                                step("releaseInterface(2)")
                                error(t("Falha ao liberar a interface 2. Reconecte o V60.",
                                    "Could not release interface 2. Reconnect the V60."))
                            }
                        }
                    }
                } finally {
                    connection.close()
                    trace("close() OK")
                }
                connected()
                check(aurum?.attachment() == attachment && usb.hasPermission(device)) {
                    context.getString(R.string.disconnected_log)
                }
                handler.post {
                    if (generation == expectedGeneration) {
                        if (test == Probe.INFO && version != null && mode != null) {
                            access.readCompleted(attachment, plan, claimResult == ClaimResult.EXCLUSIVE)
                            if (trial) {
                                lastExclusive = if (claimResult == ClaimResult.EXCLUSIVE)
                                    "claimInterface(2,true)=true • $outcome"
                                else t("Acesso normal voltou a funcionar", "Normal access recovered") + " • $outcome"
                            }
                        }
                        version?.let { firmware = it }
                        mode?.let {
                            activeMode = it
                            if (applied?.mode != it) applied = null
                        }
                        if (confirmed != null) {
                            applied = confirmed
                            askVisual = test != null
                            receipt++
                        }
                        result = "$title • $outcome"
                        trace("END $result")
                    }
                }
            } catch (e: Exception) {
                val message = "$stage • ${e.javaClass.simpleName}: ${e.message.orEmpty()}"
                trace("ERROR $message")
                handler.post {
                    if (generation == expectedGeneration) {
                        access.reset()
                        if (offerTrial) {
                            access.blocked(attachment)
                            offerNumber++
                        }
                        if (plan != ClaimPlan.NORMAL) {
                            lastExclusive = "plan=$plan • claim=$claimResult • $message"
                        }
                        failure = message
                        result = "$title • $message"
                        if (light != null) activeMode = mode
                    }
                }
            } finally {
                handler.post {
                    writing = false
                    busy = false
                    if (retryConnection(requested, attachment, test, light != null, trial, offerTrial,
                            generation, demo) && access.canTest(attachment)) {
                        trace("Connect • normal claim refused, read-only fallback")
                        testExclusive(expectedGeneration, attachment.id)
                    } else changed()
                }
            }
        }
    }

    // Keep transfer logging off the Compose and USB enumeration paths.
    private fun trace(message: String) = journal.add(message)

    private fun record(message: String) {
        trace(message)
        changed()
    }

    fun close() {
        generation++
        access.reset()
        handler.removeCallbacks(settle)
        handler.removeCallbacks(permissionTimeout)
        context.unregisterReceiver(receiver)
        worker.shutdownNow()
    }

    @Suppress("DEPRECATION")
    private fun Intent.device(): UsbDevice? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        else getParcelableExtra<Parcelable>(UsbManager.EXTRA_DEVICE) as? UsbDevice
}
