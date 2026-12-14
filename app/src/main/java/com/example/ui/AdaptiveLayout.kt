package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily

enum class WindowWidthClass {
    /** Phones in portrait (< 600dp) */
    COMPACT,
    /** Tablets in portrait (e.g. Xiaomi Pad 7 3:2 ~640dp) & split-screen (600dp..839dp) */
    MEDIUM,
    /** Tablets in landscape (e.g. Xiaomi Pad 7 3:2 ~960dp) & Workstation mode (>= 840dp) */
    EXPANDED
}

enum class WindowHeightClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Immutable
data class AdaptiveLayoutSpec(
    val widthClass: WindowWidthClass,
    val heightClass: WindowHeightClass,
    val maxWidth: Dp,
    val maxHeight: Dp
) {
    /** NavigationRail on both Medium (tablet portrait/split-screen) and Expanded (tablet landscape) */
    val useNavigationRail: Boolean get() = widthClass != WindowWidthClass.COMPACT

    /** Full two-pane workspaces (Practice + docked Map, Analytics 2-col, Essay split studio) */
    val useTwoPaneLayout: Boolean get() = widthClass == WindowWidthClass.EXPANDED

    /** 2-column grids (Notebook SM-2 cards, 4-column KPI strip) on Medium+ tablets */
    val isTabletOrLarge: Boolean get() = widthClass != WindowWidthClass.COMPACT

    val contentHorizontalPadding: Dp
        get() = when (widthClass) {
            WindowWidthClass.COMPACT -> 16.dp
            WindowWidthClass.MEDIUM -> 22.dp
            WindowWidthClass.EXPANDED -> 24.dp
        }

    companion object {
        fun fromDimensions(maxWidth: Dp, maxHeight: Dp): AdaptiveLayoutSpec {
            val wClass = when {
                maxWidth >= 840.dp -> WindowWidthClass.EXPANDED
                maxWidth >= 600.dp -> WindowWidthClass.MEDIUM
                else -> WindowWidthClass.COMPACT
            }
            val hClass = when {
                maxHeight >= 900.dp -> WindowHeightClass.EXPANDED
                maxHeight >= 480.dp -> WindowHeightClass.MEDIUM
                else -> WindowHeightClass.COMPACT
            }
            return AdaptiveLayoutSpec(
                widthClass = wClass,
                heightClass = hClass,
                maxWidth = maxWidth,
                maxHeight = maxHeight
            )
        }
    }
}

@Composable
fun KeyboardShortcutsDialog(onDismiss: () -> Unit) {
    val shortcuts = listOf(
        "A / B / C / D  (ou 1–4)" to "Selecionar alternativa",
        "Shift + A..D  (ou Clique Direito)" to "Riscar / eliminar alternativa",
        "Enter / Espaço" to "Confirmar resposta (Estudo)",
        "← / →  (ou PgUp / PgDn)" to "Questão anterior / próxima",
        "F" to "Marcar / desmarcar para revisão",
        "H" to "Exibir / ocultar Dica do Mentor",
        "M" to "Abrir / recolher Mapa de 60 questões",
        "R" to "Refazer questão avaliada",
        "Ctrl + 1..4" to "Alternar abas (Praticar / Diagnóstico / Erros / Redação)"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atalhos · Teclado & Caneta (Tablet)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Otimizado para Xiaomi Pad 7 (tela 3:2, Focus Keyboard, mouse/trackpad e Focus Pen).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                shortcuts.forEach { (keys, desc) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = keys,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Entendi")
            }
        }
    )
}
