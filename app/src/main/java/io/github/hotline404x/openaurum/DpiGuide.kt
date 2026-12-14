package io.github.hotline404x.openaurum

import androidx.compose.material3.*
import androidx.compose.runtime.Composable

@Composable
internal fun DpiGuide(pt: Boolean, goal: Int?, stages: List<Estimate>, current: Estimate?,
                      next: () -> Unit, reset: () -> Unit) {
    fun t(a:String,b:String) = if(pt) a else b
    Text(t("Comparar níveis do botão físico", "Compare physical switch levels"),
        style=MaterialTheme.typography.titleMedium)
    Text(t("Faça três medições sem mudar o DPI. Se o mouse tiver botão DPI, pressione-o uma vez entre níveis e toque em Novo nível.",
        "Take three measurements at the same DPI. If your mouse has a DPI button, press it once between levels and tap New level."))
    val estimates = if (current == null) stages else stages + current
    estimates.forEachIndexed { i, e ->
        Text(t("Teste","Test")+" ${i+1}   ·   ≈ ${e.dpi} ± ${e.margin} DPI   ·   ${e.runs}×")
    }
    val match = goal?.let { compareStages(estimates, it) }
    if (match != null) {
        val position = match.closest + 1
        Text(when {
            match.ambiguous -> t("As margens se sobrepõem. Repita as medidas com uma distância maior.",
                "The margins overlap. Repeat over a longer distance.")
            match.withinMargin -> t("A meta de $goal DPI está na margem do teste $position.",
                "Your $goal DPI target is within the margin of test $position.")
            else -> t("O teste $position foi o mais próximo de $goal DPI entre os concluídos. A meta ficou fora da margem.",
                "Closest completed test to $goal DPI is test $position. The target fell outside the margin.")
        }, color=MaterialTheme.colorScheme.primary)
        Text(t("Volte ao nível escolhido pelo botão físico e meça para conferir. Os testes ficam só nesta tela.",
            "Return to the chosen level with the physical switch and measure again. Results stay on this screen."))
    }
    Action(next, enabled=(current?.runs ?: 0) >= 3 && stages.size < 15, style=ActionStyle.Outline) {
        Text(t("Novo nível", "New level"))
    }
    if (stages.isNotEmpty()) LabelAction(reset) { Text(t("Limpar comparação", "Clear comparison")) }
}
