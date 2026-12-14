package io.github.hotline404x.openaurum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

import android.content.SharedPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*

private fun snapshot(settings:SharedPreferences,profiles:SharedPreferences) = Backup(
    profiles.all.mapValues { decode(it.value as String) },
    decode(settings.getString("draft",null) ?: Lighting().json()), settings.getInt("scale",0),
    settings.getBoolean("demo",false),settings.getString("lang","").orEmpty(),settings.appearance(),
    settings.all.filterKeys { it.startsWith("dpiGoal_") }.mapValues { it.value as String },
    settings.audioOptions(),settings.getStringSet("favoriteScenes",emptySet()).orEmpty().intersect(presets.keys))

private fun Backup.install(settings:SharedPreferences, saved:SharedPreferences) {
    val p=saved.edit().clear()
    profiles.forEach { (k,v) -> p.putString(k,v.json()) }
    check(p.commit())
    val e=settings.edit().audio(audio).putStringSet("favoriteScenes",favorites).putString("draft",draft.json()).putString("lang",lang).putInt("scale",scale)
        .putBoolean("demo",demo).putInt("epoch",settings.getInt("epoch",0)+1)
        .putInt("theme",style.theme).putInt("accent",style.accent).putBoolean("gradient",style.gradient)
        .putBoolean("glass",style.glass).putInt("opacity",style.opacity).putInt("motion",style.motion)
    settings.all.keys.filter { it.startsWith("dpiGoal_") }.forEach { e.remove(it) }
    goals.forEach { (k,v) -> e.putString(k,v) }
    check(e.commit())
}

@Composable
internal fun BackupTools(pt:Boolean,enabled:Boolean) {
    fun t(a:String,b:String)=if(pt)a else b
    val ctx=LocalContext.current as MainActivity
    val settings=ctx.getSharedPreferences("settings",0)
    val profiles=ctx.getSharedPreferences("profiles",0)
    val scope=rememberCoroutineScope()
    var pending by remember { mutableStateOf<Backup?>(null) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    fun task(success:String, run:()->Unit) {
        busy=true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { run() }
                message=success
            } catch(e:Exception) {
                if(e is CancellationException) throw e
                message=t("Falha no backup. Confira o arquivo e o acesso ao armazenamento.",
                    "Backup failed. Check the file and storage access.")
            } finally {busy=false}
        }
    }
    val save=rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if(uri!=null) task(t("Backup exportado","Backup exported")) {
            val data=snapshot(settings,profiles).encode()
            checkNotNull(ctx.contentResolver.openOutputStream(uri,"wt")).use { it.write(data.toByteArray()) }
        }
    }
    val load=rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if(uri!=null) task("") {
            val data=ByteArray(backupLimit+1)
            var count=0
            checkNotNull(ctx.contentResolver.openInputStream(uri)).use {
                while(count<data.size) {
                    val n=it.read(data,count,data.size-count)
                    if(n<0) break
                    require(n>0)
                    count+=n
                }
            }
            require(count<=backupLimit)
            pending=Backup.read(data.decodeToString(0,count,throwOnInvalidSequence=true))
        }
    }
    Panel(t("Backup completo","Full backup")) {
        Text(t("Perfis, favoritas, áudio, prévia RGB, aparência, preferências e metas de DPI. Sem eventos ou permissões USB.",
            "Profiles, favorites, audio, RGB preview, appearance, preferences and DPI targets. Excludes events and USB permissions."))
        Action({save.launch("OpenAurum-backup.json")},enabled=enabled && !busy){ Text(t("Exportar JSON","Export JSON")) }
        Action({load.launch(arrayOf("application/json","text/plain","application/octet-stream"))},enabled=enabled && !busy){
            Text(t("Restaurar JSON","Restore JSON"))
        }
        if(message.isNotEmpty()) Text(message)
    }
    pending?.let { data ->
        AlertDialog(onDismissRequest={pending=null},title={Text(t("Substituir os dados locais?","Replace local data?"))},
            text={Text(t("Perfis","Profiles")+"  ·  "+data.profiles.size+"\n"+
                t("O app será reiniciado. Nenhum comando será enviado.","The app will restart. No commands will be sent."))},
            dismissButton={LabelAction({pending=null}){Text(t("Cancelar","Cancel"))}},
            confirmButton={Action({
                pending=null
                busy=true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO + NonCancellable) {
                            val previous=snapshot(settings,profiles)
                            try { data.install(settings,profiles) }
                            catch(e:Exception) {previous.install(settings,profiles); throw e}
                        }
                        ctx.recreate()
                    } catch(e:Exception) {message=t("Erro ao restaurar","Restore failed")}
                    finally {busy=false}
                }
            },enabled=enabled && !busy){Text(t("Restaurar","Restore"))}})
    }
}
