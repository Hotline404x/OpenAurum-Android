package io.github.hotline404x.openaurum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.Stroke


@Composable
private fun DeviceIcon(item: DeviceInfo) {
    val ink = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(36.dp)) {
        val u = size.width / 24
        when {
            Role.MOUSE in item.roles -> {
                drawRoundRect(ink, Offset(5*u,u), Size(14*u,22*u), CornerRadius(7*u), style=Stroke(1.4f*u))
                drawRoundRect(ink, Offset(11*u,4*u), Size(2*u,5*u), CornerRadius(u))
                drawLine(ink,Offset(5*u,11*u),Offset(19*u,11*u),u)
            }
            Role.KEYBOARD in item.roles -> {
                drawRoundRect(ink, Offset(u,5*u), Size(22*u,14*u), CornerRadius(2*u), style=Stroke(u))
                repeat(10) { drawCircle(ink,u,Offset((4+it%5*4)*u,(9+it/5*3)*u)) }
                drawLine(ink,Offset(6*u,16*u),Offset(18*u,16*u),u)
            }
            else -> {
                drawRoundRect(ink, Offset(4*u,7*u), Size(16*u,14*u), CornerRadius(3*u), style=Stroke(u))
                repeat(3) { drawLine(ink,Offset((8+4*it)*u,11*u),Offset((8+4*it)*u,17*u),2*u) }
                drawLine(ink,Offset(12*u,7*u),Offset(12*u,u),2*u)
            }
        }
    }
}

@Composable
internal fun DeviceCenter(items: List<DeviceInfo>, pt: Boolean, onMouse: (Peripheral)->Unit,
    onKeyboard: (Int)->Unit, onLight: ()->Unit) {
    fun t(a:String,b:String) = if(pt) a else b
    var selected by remember { mutableStateOf<String?>(null) }
    Panel(t("Dispositivos", "Devices")+"   /   Peripheral Lab") {
        val current = items.find { it.identity == selected } ?: items.firstOrNull()
        if (current == null) Text(t("Conecte um periférico para testar.", "Connect a peripheral to start."))
        else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                items.forEach { device ->
                    FilterChip(current == device, { selected = device.identity },
                        { Text((device.name ?: device.roles.label(pt))+" #"+device.id) },
                        leadingIcon = { DeviceIcon(device) })
                }
            }
            key(current.identity) {
                Column(Modifier.arrive(), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text("● "+t("Conectado","Connected")+"  ·  "+current.roles.label(pt)+
                        "  ·  "+(if(current.usb) "USB" else "Android"), color=MaterialTheme.colorScheme.primary)
                    Text(current.name ?: "—", style=MaterialTheme.typography.titleLarge)
                    current.input?.let { PeripheralBattery(it, pt) }
                    Text(t("Fabricante","Manufacturer")+"  ·  "+(current.manufacturer ?: "—"))
                    Text(t("Produto USB","USB product")+"  ·  "+(current.product ?: "—"))
                    Text("VID : PID  ·  "+current.signature)
                    val keyboard = current.input?.takeIf { Role.KEYBOARD in it.roles }
                    Text(when {
                        current.driver.lighting -> "Aurum V60  ·  60%  ·  RGB"
                        current.mouse != null -> t("Testes e calibração • DPI do sensor indisponível","Tests and calibration • sensor DPI unavailable")
                        keyboard != null -> t("Teste de teclas","Key test")+"  "+keyboard.layoutSize()?.percent.orEmpty()
                        else -> t("Somente identificação","Identification only")
                    })
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        current.mouse?.let { Action({onMouse(it)}) { Text(t("Testar mouse e DPI","Mouse and DPI lab")) } }
                        keyboard?.let { Action({onKeyboard(it.id)}) { Text(t("Testar teclas","Test keys")) } }
                        if(current.driver.lighting) OutlineAction(onLight) { Text("RGB") }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StatusPanel(pt:Boolean, devices:Int, inputs:List<Peripheral>, status:String, profile:String?,
    last:String?, mode:Int?, demo:Boolean) {
    fun t(a:String,b:String)=if(pt) a else b
    Panel(t("Painel ao vivo","Live dashboard")) {
        val mice = inputs.count { Role.MOUSE in it.roles }
        val boards = inputs.count { Role.KEYBOARD in it.roles }
        Text("USB  $devices   ·   Android  ${inputs.size}   ·   "+t("Teclados","Keyboards")+"  $boards   ·   Mouse  $mice")
        val color = MaterialTheme.colorScheme.primary
        Canvas(Modifier.fillMaxWidth().height(12.dp)) {
            val total = maxOf(1,inputs.size)
            val unit = size.width/total
            inputs.forEachIndexed { i,p ->
                drawRoundRect(if(Role.MOUSE in p.roles) color else color.copy(alpha=.48f),
                    Offset(i*unit,0f),Size(unit*.97f,size.height),CornerRadius(5f))
            }
        }
        Text(if(demo) t("Demonstração • USB bloqueado","Demo • USB blocked") else status)
        Text(t("Perfil local","Local profile")+"  ·  "+(profile ?: t("Rascunho","Draft")))
        Text(t("Último envio USB","Last USB transfer")+"  ·  "+(last ?: "—"))
        Text(t("Última leitura RGB","Last RGB reading")+"  ·  "+(mode?.let { effectName(it,pt) } ?: "—"))
    }
}
