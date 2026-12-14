package io.github.hotline404x.openaurum

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.unit.dp

private data class Stamp(val shape: KeyShape, val offset: Int, val keys: Set<Int>)
private val stamps = KeyShape.entries.flatMap { shape ->
    shape.offsets.map { Stamp(shape, it, shape.selection(it)) }
}

@Composable
internal fun ShapePicker(pt: Boolean, selected: Set<Int>, ink: Int, select: (Set<Int>) -> Unit) {
    val active = stamps.firstOrNull { it.keys == selected }
    val palette = MaterialTheme.colorScheme
    Text(if (pt) "Formatos" else "Shapes", style=MaterialTheme.typography.titleMedium, color=palette.primary)
    // Full-width selection map remains visible even if the editable board is scrolled.
    Canvas(Modifier.fillMaxWidth().height(78.dp)) {
        val u = minOf(size.width/15f, size.height/5f)
        val start = center.x-7.5f*u
        val gap = .07f*u
        for (cell in boardCells) {
            val marked = cell.key.index in selected
            val left = start + u*cell.left + gap
            val top = cell.y*u + gap
            val width = cell.key.width*u - 2*gap
            val height = u - 2*gap
            drawRoundRect(if (marked) palette.onSurface else palette.onSurface.copy(alpha=.13f),
                Offset(left,top), Size(width,height), CornerRadius(u*.14f))
            if (marked) drawRoundRect(rgb(ink), Offset(left+gap,top+gap),
                Size(width-2*gap,height-2*gap), CornerRadius(u*.09f))
        }
    }
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        KeyShape.entries.forEach { shape ->
            FilterChip(active?.shape == shape, { select(shape.selection()) },
                { Text(if (pt) shape.pt else shape.en) })
        }
    }
    if (active != null && active.shape.offsets.count() > 1) {
        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            fun move(offset: Int) { select(active.shape.selection(offset)) }
            Action({ move(active.offset-1) }, enabled=active.offset>active.shape.offsets.first, style=ActionStyle.Outline) {
                Text(if (pt) "← Esquerda" else "← Left")
            }
            LabelAction({move(0)}) { Text(if (pt) "Centralizar" else "Center") }
            Action({ move(active.offset+1) }, enabled=active.offset<active.shape.offsets.last, style=ActionStyle.Outline) {
                Text(if (pt) "Direita →" else "Right →")
            }
        }
    }
    Text(if (pt) "A miniatura mostra a seleção. Ajuste as teclas no desenho maior e pinte na prévia."
        else "The map shows the selection. Adjust keys on the large keyboard, then paint the preview.",
        style=MaterialTheme.typography.bodySmall)
}
