package com.financasalice.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/** Frase da bronca para cada categoria (pelo nome). As outras usam a genérica. */
fun fraseGatinho(categoria: String): String = when (categoria.lowercase()) {
    "alimentação", "alimentacao", "comida" -> "Qual é, quer virar uma bola? Diminui aí os gastos com comida, hein!"
    "lazer" -> "Muita diversão pro meu gosto... bora economizar um pouquinho?"
    "compras" -> "De novo comprinhas? Meu sachê também tá caro, sabia?"
    "assinaturas" -> "Tanto streaming e você assiste a mesma série de novo?"
    "transporte" -> "Tá rodando demais! Que tal uma caminhada? Faz bem pra barriga."
    "mercado" -> "Esse carrinho tá cheio demais! Tem petisco meu aí pelo menos?"
    "pets" -> "Tá gastando comigo? Aí eu deixo passar... mas só dessa vez!"
    else -> "Opa! Esse mês já passou do limite em ${categoria.lowercase()}. Segura a patinha aí!"
}

/** Qual gatinho aparece em cada categoria. Sem imagem própria: o de óculos. */
fun imagemGatinho(categoria: String): Int = when (categoria.lowercase()) {
    "transporte" -> R.drawable.gatinho_moto
    "assinaturas" -> R.drawable.gatinho_controle
    else -> R.drawable.gatinho
}

/** Pop-up da bronca: gatinho gordinho, frase e quanto já foi gasto. */
@Composable
fun PopupGatinho(categoria: Categoria, gasto: Centavos, limite: Centavos, fechar: () -> Unit) {
    Dialog(onDismissRequest = fechar) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Gatinho(Modifier.size(190.dp), imagemGatinho(categoria.nome))
            Spacer(Modifier.height(14.dp))
            Text(fraseGatinho(categoria.nome), fontSize = 17.sp, textAlign = TextAlign.Center, color = Cores.Texto, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))
            Text(
                "${categoria.nome} este mês: ${Formato.moeda(gasto)}\nLimite: ${Formato.moeda(limite)}",
                fontSize = 13.sp, color = Cores.TextoSuave, textAlign = TextAlign.Center,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Cores.Cartao).padding(horizontal = 14.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(20.dp))
            BotaoPrincipal("Tá bom, vou maneirar", tocar = fechar)
        }
    }
}

/** O gatinho gordinho de óculos. */
@Composable
fun Gatinho(modifier: Modifier = Modifier, imagem: Int = R.drawable.gatinho) {
    Image(
        ImageBitmap.imageResource(imagem), contentDescription = "Gatinho",
        modifier = modifier, contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
    )
}

/** Mais → Bronca do gatinho: em quais categorias e a partir de quanto ele aparece. */
@Composable
fun TelaGatinho(repo: Repositorio, voltar: () -> Unit) {
    val d = repo.dados
    var editando by remember { mutableStateOf<Categoria?>(null) }
    var escolher by remember { mutableStateOf(false) }
    var previa by remember { mutableStateOf<Categoria?>(null) }
    Column(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Topo("Bronca do gatinho", voltar)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Bloco {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Gatinho(Modifier.size(80.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Quando o gasto do mês numa categoria passar do limite, o gatinho aparece pra dar uma bronca. Uma vez por mês em cada categoria.", color = Cores.TextoSuave, fontSize = 13.sp)
                }
            }
            Bloco(titulo = "Regras") {
                if (d.avisos.isEmpty()) Vazio("Nenhuma regra. O gatinho está de folga.")
                d.avisos.sortedBy { d.categoria(it.categoriaId)?.nome }.forEach { a ->
                    val c = d.categoria(a.categoriaId) ?: return@forEach
                    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Gatinho(Modifier.size(44.dp), imagemGatinho(c.nome))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f).clickable { editando = c }) {
                                Text(c.nome, fontWeight = FontWeight.SemiBold)
                                Text("Acima de ${Formato.moeda(a.limite)} no mês", color = Cores.TextoSuave, fontSize = 13.sp)
                            }
                            androidx.compose.material3.Switch(
                                a.ativo, { repo.salvarAviso(a.copy(ativo = it)) },
                                colors = androidx.compose.material3.SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Cores.Destaque, uncheckedTrackColor = Cores.Cartao),
                            )
                        }
                        Row {
                            TextButton(onClick = { previa = c }) { Text("Ver bronca", color = Cores.TextoSuave) }
                            TextButton(onClick = { editando = c }) { Text("Mudar limite", color = Cores.TextoSuave) }
                            TextButton(onClick = { repo.excluirAviso(c.id) }) { Text("Excluir", color = Cores.Despesa) }
                        }
                    }
                    Divisor()
                }
                Spacer(Modifier.height(10.dp))
                BotaoSecundario("+ Nova regra") { escolher = true }
            }
        }
    }

    if (escolher) {
        val livres = d.categorias.filter { c -> c.despesa && d.avisos.none { it.categoriaId == c.id } }
        AlertDialog(
            onDismissRequest = { escolher = false },
            containerColor = Cores.CartaoAlto,
            title = { Text("Qual categoria?", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    livres.forEach { c ->
                        Row(Modifier.fillMaxWidth().clickable { escolher = false; editando = c }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Bolinha(corCategoria(c), 12.dp); Spacer(Modifier.width(10.dp)); Text(c.nome)
                        }
                    }
                    if (livres.isEmpty()) Text("Todas as categorias já têm regra.")
                }
            },
            confirmButton = { TextButton(onClick = { escolher = false }) { Text("Fechar") } },
        )
    }
    editando?.let { c ->
        val atual = d.avisos.firstOrNull { it.categoriaId == c.id }
        var v by remember(c.id) { mutableLongStateOf(atual?.limite ?: 30_000L) }
        AlertDialog(
            onDismissRequest = { editando = null },
            containerColor = Cores.CartaoAlto,
            title = { Text("Bronca em ${c.nome}", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("O gatinho aparece quando o gasto do mês passar de:", color = Cores.TextoSuave, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    CampoValor("Limite", v, { v = it })
                }
            },
            confirmButton = {
                TextButton(enabled = v > 0, onClick = { repo.salvarAviso(AvisoGato(c.id, v, atual?.ativo ?: true)); editando = null }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { editando = null }) { Text("Cancelar") } },
        )
    }
    previa?.let { c ->
        val a = d.avisos.firstOrNull { it.categoriaId == c.id }
        PopupGatinho(c, a?.limite?.plus(4_200) ?: 0, a?.limite ?: 0) { previa = null }
    }
}
