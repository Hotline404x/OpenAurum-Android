package io.github.hotline404x.openaurum

// Columns in the physical ABNT2 rows, not scan codes or contiguous LED addresses.
// The central drawing area avoids wide modifiers and the long space bar.
internal enum class KeyShape(val pt: String, val en: String, vararg val pattern: String) {
    HEART("Coração", "Heart", ".##.##.", "######.", ".####..", "...#..."),
    OUTLINE("Contorno", "Heart outline", ".##.##.", "#....#.", ".#..#..", "...#..."),
    STAR("Estrela", "Star", "...#...", "######.", ".####..", ".#...#."),
    BOLT("Raio", "Bolt", "...##..", ".###...", "..###..", "..#...."),
    DIAMOND("Losango", "Diamond", "...#...", ".#..#..", ".#..#..", "...#..."),
    ARROW("Seta", "Arrow", "....#..", "######.", ".....#.", "....#.."),
    CROSS("X", "X", ".#...#.", "..##...", "..##...", ".#...#."),
    FRAME("Moldura", "Frame");

    val offsets get() = if (this == FRAME) 0..0 else -2..2

    fun selection(offset: Int = 0): Set<Int> = buildSet {
        require(offset in offsets)
        if (this@KeyShape == FRAME) {
            rows.forEachIndexed { y, row ->
                row.forEachIndexed { x, key ->
                    if (y == 0 || y == rows.lastIndex || x == 0 || x == row.lastIndex) add(key.index)
                }
            }
        } else {
            pattern.forEachIndexed { y, dots ->
                dots.forEachIndexed { x, dot ->
                    if (dot == '#') add(rows[y][4 + x + offset].index)
                }
            }
        }
    }
}

internal fun Lighting.paintSelection(colors: Map<Int,Int>, isolate: Boolean): Lighting {
    require(colors.isNotEmpty() && colors.keys.all { it in keys })
    return copy(mode=16, spinPreview=false, paint=keys.associateWith { index ->
        colors[index] ?: if (isolate) 0 else paint[index] ?: color
    })
}
