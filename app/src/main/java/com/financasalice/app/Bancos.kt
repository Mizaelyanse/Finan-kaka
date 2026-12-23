package com.financasalice.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Banco de uma conta. O ícone é nosso (cor + sigla), não o logo oficial, que é marca registrada.
 * [apelidos]: como o banco aparece no nome da conta, sem acento, para reconhecer sozinho.
 */
data class Banco(val id: String, val nome: String, val sigla: String, val cor: Long, val apelidos: List<String>, val tinta: Long = 0xFFFFFFFF)

object Bancos {
    /** Conta sem banco escolhido: o cifrão de sempre. */
    const val OUTRO = "outro"

    val lista = listOf(
        Banco("carteira", "Dinheiro / Carteira", "R$", 0xFF4E8A66, listOf("carteira", "dinheiro")),
        Banco("nubank", "Nubank", "nu", 0xFF820AD1, listOf("nubank", "nu", "roxinho")),
        Banco("itau", "Itaú", "itaú", 0xFFEC7000, listOf("itau")),
        Banco("bradesco", "Bradesco", "bra", 0xFFCC092F, listOf("bradesco")),
        Banco("bb", "Banco do Brasil", "BB", 0xFFFAE128, listOf("banco do brasil", "bb"), 0xFF003DA5),
        Banco("caixa", "Caixa", "CX", 0xFF005CA9, listOf("caixa", "cef", "caixa tem")),
        Banco("santander", "Santander", "san", 0xFFEC0000, listOf("santander")),
        Banco("inter", "Inter", "int", 0xFFFF7A00, listOf("inter", "banco inter")),
        Banco("c6", "C6 Bank", "C6", 0xFF242424, listOf("c6", "c6 bank")),
        Banco("mercadopago", "Mercado Pago", "MP", 0xFF009EE3, listOf("mercado pago", "mercadopago")),
        Banco("picpay", "PicPay", "pic", 0xFF21C25E, listOf("picpay", "pic pay")),
        Banco("pagbank", "PagBank", "pag", 0xFF1BB99A, listOf("pagbank", "pagseguro")),
        Banco("neon", "Neon", "ne", 0xFF00A5F0, listOf("neon")),
        Banco("next", "Next", "nx", 0xFF00D65B, listOf("next"), 0xFF111111),
        Banco("will", "Will Bank", "will", 0xFFFFD900, listOf("will", "will bank"), 0xFF111111),
        Banco("99pay", "99Pay", "99", 0xFFFFDD00, listOf("99pay", "99 pay"), 0xFF111111),
        Banco("btg", "BTG Pactual", "BTG", 0xFF001E62, listOf("btg", "btg pactual")),
        Banco("xp", "XP", "XP", 0xFF333333, listOf("xp")),
        Banco("pan", "Banco Pan", "pan", 0xFF0090D8, listOf("pan", "banco pan")),
        Banco("original", "Banco Original", "or", 0xFF00853F, listOf("original", "banco original")),
        Banco("sicoob", "Sicoob", "coob", 0xFF00656B, listOf("sicoob")),
        Banco("sicredi", "Sicredi", "cred", 0xFF3FA110, listOf("sicredi")),
        Banco("banrisul", "Banrisul", "rsul", 0xFF0069B4, listOf("banrisul")),
        Banco("bnb", "Banco do Nordeste", "BNB", 0xFFA6193C, listOf("banco do nordeste", "bnb")),
        Banco("safra", "Safra", "saf", 0xFF10264D, listOf("safra")),
        Banco("digio", "Digio", "dig", 0xFF1F3C88, listOf("digio")),
        Banco("infinitepay", "InfinitePay", "inf", 0xFF7A3FF2, listOf("infinitepay", "infinite pay")),
    )

    private fun nomeSugerido(id: String): String = if (id == "carteira") "Carteira" else porId(id)?.nome.orEmpty()

    /** Escolher o banco preenche o nome, sem apagar um que a pessoa escreveu. */
    fun nomeAoEscolher(nome: String, bancoAtual: String, novo: String): String =
        if (nome.isBlank() || nome == nomeSugerido(bancoAtual)) nomeSugerido(novo) else nome

    fun porId(id: String): Banco? = lista.firstOrNull { it.id == id }

    /** Descobre o banco pelo nome da conta ("Conta Nubank", "Itaú da Ana"). Só palavra inteira. */
    fun reconhecer(nome: String): String {
        val t = " ${Evitavel.normalizar(nome)} "
        // O apelido mais comprido ganha: "banco do brasil" antes de "bb"
        return lista.flatMap { b -> b.apelidos.map { it to b.id } }.filter { " ${it.first} " in t }.maxByOrNull { it.first.length }?.second ?: OUTRO
    }
}

/** Quadradinho na cor do banco com a sigla. */
@Composable
fun IconeBanco(id: String, tamanho: Int = 40) {
    val b = Bancos.porId(id)
    val sigla = b?.sigla ?: "$"
    Box(
        Modifier.size(tamanho.dp).clip(RoundedCornerShape((tamanho * 0.26f).dp)).background(b?.let { Color(it.cor) } ?: Cores.TextoSuave),
        contentAlignment = Alignment.Center,
    ) {
        val fator = when (sigla.length) { 1 -> 0.5f; 2 -> 0.44f; 3 -> 0.36f; else -> 0.31f }
        Text(sigla, color = b?.let { Color(it.tinta) } ?: Color.White, fontSize = (tamanho * fator).sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

/** Lista para escolher o banco: ícone e nome. */
@Composable
fun EscolherBanco(fechar: () -> Unit, escolher: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = fechar,
        containerColor = Cores.CartaoAlto,
        title = { Text("Qual é o banco?", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                items(Bancos.lista, key = { it.id }) { b -> LinhaBanco(b.id, b.nome) { escolher(b.id) } }
                item { LinhaBanco(Bancos.OUTRO, "Outro") { escolher(Bancos.OUTRO) } }
            }
        },
        confirmButton = { TextButton(onClick = fechar) { Text("Cancelar") } },
    )
}

@Composable
private fun LinhaBanco(id: String, nome: String, tocar: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().clickable(onClick = tocar).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            IconeBanco(id, 40)
            Spacer(Modifier.width(14.dp))
            Text(nome, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Cores.Texto)
        }
        Divisor()
    }
}
