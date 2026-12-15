package io.github.hotline404x.openaurum

internal enum class Standard { ABNT2, ANSI, ISO }
internal enum class LayoutSize(val percent:String) {
    COMPACT("60%"), SIXTY_FIVE("65%"), SEVENTY_FIVE("75%"), TKL("80%"), NINETY_SIX("96%"), FULL("100%")
}

internal data class Placement(val cap:Cap, val x:Float, val y:Int, val led:Int)
internal val scanToLed = compactRows.flatten().zip(rows.flatten()).associate { it.first.scan to it.second.index }

internal fun List<List<Cap>>.positions() = flatMapIndexed { y, row ->
    var left=0f
    row.mapNotNull { key ->
        val at=left
        left+=key.width
        if(key.scan==0) null else Placement(key,at,y,scanToLed[key.scan] ?: -1)
    }
}

internal fun layoutRows(size:LayoutSize, standard:Standard):List<List<Cap>> {
    val ansi=standard==Standard.ANSI
    val compact=size==LayoutSize.COMPACT
    val dense=size==LayoutSize.SIXTY_FIVE || size==LayoutSize.SEVENTY_FIVE || size==LayoutSize.NINETY_SIX
    val num=size==LayoutSize.NINETY_SIX
    val base=(if(compact) compactRows else fullRows.drop(1).map { it.takeWhile { k->k.scan!=0 } })
        .map { it.toMutableList() }.toMutableList()
    if(standard!=Standard.ABNT2) {
        val labels=mapOf(41 to "`",26 to "[",27 to "]",39 to ";",40 to "'",53 to "/",43 to if(ansi) "\\" else "#")
        base.forEach { row -> row.replaceAll { k->labels[k.scan]?.let { k.copy(label=it) } ?: k } }
        base[3].removeAll { it.scan==89 || ansi && it.scan==86 }
        base[3][0]=Cap(42,"Shift",if(ansi) 2.25f else 1.25f)
        base[3][base[3].lastIndex]=Cap(54,"Shift",2.75f)
        if(ansi) {
            base[1][base[1].lastIndex]=Cap(43,"\\",1.5f)
            base[2].removeAll { it.scan==43 || it.scan==28 }
            base[2].add(Cap(28,"Enter",2.25f))
        }
    }
    if(compact) return base
    if(!dense) {
        val main=base.mapIndexed { i, row ->
            val right=fullRows[i+1].dropWhile { it.scan!=0 }
            val section=if(size==LayoutSize.TKL) right.takeWhile { it.scan !in 69..83 && it.scan!=96 } else right
            val tail=if(i==4 && size==LayoutSize.FULL && standard!=Standard.ABNT2)
                section.filter { it.scan!=121 }.map { if(it.scan==82) it.copy(width=2f) else it } else section
            row+tail
        }
        return listOf(fullRows[0])+main
    }
    val nav=listOf(Cap(111,"Del"),Cap(104,"Pg↑"),Cap(109,"Pg↓"),Cap(103,"↑"))
    nav.forEachIndexed { i,c-> base[i].add(c) }
    base[4]= (base[4].take(4)+listOf(Cap(100,"Alt"),Cap(464,"Fn"),Cap(97,"Ctrl"),
        Cap(105,"←"),Cap(108,"↓"),Cap(106,"→"))).toMutableList()
    if(num) {
        val pad=listOf(
            listOf(Cap(69,"Num"),Cap(98,"/"),Cap(55,"×"),Cap(74,"−")),
            listOf(Cap(71,"7"),Cap(72,"8"),Cap(73,"9"),Cap(78,"+",1f,2f)),
            listOf(Cap(75,"4"),Cap(76,"5"),Cap(77,"6")),
            listOf(Cap(79,"1"),Cap(80,"2"),Cap(81,"3"),Cap(96,"↵",1f,2f)),
            if(standard==Standard.ABNT2) listOf(Cap(82,"0"),Cap(121,"."),Cap(83,","))
            else listOf(Cap(82,"0",2f),Cap(83,".")))
        base.forEachIndexed { i,row->row.addAll(pad[i]) }
    }
    if(size==LayoutSize.SIXTY_FIVE) return base
    val fn=fullRows[0].filter { it.scan!=0 } + if(num) listOf(Cap(110,"Ins"),Cap(102,"Hm"),Cap(107,"End")) else emptyList()
    return listOf(fn)+base
}

// A few external input providers deliver Android key codes without evdev positions.
private val fallbackPositions=mapOf(
    19 to 103,20 to 108,21 to 105,22 to 106,55 to 51,56 to 52,57 to 56,58 to 100,
    59 to 42,60 to 54,61 to 15,62 to 57,66 to 28,67 to 14,68 to 41,69 to 12,70 to 13,
    71 to 26,72 to 27,73 to 43,74 to 39,75 to 40,76 to 53,82 to 127,92 to 104,93 to 109,
    111 to 1,112 to 111,113 to 29,114 to 97,115 to 58,116 to 70,117 to 125,118 to 126,
    119 to 464,120 to 99,121 to 119,122 to 102,123 to 107,124 to 110,143 to 69,
    154 to 98,155 to 55,156 to 74,157 to 78,158 to 83,159 to 121,160 to 96
)
private val letters=listOf(30,48,46,32,18,33,34,35,23,36,37,38,50,49,24,25,16,19,31,20,22,47,17,45,21,44)
internal fun fallbackScan(keyCode:Int):Int=when(keyCode) {
    in 29..54 -> letters[keyCode-29]
    7 -> 11
    in 8..16 -> keyCode-6
    in 131..140 -> keyCode-72
    in 141..142 -> keyCode-54
    in 144..153 -> listOf(82,79,80,81,75,76,77,71,72,73)[keyCode-144]
    else -> fallbackPositions[keyCode] ?: 0
}
