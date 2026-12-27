package com.financasalice.app

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Texto de uma linha que diminui a letra até caber (celular estreito ou letra grande), em vez de cortar. */
@Composable
fun TextoQueCabe(texto: String, tamanho: TextUnit, modifier: Modifier = Modifier, cor: Color = Color.Unspecified, peso: FontWeight? = null, entrelinha: TextUnit = TextUnit.Unspecified) {
    val medidor = rememberTextMeasurer()
    val estilo = LocalTextStyle.current.merge(TextStyle(fontSize = tamanho, fontWeight = peso, letterSpacing = 0.sp))
    val densidade = LocalDensity.current
    BoxWithConstraints(modifier) {
        val largura = constraints.maxWidth
        val cabe = remember(texto, estilo, largura, densidade) {
            var t = tamanho.value
            while (t > 7f && medidor.measure(texto, estilo.copy(fontSize = t.sp), maxLines = 1, softWrap = false).size.width > largura) t *= 0.95f
            t.sp
        }
        Text(texto, color = cor, fontSize = cabe, fontWeight = peso, letterSpacing = 0.sp, lineHeight = entrelinha, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Bloco com fundo cinza escuro e cantos arredondados (o "card" do app). */
@Composable
fun Bloco(modifier: Modifier = Modifier, titulo: String? = null, acao: (@Composable () -> Unit)? = null, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Cores.Cartao)
            .border(1.dp, Cores.Borda, RoundedCornerShape(18.dp))
            .padding(18.dp),
    ) {
        if (titulo != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                acao?.invoke()
            }
            Spacer(Modifier.height(12.dp))
        }
        conteudo()
    }
}

/** Barra do topo das telas internas: seta de voltar e título. */
@Composable
fun Topo(titulo: String, voltar: (() -> Unit)?, acoes: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(Cores.Barra).statusBarsPadding().height(60.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (voltar != null) {
            IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Cores.TextoBarra) }
        } else Spacer(Modifier.width(12.dp))
        CompositionLocalProvider(LocalContentColor provides Cores.TextoBarra) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            acoes()
        }
    }
}

/** Bolinha com símbolo do tipo do lançamento (↑ entra, ↓ sai, cartão, ⇅). */
@Composable
fun IconeTipo(tipo: Tipo, tamanho: Dp = 40.dp, cor: Color = corTipo(tipo)) {
    val simbolo = when (tipo) {
        Tipo.RECEITA -> "↑"
        Tipo.DESPESA -> "↓"
        Tipo.DESPESA_CARTAO -> "▭"
        Tipo.TRANSFERENCIA -> "⇅"
        Tipo.PAGAMENTO_FATURA -> "✓"
    }
    Box(Modifier.size(tamanho).clip(CircleShape).background(cor.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Text(simbolo, color = cor, fontSize = (tamanho.value * 0.45f).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Bolinha(cor: Color, tamanho: Dp = 12.dp) {
    Box(Modifier.size(tamanho).clip(CircleShape).background(cor))
}

/** Gráfico de rosca (despesas por categoria). */
@Composable
fun Rosca(fatias: List<Pair<Color, Float>>, modifier: Modifier = Modifier, espessura: Dp = 22.dp) {
    Canvas(modifier) {
        val e = espessura.toPx()
        val total = fatias.sumOf { it.second.toDouble() }.toFloat()
        val area = Size(size.minDimension - e, size.minDimension - e)
        val canto = Offset((size.width - area.width) / 2, (size.height - area.height) / 2)
        if (total <= 0f) {
            drawArc(Cores.Borda, 0f, 360f, false, canto, area, style = Stroke(e))
            return@Canvas
        }
        var inicio = -90f
        val folga = if (fatias.size > 1) 1.5f else 0f
        fatias.forEach { (cor, v) ->
            val ang = v / total * 360f
            drawArc(cor, inicio + folga / 2, (ang - folga).coerceAtLeast(0.5f), false, canto, area, style = Stroke(e))
            inicio += ang
        }
    }
}

/** Barra de progresso arredondada (metas e orçamentos). */
@Composable
fun Progresso(valor: Float, cor: Color, modifier: Modifier = Modifier, altura: Dp = 8.dp) {
    Canvas(modifier.fillMaxWidth().height(altura)) {
        val h = size.height
        drawLine(Cores.Borda, Offset(h / 2, h / 2), Offset(size.width - h / 2, h / 2), h, StrokeCap.Round)
        val v = valor.coerceIn(0f, 1f)
        if (v > 0f) drawLine(cor, Offset(h / 2, h / 2), Offset(h / 2 + (size.width - h) * v, h / 2), h, StrokeCap.Round)
    }
}

/** Olho para esconder/mostrar os valores. */
@Composable
fun BotaoOlho(oculto: Boolean, trocar: () -> Unit) {
    IconButton(onClick = trocar, modifier = Modifier.semantics { contentDescription = if (oculto) "Mostrar valores" else "Esconder valores" }) {
        Canvas(Modifier.size(24.dp)) {
            val w = size.width; val h = size.height
            val cor = Cores.TextoBarra
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.04f, h / 2)
                quadraticTo(w / 2, h * 0.02f, w * 0.96f, h / 2)
                quadraticTo(w / 2, h * 0.98f, w * 0.04f, h / 2)
                close()
            }
            drawPath(p, cor, style = Stroke(w * 0.08f))
            drawCircle(cor, radius = w * 0.14f, center = Offset(w / 2, h / 2))
            if (oculto) drawLine(cor, Offset(w * 0.12f, h * 0.88f), Offset(w * 0.88f, h * 0.12f), w * 0.09f, StrokeCap.Round)
        }
    }
}

private val coresCampo @Composable get() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Cores.Destaque,
    unfocusedBorderColor = Cores.Borda,
    focusedLabelColor = Cores.Destaque,
    cursorColor = Cores.Destaque,
)

@Composable
fun Campo(rotulo: String, valor: String, mudar: (String) -> Unit, modifier: Modifier = Modifier, teclado: KeyboardType = KeyboardType.Text, linhas: Int = 1) {
    OutlinedTextField(
        valor, mudar, label = { Text(rotulo) }, singleLine = linhas == 1, minLines = linhas,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = coresCampo,
    )
}

/**
 * Campo de dinheiro estilo maquininha: digita só números e ele vai formando o valor
 * (1 → 0,01; 12 → 0,12; 1234 → 12,34).
 */
@Composable
fun CampoValor(rotulo: String, centavos: Centavos, mudar: (Centavos) -> Unit, modifier: Modifier = Modifier, grande: Boolean = false) {
    val texto = Formato.moeda(centavos)
    OutlinedTextField(
        value = TextFieldValue(texto, TextRange(texto.length)),
        onValueChange = { novo ->
            val digitos = novo.text.filter { it.isDigit() }.take(13)
            mudar(digitos.toLongOrNull() ?: 0L)
        },
        label = { Text(rotulo) },
        singleLine = true,
        textStyle = if (grande) MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = coresCampo,
    )
}

/** Campo que abre uma lista de opções. */
@Composable
fun <T> Seletor(rotulo: String, opcoes: List<T>, escolhido: T?, nome: (T) -> String, escolher: (T) -> Unit, modifier: Modifier = Modifier, icone: (@Composable (T) -> Unit)? = null) {
    var aberto by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        CampoClicavel(rotulo, escolhido?.let(nome) ?: "Escolher", icone = if (icone != null && escolhido != null) ({ icone(escolhido) }) else null) { aberto = true }
        DropdownMenu(aberto, { aberto = false }, modifier = Modifier.background(Cores.CartaoAlto)) {
            opcoes.forEach { o ->
                DropdownMenuItem(text = { Text(nome(o)) }, leadingIcon = icone?.let { f -> { f(o) } }, onClick = { escolher(o); aberto = false })
            }
        }
    }
}

/** Diálogo onde se digita: tocar fora sem querer não joga fora o que foi preenchido. */
val DialogoDeCadastro = DialogProperties(dismissOnClickOutside = false)

/** Dois toques rápidos no botão valem um só (não salva nem paga duas vezes). */
@Composable
fun umaVez(fazer: () -> Unit): () -> Unit {
    val feito = remember { booleanArrayOf(false) }
    return { if (!feito[0]) { feito[0] = true; fazer() } }
}

/** Parece um campo de texto, mas abre algo ao tocar (data, lista). */
@Composable
fun CampoClicavel(rotulo: String, valor: String, modifier: Modifier = Modifier, icone: (@Composable () -> Unit)? = null, tocar: () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, Cores.Borda, RoundedCornerShape(12.dp))
            .clickable(onClick = tocar).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = Cores.TextoSuave)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icone != null) { icone(); Spacer(Modifier.width(10.dp)) }
            Text(valor, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = Cores.TextoSuave)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoData(rotulo: String, data: LocalDate, mudar: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    var aberto by remember { mutableStateOf(false) }
    CampoClicavel(rotulo, Formato.data(data), modifier) { aberto = true }
    if (aberto) {
        val estado = rememberDatePickerState(initialSelectedDateMillis = data.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { aberto = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { mudar(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    aberto = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { aberto = false }) { Text("Cancelar") } },
        ) { DatePicker(estado) }
    }
}

/** Botões de escolha lado a lado (ex.: Despesa | Receita). */
@Composable
fun <T> Segmentos(opcoes: List<T>, escolhido: T, nome: (T) -> String, escolher: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Cores.Cartao).border(1.dp, Cores.Borda, RoundedCornerShape(12.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        opcoes.forEach { o ->
            val sel = o == escolhido
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (sel) Cores.Destaque else Color.Transparent)
                    .clickable { escolher(o) }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                TextoQueCabe(nome(o), 16.sp, Modifier.padding(horizontal = 3.dp), if (sel) Cores.SobreDestaque else Cores.TextoSuave, if (sel) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

/** Botão principal: cinza claro, texto preto. */
@Composable
fun BotaoPrincipal(texto: String, modifier: Modifier = Modifier, ativo: Boolean = true, tocar: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp))
            .background(if (ativo) Cores.Destaque else Cores.Borda)
            .clickable(enabled = ativo, onClick = tocar),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, color = if (ativo) Cores.SobreDestaque else Cores.TextoApagado, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/** Botão secundário: contorno cinza. */
@Composable
fun BotaoSecundario(texto: String, modifier: Modifier = Modifier, cor: Color = Cores.Texto, tocar: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, Cores.Borda, RoundedCornerShape(14.dp))
            .clickable(onClick = tocar),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, color = cor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Confirmar(titulo: String, texto: String, botao: String = "Excluir", confirmar: () -> Unit, cancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = cancelar,
        containerColor = Cores.CartaoAlto,
        title = { Text(titulo, fontWeight = FontWeight.Bold) },
        text = { Text(texto) },
        confirmButton = { TextButton(onClick = confirmar) { Text(botao, color = Cores.Despesa) } },
        dismissButton = { TextButton(onClick = cancelar) { Text("Cancelar") } },
    )
}

@Composable
fun Vazio(texto: String, modifier: Modifier = Modifier) {
    Text(texto, color = Cores.TextoSuave, style = MaterialTheme.typography.bodyMedium, modifier = modifier.padding(vertical = 8.dp))
}

/** Linha "rótulo ............ valor". */
@Composable
fun LinhaValor(rotulo: String, valor: String, cor: Color = Cores.Texto, bolinha: Color? = null, negrito: Boolean = false, tocar: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().then(if (tocar != null) Modifier.clickable(onClick = tocar) else Modifier).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (bolinha != null) { Bolinha(bolinha); Spacer(Modifier.width(12.dp)) }
        Text(rotulo, modifier = Modifier.weight(1f), fontWeight = if (negrito) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(valor, color = cor, fontWeight = if (negrito) FontWeight.Bold else FontWeight.SemiBold)
    }
}
