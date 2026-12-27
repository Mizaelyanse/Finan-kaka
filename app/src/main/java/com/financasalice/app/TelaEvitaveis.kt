package com.financasalice.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.time.YearMonth

/** Quadro da Principal: quanto do mês dava para ter evitado. Tocar abre a tela completa. */
@Composable
fun QuadroEvitaveis(d: Dados, mes: YearMonth, oculto: Boolean, abrir: () -> Unit) {
    val grupos = Evitavel.porGrupo(d, mes)
    if (grupos.isEmpty()) return
    val total = grupos.sumOf { it.total }
    TituloGrupo("Dava pra evitar?")
    Bloco(titulo = "Gastos evitáveis", acao = { Text(Formato.moeda(total, oculto), color = Cores.AvisoTexto, fontWeight = FontWeight.Bold) }) {
        grupos.take(3).forEach { g ->
            LinhaValor("${g.grupo.rotulo} · ${g.vezes}x", Formato.moeda(g.total, oculto), bolinha = Cores.Aviso, tocar = abrir)
        }
        Spacer(Modifier.height(8.dp))
        TextoEconomia(total, oculto)
        TextButton(onClick = abrir) { Text("Ver detalhes", color = Cores.TextoSuave) }
    }
}

@Composable
private fun TextoEconomia(total: Centavos, oculto: Boolean) {
    Text(
        "Cortando pela metade, em 1 ano você junta ${Formato.moeda(Evitavel.economiaAno(total), oculto)}.",
        color = Cores.Texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Cores.BarraForte).padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

/** Mais → Acompanhar → Gastos evitáveis: tudo que foi marcado no mês, por tipo, e as comparações. */
@Composable
fun TelaEvitaveis(repo: Repositorio, mes: YearMonth, mudarMes: (YearMonth) -> Unit, oculto: Boolean, voltar: () -> Unit, abrir: (Lancamento) -> Unit) {
    val d = repo.dados
    val grupos = Evitavel.porGrupo(d, mes)
    val total = grupos.sumOf { it.total }
    var editando by remember { mutableStateOf<Comparacao?>(null) }
    var nova by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Topo("Gastos evitáveis", voltar)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { SeletorMes(mes, mudarMes, escuro = false) }
            Bloco {
                if (grupos.isEmpty()) {
                    Text("Nenhum gasto evitável neste mês", fontWeight = FontWeight.Bold)
                    Vazio("O app reconhece sozinho coisas como iFood, Uber e Shopee pela descrição. Você também pode marcar qualquer despesa como evitável no formulário.")
                } else {
                    Text("Dava pra ter evitado", color = Cores.TextoSuave, fontSize = 13.sp)
                    Text(Formato.moeda(total, oculto), color = Cores.AvisoTexto, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    val gastos = Calculos.gastos(d, mes)
                    if (gastos > 0) Text("${total * 100 / gastos}% de tudo que você gastou no mês", color = Cores.TextoSuave, fontSize = 13.sp)
                    Evitavel.davaPra(d, total)?.let {
                        Spacer(Modifier.height(8.dp))
                        Text("Só neste mês, dava pra ${it.nome}.", color = Cores.Texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    TextoEconomia(total, oculto)
                }
            }
            grupos.forEach { g ->
                Bloco(titulo = g.grupo.rotulo, acao = { Text(Formato.moeda(g.total, oculto), color = Cores.AvisoTexto, fontWeight = FontWeight.Bold) }) {
                    Text(
                        if (g.vezes == 1) "1 vez no mês" else "${g.vezes} vezes no mês · média de ${Formato.moeda(g.media, oculto)}",
                        color = Cores.TextoSuave, fontSize = 13.sp,
                    )
                    g.itens.forEach { l -> LinhaLancamento(l, d, oculto, compacta = true) { abrir(l) } }
                }
            }
            if (grupos.isNotEmpty()) Text("Marcou errado? Toque no gasto e desligue \"Gasto evitável\". O app aprende para a próxima.", color = Cores.TextoSuave, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp))

            Bloco(titulo = "Com esse dinheiro dava pra...") {
                Text("Use coisas que vocês querem de verdade. A Alice avisa a partir de ${Formato.moeda(Evitavel.ALERTA_MINIMO)}.", color = Cores.TextoSuave, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                d.comparacoes.sortedBy { it.valor }.forEach { c -> ItemLista(c.nome, null, Formato.moeda(c.valor)) { editando = c } }
                Spacer(Modifier.height(10.dp))
                BotaoSecundario("+ Nova comparação") { nova = true }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    if (nova || editando != null) {
        EditarComparacao(editando, { nova = false; editando = null }, { repo.excluirComparacao(it); editando = null }) { repo.salvarComparacao(editando, it); nova = false; editando = null }
    }
}

@Composable
private fun EditarComparacao(c: Comparacao?, fechar: () -> Unit, excluir: (Comparacao) -> Unit, salvar: (Comparacao) -> Unit) {
    var nome by remember { mutableStateOf(c?.nome ?: "") }
    var valor by remember { mutableLongStateOf(c?.valor ?: 0L) }
    AlertDialog(
        onDismissRequest = fechar, properties = DialogoDeCadastro,
        containerColor = Cores.CartaoAlto,
        title = { Text("Com esse dinheiro dava pra...", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Campo("Ex.: comprar um celular", nome, { nome = it })
                CampoValor("Quanto custa", valor, { valor = it })
                if (c != null) TextButton(onClick = { excluir(c) }) { Text("Excluir comparação", color = Cores.Despesa) }
            }
        },
        confirmButton = { TextButton(enabled = nome.isNotBlank() && valor > 0, onClick = { salvar(Comparacao(nome.trim(), valor)) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar") } },
    )
}

/** A Alice comenta quando o evitável, somado, já pagava alguma coisa grande. */
@Composable
fun PopupEvitavel(a: Evitavel.Alerta, oculto: Boolean = false, verDetalhes: () -> Unit, fechar: () -> Unit) {
    Dialog(onDismissRequest = fechar) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Cores.CartaoAlto).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painterResource(R.drawable.alice_avatar), contentDescription = "Alice",
                modifier = Modifier.size(120.dp).clip(CircleShape).border(3.dp, Cores.Destaque, CircleShape),
            )
            Spacer(Modifier.height(14.dp))
            Text(Evitavel.frase(a, oculto), fontSize = 18.sp, textAlign = TextAlign.Center, color = Cores.Texto, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(20.dp))
            BotaoPrincipal("Nem me fala...", tocar = fechar)
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = verDetalhes) { Text("Quero ver o estrago", color = Cores.TextoSuave) }
        }
    }
}
