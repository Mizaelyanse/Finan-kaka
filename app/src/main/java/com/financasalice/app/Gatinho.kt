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

/** Frase da bronca por categoria e nível (1 passou, 2 50% acima, 3 o dobro). Outras categorias: a genérica. */
fun fraseGatinho(categoria: String, nivel: Int = 1): String {
    val frases = when (categoria.lowercase()) {
        "alimentação", "alimentacao", "comida" -> listOf(
            "Qual é, quer virar uma bola? Diminui aí os gastos com comida, hein!",
            "De novo?! Já tô tirando os óculos pra ver se é verdade... Larga esse iFood!",
            "Pronto, agora a gente rola em vez de andar. Cozinha um arroz, pelo amor!",
        )
        "transporte" -> listOf(
            "Tá rodando demais! Que tal uma caminhada? Faz bem pra barriga.",
            "Já dei a volta no bairro três vezes com o seu dinheiro! Bora a pé!",
            "Acabou a gasolina e a paciência! Vendi a moto pra pagar as corridas.",
        )
        "assinaturas" -> listOf(
            "Tanto streaming e você assiste a mesma série de novo?",
            "Cancela alguma! Eu não aguento mais escolher o que assistir.",
            "Pronto, vou esconder o controle. Agora é rádio e olhe lá!",
        )
        "lazer" -> listOf(
            "Muita diversão pro meu gosto... bora economizar um pouquinho?",
            "Mais festa?! Até eu tô de ressaca só de ver a fatura.",
            "Acabou a festa! Hoje o rolê é no sofá comigo, de graça.",
        )
        "compras" -> listOf(
            "De novo comprinhas? Meu sachê também tá caro, sabia?",
            "Mais sacola?! Já não cabe nem eu dentro de casa!",
            "Chega! Vou dormir dentro das caixas porque é o que sobrou.",
        )
        "mercado" -> listOf(
            "Esse carrinho tá cheio demais! Tem petisco meu aí pelo menos?",
            "Outra ida ao mercado?! Faz uma lista antes, pelo amor!",
            "O mercado já tá pensando em te dar um crachá de funcionário.",
        )
        "pets" -> listOf(
            "Tá gastando comigo? Aí eu deixo passar... mas só dessa vez!",
            "Tá, eu sei que eu mereço... mas segura um pouquinho.",
            "Até eu tô achando demais. E olha que eu amo presente!",
        )
        else -> {
            val c = categoria.lowercase()
            listOf(
                "Opa! Já passou do limite em $c. Segura a patinha aí!",
                "Ainda gastando em $c?! Tô ficando preocupado, hein...",
                "O DOBRO do limite em $c! Vou chamar a Alice pra conversar com você.",
            )
        }
    }
    return frases[(nivel - 1).coerceIn(0, 2)]
}

/** Qual gatinho aparece em cada categoria. Sem imagem própria: o de óculos. */
fun imagemGatinho(categoria: String): Int = when (categoria.lowercase()) {
    "transporte" -> R.drawable.gatinho_moto
    "assinaturas" -> R.drawable.gatinho_controle
    else -> R.drawable.gatinho
}

/** Pop-up da bronca: gatinho gordinho, frase e quanto já foi gasto. */
@Composable
fun PopupGatinho(categoria: Categoria, gasto: Centavos, limite: Centavos, nivel: Int = 1, oculto: Boolean = false, proximo: (() -> Unit)? = null, fechar: () -> Unit) {
    Dialog(onDismissRequest = fechar) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Cores.CartaoAlto).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Gatinho(Modifier.size(190.dp), imagemGatinho(categoria.nome))
            Spacer(Modifier.height(14.dp))
            Text(
                listOf("Bronca nível 1", "Bronca nível 2", "Bronca nível 3: drama total")[(nivel - 1).coerceIn(0, 2)],
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (nivel >= 3) Cores.Despesa else Cores.TextoSuave,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Cores.Cartao).padding(horizontal = 12.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(fraseGatinho(categoria.nome, nivel), fontSize = 17.sp, textAlign = TextAlign.Center, color = Cores.Texto, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))
            Text(
                "${categoria.nome} este mês: ${Formato.moeda(gasto, oculto)}\nLimite: ${Formato.moeda(limite, oculto)}",
                fontSize = 13.sp, color = Cores.TextoSuave, textAlign = TextAlign.Center,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Cores.Cartao).padding(horizontal = 14.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(20.dp))
            BotaoPrincipal(listOf("Tá bom, vou maneirar", "Prometo que vou maneirar", "Desculpa, gatinho...")[(nivel - 1).coerceIn(0, 2)], tocar = fechar)
            if (proximo != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = proximo) { Text("Ver o próximo nível", color = Cores.TextoSuave) }
            }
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
    var previa by remember { mutableStateOf<Pair<Categoria, Int>?>(null) }
    Column(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Topo("Bronca do gatinho", voltar)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Bloco {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Gatinho(Modifier.size(80.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Passou do limite do mês numa categoria, o gatinho dá bronca. Continuou gastando, a bronca piora: 50% acima é o nível 2 e o dobro é o nível 3.", color = Cores.TextoSuave, fontSize = 13.sp)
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
                            TextButton(onClick = { previa = c to 1 }) { Text("Ver bronca", color = Cores.TextoSuave) }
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
            onDismissRequest = { editando = null }, properties = DialogoDeCadastro,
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
    previa?.let { (c, nivel) ->
        val limite = d.avisos.firstOrNull { it.categoriaId == c.id }?.limite ?: 0
        // Prévia: um gasto de exemplo em cada nível
        val gasto = when (nivel) { 1 -> limite * 115 / 100; 2 -> limite * 160 / 100; else -> limite * 210 / 100 }
        PopupGatinho(c, gasto, limite, nivel, proximo = if (nivel < 3) ({ previa = c to nivel + 1 }) else null) { previa = null }
    }
}
