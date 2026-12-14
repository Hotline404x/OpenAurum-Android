package io.github.hotline404x.openaurum

import org.json.JSONObject
import org.json.JSONTokener

internal const val backupLimit = 1024 * 1024
private val fields = setOf("format","version","profiles","draft","scale","demo","lang","theme","accent",
    "motion","opacity","glass","gradient","goals")
private val additions=setOf("soundOn","soundLevel","soundIntro","soundStyle","favoriteScenes")
private val goalPattern = Regex("dpiGoal_([0-9]{1,5})_([0-9]{1,5})")

internal data class Backup(val profiles:Map<String,Lighting>, val draft:Lighting, val scale:Int,
    val demo:Boolean, val lang:String, val style:Appearance, val goals:Map<String,String>,
    val audio:AudioOptions=AudioOptions(), val favorites:Set<String> = emptySet()) {
    init {
        require(favorites.all { it in presets })
        require(scale == 0 || scale in 70..130)
        require(lang in setOf("","pt-BR","en"))
        require(profiles.size<=512 && profiles.keys.all(::validProfileName))
        require(goals.size<=512 && goals.all { (key,value) ->
            val parts = goalPattern.matchEntire(key)?.groupValues ?: return@all false
            parts.drop(1).all { it.toInt()<=65535 } && (value.isEmpty() || dpiTarget(value)!=null)
        })
    }

    fun encode():String = JSONObject().apply {
        put("format","OpenAurum")
        put("version",2)
        put("soundOn",audio.enabled)
        put("soundLevel",audio.volume)
        put("soundIntro",audio.startup)
        put("soundStyle",audio.style.name)
        put("favoriteScenes",org.json.JSONArray(favorites.sorted()))
        put("profiles",JSONObject().also { p -> profiles.forEach { (k,v)->p.put(k,JSONObject(v.json())) } })
        put("draft",JSONObject(draft.json()))
        put("scale",scale)
        put("demo",demo)
        put("lang",lang)
        put("theme",style.theme)
        put("accent",style.accent)
        put("motion",style.motion)
        put("opacity",style.opacity)
        put("glass",style.glass)
        put("gradient",style.gradient)
        put("goals",JSONObject(goals))
    }.toString().also { require(it.toByteArray().size <= backupLimit) }

    companion object {
        fun read(text:String):Backup {
            require(text.toByteArray().size<=backupLimit)
            // Bound nesting before handing untrusted files to Android's recursive parser.
            var depth=0
            var quote=' '
            var escape=false
            for(c in text) when {
                escape -> escape=false
                quote!=' ' -> if(c==quote) quote=' ' else if(c=='\\') escape=true
                c=='"' || c=='\'' -> quote=c
                c=='{' || c=='[' -> require(++depth<=6)
                c=='}' || c==']' -> require(--depth>=0)
            }
            require(depth==0 && quote==' ')
            val tokener=JSONTokener(text)
            val o=tokener.nextValue() as JSONObject
            val extended=o.get("version")==2
            val expected=if(extended) fields+additions else fields
            require(tokener.nextClean()=='\u0000' && o.keys().asSequence().toSet()==expected)
            require(o.get("format")=="OpenAurum" && (extended || o.get("version")==1))
            val audio=if(extended) AudioOptions(o.get("soundOn") as Boolean,o.get("soundLevel") as Int,
                o.get("soundIntro") as Boolean,Timbre.valueOf(o.get("soundStyle") as String)) else AudioOptions()
            val favorites=if(extended) {
                val list=o.getJSONArray("favoriteScenes")
                require(list.length()<=presets.size)
                (0 until list.length()).map { list.get(it) as String }.toSet().also { require(it.size==list.length()) }
            } else emptySet()
            fun light(j:JSONObject):Lighting {
                val allowed = setOf("version","mode","color","level","speed","keys","rainbow","spinPreview")
                require(j.keys().asSequence().all { it in allowed })
                if(j.has("spinPreview")) require(j.get("spinPreview") is Boolean && j.get("mode")==3)
                require(j.getJSONObject("keys").keys().asSequence().all { it.toInt().toString()==it })
                return decode(j.toString())
            }
            val profiles=o.getJSONObject("profiles")
            val goals=o.getJSONObject("goals")
            require(profiles.length()<=512 && goals.length()<=512)
            return Backup(profiles.keys().asSequence().associateWith { light(profiles.getJSONObject(it)) },
                light(o.getJSONObject("draft")),o.get("scale") as Int,o.get("demo") as Boolean,o.get("lang") as String,
                Appearance(o.get("theme") as Int,o.get("accent") as Int,o.get("gradient") as Boolean,
                    o.get("glass") as Boolean,o.get("opacity") as Int,o.get("motion") as Int),
                goals.keys().asSequence().associateWith { goals.get(it) as String }, audio, favorites)
        }
    }
}
