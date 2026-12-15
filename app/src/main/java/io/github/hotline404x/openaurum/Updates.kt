package io.github.hotline404x.openaurum

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

private const val REPO="Hotline404x/OpenAurum-Android"
private const val LIMIT=128L*1024*1024
internal data class Release(val version:String,val notes:String,val size:Long,val digest:String,val url:String)

internal fun releaseInfo(json:String,current:String,allowBeta:Boolean=false):Release? {
    val obj=JSONObject(json)
    if(obj.getBoolean("draft")) return null
    val beta=obj.getBoolean("prerelease")
    if(beta && !allowBeta) return null
    val tag=obj.getString("tag_name")
    val format="v(0|[1-9][0-9]{0,7})([.](0|[1-9][0-9]{0,7})){2}"
    if(!tag.matches(Regex(format + if(beta) "-beta[.][1-9][0-9]{0,7}" else ""))) return null
    val version=tag.drop(1).substringBefore('-')
    val new=version.split('.').map(String::toInt)
    if(beta && compareVersions(version, "0.8.3")<0) return null
    val old=current.split('.').map(String::toInt)
    val change=new.indices.firstOrNull { new[it]!=old[it] } ?: return null
    if(new[change]<old[change]) return null
    val names=listOf("MobiCore-$tag.apk", "OpenAurum-Android-$tag.apk")
    val assets=obj.getJSONArray("assets")
    val files=(0 until assets.length()).map { assets.getJSONObject(it) }
    val name=names.first { candidate -> files.any { it.getString("name")==candidate } }
    val a=files.single { it.getString("name")==name }
    val url="https://github.com/$REPO/releases/download/$tag/$name"
    require(a.getString("browser_download_url")==url && a.getString("state")=="uploaded")
    val size=a.getLong("size")
    val digest=a.getString("digest")
    require(size in 1..LIMIT && digest.matches(Regex("sha256:[0-9a-f]{64}")))
    return Release(version,obj.optString("body").take(4000),size,digest.substringAfter(':'),url)
}

internal fun compatibleUpdate(id:String,code:Long,signers:Set<String>,name:String?,
                              expectedId:String,installed:Long,trusted:Set<String>,version:String) =
    updateCheck(id, code, signers, name, expectedId, installed, trusted, version) == UpdateCheck.OK

private fun ByteArray.digestHex()=joinToString("") { "%02x".format(it) }

internal fun copyApk(input:InputStream,output:OutputStream,r:Release,progress:(Int)->Unit) {
    val hash=MessageDigest.getInstance("SHA-256")
    val buffer=ByteArray(32768)
    var count=0L
    var last=-1
    while(true) {
        val n=input.read(buffer)
        if(n==-1) break
        count+=n
        require(count<=r.size)
        hash.update(buffer,0,n)
        output.write(buffer,0,n)
        val percent=(100*count/r.size).toInt()
        if(percent!=last) { last=percent;progress(percent) }
    }
    require(count==r.size && hash.digest().digestHex()==r.digest)
}

private fun github(address:String,metadata:Boolean=false,read:(InputStream)->Unit):Boolean {
    var url=URL(address)
    repeat(5) {
        require(url.protocol=="https" && url.port in listOf(-1,443) && url.userInfo==null)
        require(if(metadata) url.host=="api.github.com" else url.host in setOf(
            "github.com","release-assets.githubusercontent.com","objects.githubusercontent.com"))
        val conn=url.openConnection() as HttpsURLConnection
        try {
            conn.instanceFollowRedirects=false
            conn.connectTimeout=10000
            conn.readTimeout=20000
            conn.setRequestProperty("User-Agent","MobiCore/"+BuildConfig.VERSION_NAME)
            when(val status=conn.responseCode) {
                301,302,303,307,308 -> url=URL(url,requireNotNull(conn.getHeaderField("Location")))
                200 -> { conn.inputStream.use(read);return true }
                404 -> if(metadata) return false else error("APK")
                else -> error("HTTP $status")
            }
        } finally { conn.disconnect() }
    }
    error("Redirects")
}

private fun compareVersions(first:String,second:String):Int {
    val a=first.split('.').map(String::toInt)
    val b=second.split('.').map(String::toInt)
    return a.indices.firstOrNull { a[it]!=b[it] }?.let { a[it].compareTo(b[it]) } ?: 0
}

internal fun latestRelease(json:String,current:String):Release? {
    val releases=JSONArray(json)
    return (0 until releases.length()).mapNotNull { index ->
        runCatching { releaseInfo(releases.getJSONObject(index).toString(),current,allowBeta=true) }.getOrNull()
    }.maxWithOrNull { first, second ->
        val version=compareVersions(first.version,second.version)
        if(version!=0) version else {
            fun betaRank(release:Release)=release.url.substringBeforeLast('/').substringAfterLast("-beta.","").toIntOrNull() ?: Int.MAX_VALUE
            betaRank(first).compareTo(betaRank(second))
        }
    }
}

private fun latest():Release? {
    val bytes=ByteArrayOutputStream()
    if(!github("https://api.github.com/repos/$REPO/releases?per_page=20",true) { stream ->
        val buffer=ByteArray(8192)
        while(true) {
            val n=stream.read(buffer)
            if(n==-1) break
            require(bytes.size()+n<=1024*1024)
            bytes.write(buffer,0,n)
        }
    }) return null
    return latestRelease(bytes.toString("UTF-8"),BuildConfig.VERSION_NAME)
}

internal enum class UpdateCheck { OK, WRONG_PACKAGE, SIGNATURE_MISMATCH, NOT_NEWER }

internal fun updateCheck(id: String, code: Long, signers: Set<String>, name: String?,
                         expectedId: String, installed: Long, trusted: Set<String>, version: String): UpdateCheck =
    when {
        id != expectedId || name != version -> UpdateCheck.WRONG_PACKAGE
        trusted.isEmpty() || signers.isEmpty() || signers != trusted -> UpdateCheck.SIGNATURE_MISMATCH
        code <= installed -> UpdateCheck.NOT_NEWER
        else -> UpdateCheck.OK
    }

private class UpdateRejected(val check: UpdateCheck) : Exception()

@Suppress("DEPRECATION")
private fun verifyPackage(ctx:Context,file:File,r:Release) {
    val modern=Build.VERSION.SDK_INT>=28
    val flags=if(modern) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    val pm=ctx.packageManager
    val apk=checkNotNull(pm.getPackageArchiveInfo(file.path,flags))
    val installed=pm.getPackageInfo(ctx.packageName,flags)
    fun PackageInfo.certificates()=(if(modern) signingInfo?.apkContentsSigners else signatures)
        ?.map { MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).digestHex() }?.toSet().orEmpty()
    fun PackageInfo.code()=if(modern) longVersionCode else versionCode.toLong()
    val check = updateCheck(apk.packageName, apk.code(), apk.certificates(), apk.versionName,
        installed.packageName, installed.code(), installed.certificates(), r.version)
    if (check != UpdateCheck.OK) throw UpdateRejected(check)
}

@Composable
internal fun updateHost(pt:Boolean,available:Boolean,openBackup:()->Unit):(() -> Unit)? {
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    val prefs=remember {ctx.getSharedPreferences("updates",0)}
    var offer by remember { mutableStateOf<Release?>(null) }
    var mismatch by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(-1) }
    var job by remember { mutableStateOf<Job?>(null) }
    fun t(a:String,b:String)=if(pt)a else b
    fun notify(s:String)=Toast.makeText(ctx,s,Toast.LENGTH_LONG).show()
    fun check(manual:Boolean) {
        if(busy) return
        busy=true
        if(manual) notify(t("Consultando GitHub…","Checking GitHub…"))
        scope.launch {
            try {
                val found = withContext(Dispatchers.IO) { latest() }
                mismatch = found != null && prefs.getString("differentSignature", null) == found.digest
                offer = found?.takeIf { manual || !mismatch }
                prefs.edit().putLong("checked",System.currentTimeMillis()).apply()
                if(manual && offer==null) notify(t("Nenhuma versão mais recente.","No newer release."))
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { if(manual)notify(t("Falha ao consultar ou validar a versão.","Cannot fetch or verify release.")) }
            finally {busy=false}
        }
    }
    LaunchedEffect(Unit) {
        if(System.currentTimeMillis()-prefs.getLong("checked",0) !in 0L..43_200_000L) check(false)
    }
    var ready by remember { mutableStateOf<File?>(null) }
    var asked by remember { mutableStateOf(false) }
    var foreground by remember { mutableStateOf(false) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        foreground=true
        onPauseOrDispose {foreground=false}
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if(!ctx.packageManager.canRequestPackageInstalls()) {
            ready=null
            notify(t("Instalação não autorizada.","Install permission denied."))
        }
        asked=false
    }
    LaunchedEffect(ready,foreground,asked) {
        val file=ready ?: return@LaunchedEffect
        if(!foreground || asked) return@LaunchedEffect
        try {
            if(!ctx.packageManager.canRequestPackageInstalls()) {
                asked=true
                permission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+ctx.packageName)))
            } else {
                val uri=FileProvider.getUriForFile(ctx,ctx.packageName+".updates",file)
                ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                ready=null
                offer=null
            }
        } catch(e:Exception) {
            asked=false
            ready=null
            notify(t("Instalação bloqueada pelo sistema.","Installation blocked by Android."))
        }
    }
    val r=offer
    if (r != null && mismatch && available) {
        AlertDialog(onDismissRequest={offer=null}, title={Text(t("Assinatura diferente", "Different signing certificate"))},
            text={Text(t(
                "O Android não permite atualizar esta instalação com o APK ${r.version}. Exporte seus dados em Configurações antes de desinstalar. Depois, instale o APK do GitHub e restaure o backup.",
                "Android cannot update this installation with APK ${r.version}. Export your data in Settings before uninstalling. Then install the APK from GitHub and restore your backup."
            ))},
            dismissButton={TextButton(onClick={offer=null;openBackup()}) { Text(t("Ir ao backup","Open backup")) }},
            confirmButton={TextButton(onClick={
                val tag = r.url.substringBeforeLast('/').substringAfterLast('/')
                try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/$REPO/releases/tag/$tag"))) }
                catch (_: Exception) { notify(t("Navegador indisponível.","Browser unavailable.")) }
                offer = null
            }) { Text(t("Abrir no GitHub","Open on GitHub")) }})
    } else if(r!=null && (available || progress>=0)) {
        fun dismiss() { job?.cancel();ready=null;offer=null }
        AlertDialog(onDismissRequest=::dismiss,title={Text(t("Atualização disponível","Update available"))},
            text={
                Column(Modifier.heightIn(max=185.dp)) {
                    Text(BuildConfig.VERSION_NAME+" → "+r.version+" · "+Formatter.formatFileSize(ctx,r.size))
                    if(progress>=0) {
                        LinearProgressIndicator(progress={progress/100f},modifier=Modifier.fillMaxWidth())
                        Text(if(progress<100) "$progress%" else t("Validando assinatura…","Verifying signature…"))
                    }
                    Text(r.notes,modifier=Modifier.verticalScroll(rememberScrollState()))
                }
            },dismissButton={TextButton(onClick=::dismiss){Text(if(busy)t("Cancelar","Cancel") else t("Mais tarde","Later"))}},
            confirmButton={TextButton(enabled=!busy && ready==null,onClick={
                busy=true
                progress=0
                job=scope.launch {
                    val file=File(ctx.cacheDir,"updates/v${r.version}.apk")
                    try {
                        withContext(Dispatchers.IO) {
                            file.parentFile?.mkdirs()
                            val work=currentCoroutineContext()
                            github(r.url) { input ->
                                file.outputStream().use { out ->
                                    copyApk(input,out,r) { value ->
                                        work.ensureActive()
                                        scope.launch {if(offer==r && busy)progress=value}
                                    }
                                }
                            }
                            verifyPackage(ctx,file,r)
                        }
                        ready=file
                    } catch(e:CancellationException) {file.delete();throw e}
                    catch(e:UpdateRejected) {
                        file.delete()
                        when(e.check) {
                            UpdateCheck.SIGNATURE_MISMATCH -> {
                                prefs.edit().putString("differentSignature",r.digest).apply()
                                mismatch = true
                            }
                            UpdateCheck.NOT_NEWER -> notify(t("A versão instalada já é igual ou mais recente.",
                                "The installed version is already the same or newer."))
                            else -> notify(t("O APK não corresponde à versão anunciada.",
                                "The APK does not match the offered version."))
                        }
                    } catch(e:Exception) {
                        file.delete()
                        notify(t("Falha no download ou na integridade do APK. Tente novamente.",
                            "Download or APK integrity check failed. Try again."))
                    } finally {busy=false;progress=-1}
                }
            }) { Text(t("Atualizar agora","Update now")) }}
        )
    }
    return { check(true) }
}
