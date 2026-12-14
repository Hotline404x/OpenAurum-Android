package io.github.hotline404x.openaurum

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.*

@Composable
internal fun MouseArt(s: MouseStats, now: Long, modifier: Modifier = Modifier) {
    val animate = LocalMotion.current
    val accent = MaterialTheme.colorScheme.primary.let { if(it.luminance()<.2f) lerp(it,Color.White,.48f) else it }
    val shell = remember { Path().apply {
        moveTo(90f, 6f)
        cubicTo(151f, 6f, 164f, 48f, 164f, 126f)
        cubicTo(164f, 197f, 163f, 242f, 90f, 248f)
        cubicTo(17f, 242f, 16f, 197f, 16f, 126f)
        cubicTo(16f, 48f, 29f, 6f, 90f, 6f)
        close()
    } }
    Canvas(modifier) {
        val unit = min(size.width / 184, size.height / 256)
        translate(center.x - 90 * unit, center.y - 128 * unit) {
            scale(unit, unit, Offset.Zero) {
                val dark = Color(0xff121826)
                fun lit(i: Int) = lerp(Color(0xff354458), accent, s.intensity(now, i, animate))
                fun pill(x: Float,y: Float,w: Float,h: Float,c: Color) =
                    drawRoundRect(c, Offset(x,y), Size(w,h), CornerRadius(6f))
                drawPath(shell, Brush.linearGradient(listOf(Color(0xff465164), dark, Color(0xff283752)),Offset(20f,6f),Offset(160f,230f)))
                drawPath(shell, Brush.linearGradient(listOf(accent, Color(0xff8978ff), Color(0xffff63b6)), Offset(20f,0f),Offset(160f,245f)), style = Stroke(3f))
                clipPath(shell) {
                    pill(18f, 8f, 70f, 89f, lit(0))
                    pill(92f, 8f, 70f, 89f, lit(1))
                    pill(78f, 10f, 24f, 66f, dark)
                    pill(81f, 20f, 18f, 44f, lit(2))
                    val age = now - s.wheelAt
                    val travel = if (animate && age in 0..300) -(s.direction.sign * age / 35f) else 0f
                    for (i in 0..5) {
                        val y = 25f + ((i * 6f + 36f + travel) % 36f)
                        drawLine(if (age in 0..300) accent else Color(0xff96a7bd), Offset(84f,y), Offset(96f,y), 1.8f)
                    }
                    if (age in 0..320 && s.direction != 0f) {
                        val sign = s.direction.sign
                        val tip = Offset(90f, 84f - sign*5f)
                        for (side in listOf(-1,1)) drawLine(accent, tip, tip+Offset(side*6f,sign*6f), 2.4f)
                    }
                    for (i in 0..9) drawLine(Color.White.copy(.10f), Offset(29f,122f+i*6f),Offset(36f,119f+i*6f),2f)
                    for (i in 5..31) if (s.seen and (1 shl i) != 0)
                        pill(49f+(i-5)%9*9f, 103f+(i-5)/9*10f, 7f, 7f, lit(i))
                }
                pill(10f,102f,12f,27f,lit(4))
                pill(10f,132f,12f,27f,lit(3))
                val hub = Offset(90f,177f)
                drawCircle(Color(0xff111927), 39f, hub)
                drawCircle(accent.copy(.5f), 39f, hub, style=Stroke(1.5f))
                drawCircle(accent.copy(.4f), 21f, hub, style=Stroke(1f))
                val delta = Offset(s.dx,s.dy)
                if (now - s.movedAt in 0..170 && delta.getDistance()>0) {
                    val dir = delta / delta.getDistance()
                    val length = (10f + sqrt(s.level(now,0)+s.level(now,1))*2.5f).coerceAtMost(35f)
                    val end = hub+dir*length
                    drawLine(accent,hub,end,4f,StrokeCap.Round)
                    for (sign in listOf(-1,1)) drawLine(accent,end,end-dir*7f+Offset(-dir.y,dir.x)*(sign*5f),3f,StrokeCap.Round)
                }
                drawCircle(accent,3.5f,hub)
                pill(74f,231f,32f,3f,accent)
            }
        }
    }
}

@Composable
internal fun MousePlot(s: MouseStats, now: Long, path: Boolean) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(96.dp).background(color.copy(.06f), RoundedCornerShape(12.dp))) {
        val w = size.width
        val h = size.height
        for (row in 1..3) drawLine(color.copy(.13f), Offset(0f,row*h/4), Offset(w,row*h/4))
        if (path && s.points > 0) {
            val start = max(0, s.points - 256)
            var l=s.x; var r=s.x; var t=s.y; var b=s.y
            for (i in start until s.points) {
                l=min(l,s.trailX(i)); r=max(r,s.trailX(i))
                t=min(t,s.trailY(i)); b=max(b,s.trailY(i))
            }
            val scale = .87f * min(w/max(1f,r-l),h/max(1f,b-t))
            fun p(i:Int) = center + Offset(s.trailX(i)-(l+r)/2,s.trailY(i)-(b+t)/2) * scale
            for (i in start+1 until s.points) drawLine(color,p(i-1),p(i),2.dp.toPx(),StrokeCap.Round)
            drawCircle(Color(0xffff9760),4.dp.toPx(),p(s.points-1))
        } else if (!path) {
            var top = 10f
            for (i in 0..99) top = max(top,s.level(now,i))
            for (i in 0..99) {
                val x = w * (99.5f-i)/100f
                drawLine(color, Offset(x,h), Offset(x,h-h*.94f*s.level(now,i)/top), w/125f)
            }
        }
    }
}
