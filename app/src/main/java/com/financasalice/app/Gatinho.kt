package com.financasalice.app

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
    "assinaturas" -> "Tanta assinatura assim? Você nem assiste tudo isso!"
    "transporte" -> "Tá rodando demais, hein! Que tal uma caminhada? Faz bem pra barriga."
    "mercado" -> "Esse carrinho tá cheio demais! Tem petisco meu aí pelo menos?"
    "pets" -> "Tá gastando comigo? Aí eu deixo passar... mas só dessa vez!"
    else -> "Opa! Esse mês já passou do limite em ${categoria.lowercase()}. Segura a patinha aí!"
}

/** Pop-up da bronca: gatinho gordinho, frase e quanto já foi gasto. */
@Composable
fun PopupGatinho(categoria: Categoria, gasto: Centavos, limite: Centavos, fechar: () -> Unit) {
    Dialog(onDismissRequest = fechar) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Gatinho(Modifier.size(170.dp))
            Spacer(Modifier.height(8.dp))
            Text("Miau!", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Cores.Texto)
            Spacer(Modifier.height(8.dp))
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

/** Gatinho gordinho desenhado (provisório até a imagem de verdade). */
@Composable
fun Gatinho(modifier: Modifier = Modifier) {
    val pelo = Color(0xFFF0A65A)
    val pelo2 = Color(0xFFD9853A)
    val contorno = Color(0xFF3A2A1E)
    val rosa = Color(0xFFF7A1A8)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val linha = Stroke(w * 0.022f, cap = StrokeCap.Round)
        // rabo
        val rabo = Path().apply {
            moveTo(w * 0.80f, h * 0.80f)
            cubicTo(w * 1.02f, h * 0.78f, w * 0.98f, h * 0.50f, w * 0.86f, h * 0.52f)
        }
        drawPath(rabo, pelo2, style = Stroke(w * 0.07f, cap = StrokeCap.Round))
        // corpo bem redondo
        drawOval(pelo, Offset(w * 0.14f, h * 0.42f), Size(w * 0.72f, h * 0.55f))
        drawOval(contorno, Offset(w * 0.14f, h * 0.42f), Size(w * 0.72f, h * 0.55f), style = linha)
        drawOval(Color(0xFFFFE3C4), Offset(w * 0.30f, h * 0.58f), Size(w * 0.40f, h * 0.34f)) // barriga
        // patinhas
        listOf(0.30f, 0.56f).forEach { x ->
            drawOval(pelo, Offset(w * x, h * 0.88f), Size(w * 0.14f, h * 0.09f))
            drawOval(contorno, Offset(w * x, h * 0.88f), Size(w * 0.14f, h * 0.09f), style = linha)
        }
        // orelhas
        listOf(false, true).forEach { dir ->
            val s = if (dir) -1f else 1f
            val cx = w * 0.5f
            val orelha = Path().apply {
                moveTo(cx - s * w * 0.26f, h * 0.22f)
                lineTo(cx - s * w * 0.24f, h * 0.02f)
                lineTo(cx - s * w * 0.07f, h * 0.12f)
                close()
            }
            drawPath(orelha, pelo)
            drawPath(orelha, contorno, style = linha)
            val dentro = Path().apply {
                moveTo(cx - s * w * 0.225f, h * 0.17f)
                lineTo(cx - s * w * 0.215f, h * 0.07f)
                lineTo(cx - s * w * 0.12f, h * 0.125f)
                close()
            }
            drawPath(dentro, rosa)
        }
        // cabeça
        drawOval(pelo, Offset(w * 0.20f, h * 0.06f), Size(w * 0.60f, h * 0.46f))
        drawOval(contorno, Offset(w * 0.20f, h * 0.06f), Size(w * 0.60f, h * 0.46f), style = linha)
        // listras
        listOf(0.44f, 0.5f, 0.56f).forEach { x ->
            drawLine(pelo2, Offset(w * x, h * 0.08f), Offset(w * x, h * 0.15f), w * 0.02f, StrokeCap.Round)
        }
        // olhos bravinhos (sobrancelhas inclinadas)
        listOf(0.38f, 0.62f).forEachIndexed { i, x ->
            drawCircle(contorno, w * 0.045f, Offset(w * x, h * 0.27f))
            drawCircle(Color.White, w * 0.015f, Offset(w * x + w * 0.012f, h * 0.26f))
            val s = if (i == 0) 1f else -1f
            drawLine(contorno, Offset(w * x - s * w * 0.06f, h * 0.19f), Offset(w * x + s * w * 0.04f, h * 0.215f), w * 0.022f, StrokeCap.Round)
        }
        // bochechas
        drawCircle(rosa.copy(alpha = 0.7f), w * 0.045f, Offset(w * 0.30f, h * 0.36f))
        drawCircle(rosa.copy(alpha = 0.7f), w * 0.045f, Offset(w * 0.70f, h * 0.36f))
        // nariz e boca emburrada
        drawCircle(rosa, w * 0.022f, Offset(w * 0.5f, h * 0.33f))
        val boca = Path().apply {
            moveTo(w * 0.44f, h * 0.40f)
            quadraticTo(w * 0.5f, h * 0.36f, w * 0.56f, h * 0.40f)
        }
        drawPath(boca, contorno, style = linha)
        // bigodes
        listOf(-1f, 1f).forEach { s ->
            listOf(0.33f, 0.37f).forEach { y ->
                drawLine(contorno, Offset(w * 0.5f + s * w * 0.12f, h * y), Offset(w * 0.5f + s * w * 0.32f, h * (y - 0.02f + (y - 0.35f))), w * 0.01f, StrokeCap.Round)
            }
        }
    }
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
                            Bolinha(corCategoria(c), 12.dp)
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
