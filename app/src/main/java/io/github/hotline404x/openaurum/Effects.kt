package io.github.hotline404x.openaurum

// Index is the V60 mode number, shared with the wire protocol and saved profiles.
private data class Effect(val name: String, val pt: String, val en: String)
private val effects = listOf(
    Effect("Desligado", "Apaga a iluminação das teclas.", "Turns the key lighting off."),
    Effect("Luz fixa", "Todas as teclas ficam acesas sem movimento.", "All keys stay lit without moving."),
    Effect("Respiração", "O brilho aumenta e diminui suavemente.", "The light gradually brightens and fades."),
    Effect("Giro (Spin)", "As cores giram ao redor do centro. No V60, o giro é sempre multicolorido.", "Colors rotate around the center. The V60 only supports multicolor Spin."),
    Effect("Ciclo de cores", "O teclado inteiro troca de cor aos poucos. Este efeito é sempre multicolorido.", "The whole keyboard cycles through colors together. This effect is always multicolor."),
    Effect("Onda horizontal", "Uma faixa de luz percorre as teclas de um lado ao outro.", "A band of light travels from side to side."),
    Effect("Expansão", "A luz se espalha do centro para as bordas.", "Light spreads from the center toward the edges."),
    Effect("Onda vertical", "A luz passa de uma fileira de teclas para a próxima.", "Light moves from one row to the next."),
    Effect("Luzes cruzadas", "Faixas de luz se cruzam sobre as teclas.", "Light bands cross over the keys."),
    Effect("Chuva", "Pontos de luz descem pelo teclado como gotas.", "Dots of light fall like raindrops."),
    Effect("Meteoro", "Um rastro de luz atravessa o teclado.", "A trail of light sweeps across the keys."),
    Effect("Onda ao pressionar", "Uma onda se afasta da tecla pressionada. Toque na prévia para mudar a origem.", "A ripple spreads out from the pressed key. Tap the preview to move its origin."),
    Effect("Onda inversa", "A onda percorre o caminho inverso até a tecla. Toque na prévia para escolher o centro.", "The ripple moves back toward a key. Tap the preview to choose the center."),
    Effect("Tecla reativa", "Cada tecla acende ao ser pressionada. Toque em uma tecla na prévia.", "Each pressed key lights up. Tap a key in the preview."),
    Effect("Blocos (Sudoku)", "Grupos de teclas acendem em um padrão de blocos.", "Groups of keys light up in a repeating grid."),
    Effect("Maré", "Uma onda de brilho percorre o teclado na diagonal.", "A wave of light travels diagonally across the keyboard."),
    Effect("Cor por tecla", "Na aba Teclado, selecione as teclas e pinte cada grupo com a cor desejada.", "Select keys in the Keyboard tab and paint each group in a different color.")
)

internal fun effectName(mode: Int, pt: Boolean) = if (pt) effects[mode].name else modes[mode]
internal fun effectDescription(mode: Int, pt: Boolean) = if (pt) effects[mode].pt else effects[mode].en
