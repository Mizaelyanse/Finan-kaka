package com.financasalice.app

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/** Branco e cinza, verde clarinho nas barras. Verde forte e vermelho dizem o que entra e o que sai. */
object Cores {
    // Preto: só a abertura (marca BLVCK BLOC)
    val Preto = Color(0xFF0B0B0C)
    // Verde clarinho: barras (topo e abas) e cabeçalhos
    val Barra = Color(0xFFDDEFE3)
    val BarraForte = Color(0xFFC6E4D0) // aba escolhida, pílulas dentro da barra
    val TextoBarra = Color(0xFF1F3D2C)
    val TextoBarraSuave = Color(0xFF4F7A61)
    // Resto: fundo branco e cinzas
    val Fundo = Color(0xFFFFFFFF)
    val Cartao = Color(0xFFF4F4F5)
    val CartaoAlto = Color(0xFFFFFFFF) // diálogos e menus
    val Borda = Color(0xFFE4E4E7)
    val Texto = Color(0xFF111113)
    val TextoSuave = Color(0xFF6B6B72)
    val TextoApagado = Color(0xFFA1A1AA)
    val Destaque = Color(0xFF4E8A66) // botões principais: verde com texto branco
    val SobreDestaque = Color.White
    val Receita = Color(0xFF1E9E5A)
    val Despesa = Color(0xFFD93B30)
    val Cartao2 = Color(0xFF52525B) // cartão de crédito
    val Transferencia = Color(0xFF71717A)
    val Aviso = Color(0xFFC98A12)
}

private val Esquema = lightColorScheme(
    primary = Cores.Destaque,
    onPrimary = Color.White,
    primaryContainer = Cores.CartaoAlto,
    onPrimaryContainer = Cores.Texto,
    secondary = Cores.TextoSuave,
    onSecondary = Color.White,
    secondaryContainer = Cores.Borda,
    onSecondaryContainer = Cores.Texto,
    tertiary = Cores.Cartao2,
    background = Cores.Fundo,
    onBackground = Cores.Texto,
    surface = Cores.Fundo,
    onSurface = Cores.Texto,
    surfaceVariant = Cores.Cartao,
    onSurfaceVariant = Cores.TextoSuave,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Cores.Cartao,
    surfaceContainer = Cores.Cartao,
    surfaceContainerHigh = Cores.CartaoAlto,
    surfaceContainerHighest = Cores.Borda,
    outline = Cores.Borda,
    outlineVariant = Cores.Borda,
    error = Cores.Despesa,
    inverseSurface = Cores.TextoBarra,
    inverseOnSurface = Color.White,
)

@Composable
fun TemaAlice(conteudo: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Esquema) {
        // Texto claro em todo lugar (o padrão do Compose fora de Surface é preto)
        CompositionLocalProvider(LocalContentColor provides Cores.Texto, content = conteudo)
    }
}

fun corTipo(t: Tipo): Color = when (t) {
    Tipo.RECEITA -> Cores.Receita
    Tipo.DESPESA, Tipo.PAGAMENTO_FATURA -> Cores.Despesa
    Tipo.DESPESA_CARTAO -> Cores.Cartao2
    Tipo.TRANSFERENCIA -> Cores.Transferencia
}
