package com.financasalice.app

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Dia: fundo cinza clarinho, cards e barras brancos, verde só nos pontos de ação.
 * Noite: tons escuros suaves com o mesmo verde. Trocar [escuro] redesenha o app todo.
 */
object Cores {
    var escuro by mutableStateOf(false)

    private fun c(dia: Long, noite: Long) = Color(if (escuro) noite else dia)

    // Preto: só a abertura (marca BLVCK BLOC)
    val Preto = Color(0xFF0B0B0C)

    val Fundo get() = c(0xFFF0F2F5, 0xFF121413) // atrás de tudo
    val Cartao get() = c(0xFFFFFFFF, 0xFF1D201E) // cards
    val CartaoAlto get() = c(0xFFFFFFFF, 0xFF262A27) // diálogos e menus
    val Borda get() = c(0xFFE6E8EB, 0xFF2F3431)
    val Texto get() = c(0xFF111113, 0xFFEDEFEE)
    val TextoSuave get() = c(0xFF6B6B72, 0xFFA0A7A3)
    val TextoApagado get() = c(0xFF72727A, 0xFF8A918D) // o mais claro que ainda dá para ler bem
    val Enfeite get() = c(0xFFA1A1AA, 0xFF6B726E) // setinhas e desenhos: nunca em texto

    // Barras (topo, abas e cabeçalho da Principal)
    val Barra get() = c(0xFFFFFFFF, 0xFF1D201E)
    val BarraForte get() = c(0xFFEEF0F2, 0xFF2A302C) // aba escolhida, pílulas
    val TextoBarra get() = Texto
    val TextoBarraSuave get() = TextoSuave

    // Verde: botões, botão +, aba escolhida
    val Destaque get() = c(0xFF4E8A66, 0xFF5FA37B)
    val SobreDestaque = Color.White

    val Receita get() = c(0xFF1E9E5A, 0xFF4CC27F)
    val Despesa get() = c(0xFFD93B30, 0xFFF0645A)
    val Cartao2 get() = c(0xFF52525B, 0xFFA7A7B0) // cartão de crédito
    val Transferencia get() = c(0xFF71717A, 0xFF9A9AA3)
    val Aviso get() = c(0xFFC98A12, 0xFFE0B15A) // bolinhas e barras
    val AvisoTexto get() = c(0xFF9A6200, 0xFFE0B15A)
}

@Composable
fun TemaAlice(conteudo: @Composable () -> Unit) {
    val base = if (Cores.escuro) darkColorScheme() else lightColorScheme()
    val esquema = base.copy(
        primary = Cores.Destaque,
        onPrimary = Color.White,
        primaryContainer = Cores.BarraForte,
        onPrimaryContainer = Cores.Texto,
        secondary = Cores.TextoSuave,
        onSecondary = Color.White,
        secondaryContainer = Cores.BarraForte,
        onSecondaryContainer = Cores.Texto,
        tertiary = Cores.Cartao2,
        background = Cores.Fundo,
        onBackground = Cores.Texto,
        surface = Cores.CartaoAlto,
        onSurface = Cores.Texto,
        surfaceVariant = Cores.Fundo,
        onSurfaceVariant = Cores.TextoSuave,
        surfaceContainerLowest = Cores.CartaoAlto,
        surfaceContainerLow = Cores.CartaoAlto,
        surfaceContainer = Cores.CartaoAlto,
        surfaceContainerHigh = Cores.CartaoAlto,
        surfaceContainerHighest = Cores.Borda,
        outline = Cores.Borda,
        outlineVariant = Cores.Borda,
        error = Cores.Despesa,
        inverseSurface = Cores.Texto,
        inverseOnSurface = Cores.Fundo,
    )
    MaterialTheme(colorScheme = esquema) {
        // Cor de texto padrão em todo lugar (fora de Surface o Compose usaria preto)
        CompositionLocalProvider(LocalContentColor provides Cores.Texto, content = conteudo)
    }
}

fun corTipo(t: Tipo): Color = when (t) {
    Tipo.RECEITA -> Cores.Receita
    Tipo.DESPESA, Tipo.PAGAMENTO_FATURA -> Cores.Despesa
    Tipo.DESPESA_CARTAO -> Cores.Cartao2
    Tipo.TRANSFERENCIA -> Cores.Transferencia
}
