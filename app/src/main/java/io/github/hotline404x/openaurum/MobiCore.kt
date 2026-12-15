package io.github.hotline404x.openaurum

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun AboutMobiCore(pt: Boolean) {
    val context = LocalContext.current
    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, url, Toast.LENGTH_LONG).show()
        }
    }
    Fold(if (pt) "Sobre o MobiCore" else "About MobiCore") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.mobicore), null, Modifier.size(56.dp))
            Column {
                Text("MobiCore • ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
                Text(if (pt) "O coração do seu setup mobile." else "The heart of your mobile setup.")
            }
        }
        Text(if (pt) "Criador e idealizador: Hotline404x" else "Creator and founder: Hotline404x")
        Text(if (pt) "Desenvolvido por Hotline404x." else "Developed by Hotline404x.")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineAction({ open("https://www.tiktok.com/@hotline404x") }) { Text("TikTok") }
            OutlineAction({ open("https://github.com/Hotline404x") }) { Text("GitHub") }
            OutlineAction({ open("https://github.com/its-danilo/openaurum") }) { Text("OpenAurum · its-danilo") }
        }
        Text(if (pt) "GPL-3.0 · Protocolo do Aurum V60 adaptado do OpenAurum."
            else "GPL-3.0 · Aurum V60 protocol adapted from OpenAurum.")
    }
}

internal enum class Compatibility { CONFIRMED, INPUT_ONLY, REFERENCE, LOCAL_CONTROLS, UNKNOWN }

internal data class CatalogEntry(
    val brand: String, val model: String, val id: String, val protocol: String, val status: Compatibility
) {
    fun matches(query: String): Boolean {
        val search = "$brand $model $id ${id.replace(":", "")} $protocol".lowercase()
        return query.trim().lowercase().split(Regex("\\s+")).all { it in search }
    }
}

internal val anihiVariants = listOf(
    CatalogEntry("Vinik", "Anihi Black 60% · Switch Red · ANIHIBKRD", "—", "USB ABNT2 · LED Rainbow", Compatibility.REFERENCE),
    CatalogEntry("Vinik", "Anihi Black 60% · Switch Blue · ANIHIBKBL", "—", "USB ABNT2 · LED Rainbow", Compatibility.REFERENCE),
    CatalogEntry("Vinik", "Anihi White 60% · Switch Red · ANIHIWHRD", "—", "USB ABNT2 · LED Rainbow", Compatibility.REFERENCE),
    CatalogEntry("Vinik", "Anihi White 60% · Switch Blue · ANIHIWHBL", "—", "USB ABNT2 · LED Rainbow", Compatibility.REFERENCE)
)

internal val builtInCatalog = listOf(
    CatalogEntry("Pichau", "Aurum V60", "36AE:FE9C", "OpenAurum HID", Compatibility.CONFIRMED),
    CatalogEntry("SEMICO", "USB Keyboard", "1A2C:6004", "Android Input", Compatibility.INPUT_ONLY),
    CatalogEntry("AULA", "F75 USB", "258A:010C", "Sinowealth · Keylux", Compatibility.REFERENCE),
    CatalogEntry("AULA", "F75 receiver", "3554:FA09", "Compx · Keylux", Compatibility.REFERENCE),
    CatalogEntry("AULA", "F75 Wired", "1A2C:9407", "Keylux", Compatibility.REFERENCE),
    CatalogEntry("Redragon", "Dark Avenger Rainbow K568R", "—", "Rainbow ABNT2", Compatibility.LOCAL_CONTROLS),
    CatalogEntry("E-YOOSO", "Z11", "—", "HID · Z11", Compatibility.REFERENCE)
) + anihiVariants

internal fun viaCatalog(lines: Sequence<String>) = lines.mapNotNull { line ->
    val fields = line.split('\t')
    if (fields.size != 4) null else CatalogEntry(
        fields[0], fields[1], "${fields[2]}:${fields[3]}", "VIA", Compatibility.REFERENCE
    )
}.toList()

@Composable
internal fun CompatibilityPanel(
    items: List<DeviceInfo>, pt: Boolean, testCompact: () -> Unit, diagnostics: () -> Unit
) {
    val context = LocalContext.current
    fun t(br: String, en: String) = if (pt) br else en
    Fold(t("Catálogo de compatibilidade", "Compatibility catalog")) {
        var query by remember { mutableStateOf("") }
        var shown by remember(query) { mutableIntStateOf(10) }
        var catalog by remember { mutableStateOf(builtInCatalog) }
        var error by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open("via_catalog.tsv").bufferedReader().useLines(::viaCatalog)
                }.getOrNull()
            }
            error = loaded == null
            if (loaded != null) catalog = builtInCatalog + loaded
        }
        OutlinedTextField(query, { query = it.take(100) }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(t("Marca, modelo, VID:PID ou protocolo", "Brand, model, VID:PID or protocol")) })
        val connected = remember(items) {
            items.map { device ->
                val status = when {
                    device.driver.lighting -> Compatibility.CONFIRMED
                    device.input != null -> Compatibility.INPUT_ONLY
                    else -> Compatibility.UNKNOWN
                }
                CatalogEntry(device.manufacturer.orEmpty(), device.name ?: device.roles.label(pt),
                    device.signature.replace(" ", ""), if (device.driver.lighting) "OpenAurum HID" else "Android", status)
            }
        }
        val matches = remember(catalog, connected, query) { (connected + catalog).filter { it.matches(query) } }
        Text(t("${matches.size} resultados", "${matches.size} results"))
        if (error) Text(t("Falha ao carregar a base VIA.", "Could not load VIA catalog."))
        matches.take(shown).forEach { item ->
            Text(listOf(item.brand, item.model).filter(String::isNotBlank).joinToString(" · "),
                style = MaterialTheme.typography.titleSmall)
            val status = when (item.status) {
                Compatibility.CONFIRMED -> t("RGB confirmado", "RGB confirmed")
                Compatibility.INPUT_ONLY -> t("Entrada/teste", "Input/testing")
                Compatibility.REFERENCE -> t("Referência · RGB pendente", "Reference · RGB pending")
                Compatibility.LOCAL_CONTROLS -> t("Cores fixas por fileira · sem software do fabricante", "Fixed row colors · no vendor software")
                Compatibility.UNKNOWN -> t("Capacidades desconhecidas", "Unknown capabilities")
            }
            Text("${item.id} · ${item.protocol} · $status", style = MaterialTheme.typography.bodySmall)
            if (item in anihiVariants) {
                Text(t("VID/PID, controlador e protocolo de iluminação pendentes. Teste por entrada Android.",
                    "VID/PID, controller and lighting protocol are unverified. Use Android input testing."),
                    style = MaterialTheme.typography.bodySmall)
                Text(t(
                    "Legendas na foto do Black Red: Fn + ´ ou [ para brilho. Fn + Ç para reduzir a velocidade e Fn + ~ para aumentar. A tecla com lâmpada indica iluminação. A função exata e as demais revisões precisam de teste físico.",
                    "Black Red photo labels: Fn + ´ or [ for brightness. Fn + Ç for slower speed and Fn + ~ for faster speed. The lamp key marks lighting. Its exact function and the other revisions need a hardware test."
                ), style = MaterialTheme.typography.bodySmall)
                OutlineAction(testCompact) { Text(t("Testar em 60% ABNT2", "Test in 60% ABNT2")) }
            }
            if (item.model == "Dark Avenger Rainbow K568R" || item.model == "Z11" && item.brand == "E-YOOSO") {
                Text(t(
                    "Guia Fn: confira o modelo na etiqueta. Segure Fn e toque na tecla com o símbolo de iluminação indicado no manual da sua revisão. Procure brilho, velocidade e efeito. O app não envia esses atalhos.",
                    "Fn guide: check the model label. Hold Fn and press the lighting key shown in your revision's manual. Look for brightness, speed and effect. The app does not send these shortcuts."
                ), style = MaterialTheme.typography.bodySmall)
            }
        }
        if (matches.size > shown) OutlineAction({ shown += 20 }) { Text(t("Mostrar mais", "Show more")) }
        OutlineAction(diagnostics) { Text(t("Exportar diagnóstico", "Export diagnostics")) }
    }
}
