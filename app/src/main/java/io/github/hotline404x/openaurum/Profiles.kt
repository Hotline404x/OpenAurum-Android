package io.github.hotline404x.openaurum

import org.json.JSONObject

fun Lighting.json(): String = JSONObject().apply {
    put("version", 1)
    put("mode", mode)
    put("color", color)
    put("level", level)
    put("speed", speed)
    put("rainbow", rainbow)
    if (previewOnly) put("spinPreview", true)
    put("keys", JSONObject().also { obj -> paint.forEach { (key, rgb) -> obj.put(key.toString(), rgb) } })
}.toString()

fun decode(text: String): Lighting {
    require(text.length <= 32768)
    val obj = JSONObject(text)
    require(obj.get("version") == 1)
    val paint = obj.getJSONObject("keys")
    return Lighting(obj.get("mode") as Int, obj.get("color") as Int, obj.get("level") as Int,
        obj.get("speed") as Int, obj.get("rainbow") as Boolean,
        paint.keys().asSequence().associate { it.toInt() to (paint.get(it) as Int) },
        obj.optBoolean("spinPreview", false) && obj.get("mode") == 3)
}
