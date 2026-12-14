package io.github.hotline404x.openaurum

// ABNT2 geometry and matrix from its-danilo/OpenAurum (GPL-3.0).
data class Key(val label: String, val width: Float, val index: Int)
val rows = listOf(
    listOf(Key("Esc", 1.0f, 21), Key("1", 1.0f, 22), Key("2", 1.0f, 23), Key("3", 1.0f, 24), Key("4", 1.0f, 25), Key("5", 1.0f, 26), Key("6", 1.0f, 27), Key("7", 1.0f, 28), Key("8", 1.0f, 29), Key("9", 1.0f, 30), Key("0", 1.0f, 31), Key("-", 1.0f, 32), Key("=", 1.0f, 33), Key("Bksp", 2.0f, 34)),
    listOf(Key("Tab", 1.5f, 42), Key("Q", 1.0f, 43), Key("W", 1.0f, 44), Key("E", 1.0f, 45), Key("R", 1.0f, 46), Key("T", 1.0f, 47), Key("Y", 1.0f, 48), Key("U", 1.0f, 49), Key("I", 1.0f, 50), Key("O", 1.0f, 51), Key("P", 1.0f, 52), Key("´", 1.0f, 53), Key("[", 1.0f, 54), Key("Enter", 1.5f, 76)),
    listOf(Key("Caps", 1.75f, 63), Key("A", 1.0f, 64), Key("S", 1.0f, 65), Key("D", 1.0f, 66), Key("F", 1.0f, 67), Key("G", 1.0f, 68), Key("H", 1.0f, 69), Key("J", 1.0f, 70), Key("K", 1.0f, 71), Key("L", 1.0f, 72), Key("Ç", 1.0f, 73), Key("~", 1.0f, 74), Key("]", 1.0f, 75), Key("Enter", 1.25f, 76)),
    listOf(Key("Shift", 1.25f, 84), Key("\\", 1.0f, 85), Key("Z", 1.0f, 86), Key("X", 1.0f, 87), Key("C", 1.0f, 88), Key("V", 1.0f, 89), Key("B", 1.0f, 90), Key("N", 1.0f, 91), Key("M", 1.0f, 92), Key(",", 1.0f, 93), Key(".", 1.0f, 94), Key(";", 1.0f, 95), Key("/", 1.0f, 96), Key("Shift", 1.75f, 97)),
    listOf(Key("Ctrl", 1.25f, 105), Key("Super", 1.25f, 106), Key("Alt", 1.25f, 107), Key("Space", 6.25f, 111), Key("AltGr", 1.25f, 115), Key("Menu", 1.25f, 116), Key("Ctrl", 1.25f, 117), Key("Fn", 1.25f, 118)),
)
val keys = rows.flatten().map { it.index }.distinct()
val modes = listOf("LightOff", "Static", "Breath", "Spin", "ColorLoop", "Stream", "Bloom", "UDWave", "Cross", "Rain", "Meteor", "TrigSpread", "TrigSpread Reverse", "TrigSingle", "Sudoku", "Tide", "CustomLightning")
