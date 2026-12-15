package io.github.hotline404x.openaurum

import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test

class UpdatesTest {
    private val sha="ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    private val json="""{"draft":false,"prerelease":false,"tag_name":"v0.10.0","body":"notes","assets":[
        {"name":"OpenAurum-Android-v0.10.0.apk","digest":"sha256:$sha","size":3,"state":"uploaded",
         "browser_download_url":"https://github.com/Hotline404x/OpenAurum-Android/releases/download/v0.10.0/OpenAurum-Android-v0.10.0.apk"}]}"""
    @Test fun acceptsRenamedStableAsset() {
        val result = releaseInfo(json.replace("OpenAurum-Android-v", "MobiCore-v"), "0.7.0")!!
        assertTrue(result.url.endsWith("/MobiCore-v0.10.0.apk"))
    }
    @Test fun picksPersistentlySignedBetaNamingAndPrefersStableAtSameVersion() {
        val beta = json.replace(""""prerelease":false""", """"prerelease":true""")
            .replace("v0.10.0","v0.10.0-beta.2").replace("OpenAurum-Android-v","MobiCore-v")
        assertEquals("0.10.0",latestRelease("[$beta]","0.8.3")?.version)
        assertEquals("0.10.0",latestRelease("[$beta,$json]","0.8.3")?.version)
        assertTrue(latestRelease("[$beta,$json]","0.8.3")!!.url.endsWith("OpenAurum-Android-v0.10.0.apk"))
        assertNull(latestRelease("[${beta.replace("0.10.0","0.8.2")}]","0.8.1"))
    }
    @Test fun stableVersionOnly() {
        assertEquals("0.10.0",releaseInfo(json,"0.9.9")!!.version)
        assertNull(releaseInfo(json,"1.0.0"))
        assertNull(releaseInfo(json,"0.10.0"))
        assertNull(releaseInfo(json.replace("false","true"),"0.6.1"))
        assertNull(releaseInfo(json.replace("0.10.0","0.10.0-beta"),"0.6.1"))
    }
    @Test fun rejectsUntrustedAssets() {
        for(bad in listOf(json.replace(sha,""),json.replace("github.com","example.org"),json.replace(":3,",":0,"),
            json.replace("uploaded","failed"),json.replace(".apk",".bin"))) {
            assertTrue(runCatching { releaseInfo(bad,"0.6.1") }.isFailure)
        }
    }
    @Test fun verifiesSizeAndDigest() {
        val r=releaseInfo(json,"0.6.1")!!
        var percent=0
        copyApk("abc".byteInputStream(),ByteArrayOutputStream(),r){percent=it}
        assertEquals(100,percent)
        for(bad in listOf("ab","abd","abcd")) assertTrue(runCatching {
            copyApk(bad.byteInputStream(),ByteArrayOutputStream(),r){}
        }.isFailure)
    }
    @Test fun certificateMismatchHasItsOwnMigrationResult() {
        assertEquals(UpdateCheck.SIGNATURE_MISMATCH,
            updateCheck("app", 35, setOf("runner"), "0.8.7", "app", 34, setOf("old"), "0.8.7"))
        assertEquals(UpdateCheck.NOT_NEWER,
            updateCheck("app", 34, setOf("key"), "0.8.7", "app", 34, setOf("key"), "0.8.7"))
        assertEquals(UpdateCheck.WRONG_PACKAGE,
            updateCheck("another", 35, setOf("key"), "0.8.7", "app", 34, setOf("key"), "0.8.7"))
    }
    @Test fun packageMustMatchAndAdvance() {
        fun accepts(pkg:String="app",code:Long=26,key:Set<String> = setOf("key"),version:String="0.8.0") =
            compatibleUpdate(pkg,code,key,version,"app",25,setOf("key"),"0.8.0")
        assertTrue(accepts())
        assertFalse(accepts(pkg="other"))
        assertFalse(accepts(code=25))
        assertFalse(accepts(version="0.7.1"))
        assertFalse(accepts(key=emptySet()))
        assertFalse(accepts(key=setOf("other")))
    }
}
