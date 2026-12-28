package com.financasalice.app

import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import java.time.YearMonth

class MainActivity : ComponentActivity() {
    override fun onStart() { super.onStart(); Relogio.voltou(SystemClock.elapsedRealtime()) }
    override fun onStop() { Relogio.saiu(SystemClock.elapsedRealtime()); super.onStop() }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        Cores.escuro = Preferencias.escuro(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            TemaAlice {
                val primeiraVez = rememberSaveable { !Abertura.viuBoasVindas(this) }
                val intro = rememberSaveable { !Abertura.viuIntro(this) }
                var abertura by rememberSaveable { mutableStateOf(true) }
                // Ícones da barra de status: claros na abertura preta, escuros sobre o verde
                LaunchedEffect(abertura, Cores.escuro) {
                    val t = android.graphics.Color.TRANSPARENT
                    val estilo = if (abertura || Cores.escuro) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
                    enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
                }
                var boasVindas by rememberSaveable { mutableStateOf(primeiraVez) }
                var tutorial by rememberSaveable { mutableStateOf(!Tutorial.jaVisto(this)) }
                if (abertura) {
                    AberturaApp(intro) { Abertura.marcarVista(this); abertura = false }
                } else if (boasVindas) {
                    TelaBoasVindas { boasVindas = false }
                } else {
                    App(tutorial) { Tutorial.marcarVisto(this); tutorial = false }
                    VerificarAtualizacao()
                }
            }
        }
    }
}

/** Avisos sobre os arquivos do app: o que não abriu e o que não coube no celular. */
@Composable
private fun AvisosDosDados(repo: Repositorio, abrirBackup: () -> Unit) {
    if (repo.naoAbriu) AlertDialog(
        onDismissRequest = {}, containerColor = Cores.CartaoAlto,
        title = { Text("Não consegui abrir seus dados", fontWeight = FontWeight.Bold) },
        text = { Text("O arquivo original está guardado e nada foi apagado. Não desinstale o app. Em Backup e planilha você pode tentar abrir de novo, salvar uma cópia do original ou restaurar um backup.") },
        confirmButton = { TextButton(onClick = { repo.naoAbriu = false; abrirBackup() }) { Text("Ver opções") } },
        dismissButton = { TextButton(onClick = { repo.naoAbriu = false }) { Text("Depois") } },
    )
    if (repo.naoSalvou) AlertDialog(
        onDismissRequest = {}, containerColor = Cores.CartaoAlto,
        title = { Text("Não deu para salvar", fontWeight = FontWeight.Bold) },
        text = { Text("O celular parece estar sem espaço. Sua última mudança ainda não foi guardada: libere espaço sem fechar o app e tente de novo.") },
        confirmButton = { TextButton(onClick = { repo.gravar() }) { Text("Tentar de novo") } },
        dismissButton = { TextButton(onClick = { repo.naoSalvou = false }) { Text("Agora não") } },
    )
}

enum class Aba(val rotulo: String, val icone: ImageVector) {
    Principal("Principal", Icons.Filled.Home),
    Lancamentos("Transações", Icons.Filled.List),
    Planejamento("Planejamento", Icons.Filled.DateRange),
    Mais("Mais", Icons.Filled.MoreVert),
}

/** Preferências pequenas (esconder valores). */
object Preferencias {
    private fun p(ctx: Context) = ctx.getSharedPreferences("preferencias", Context.MODE_PRIVATE)
    fun oculto(ctx: Context) = p(ctx).getBoolean("oculto", false)
    fun salvarOculto(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("oculto", v).apply()
    fun escuro(ctx: Context) = p(ctx).getBoolean("escuro", false)
    fun salvarEscuro(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("escuro", v).apply()

    // Cada nível da bronca aparece uma vez por categoria por mês
    private fun chave(categoriaId: Long, mes: YearMonth, nivel: Int) = "bronca_${categoriaId}_$mes" + if (nivel > 1) "_n$nivel" else ""
    fun jaBrigou(ctx: Context, categoriaId: Long, mes: YearMonth, nivel: Int) = p(ctx).getBoolean(chave(categoriaId, mes, nivel), false)
    fun marcarBronca(ctx: Context, categoriaId: Long, mes: YearMonth, ate: Int) =
        p(ctx).edit().apply { (1..ate).forEach { putBoolean(chave(categoriaId, mes, it), true) } }.apply()

    // Aviso de gasto evitável: só aparece de novo no mês quando o total alcança uma comparação maior
    private fun chaveEvitavel(g: GrupoEvitavel, mes: YearMonth) = "evitavel_${g.name}_$mes"
    fun jaAvisouEvitavel(ctx: Context, a: Evitavel.Alerta, mes: YearMonth) = p(ctx).getLong(chaveEvitavel(a.grupo, mes), 0) >= a.comparacao.valor
    fun marcarEvitavel(ctx: Context, a: Evitavel.Alerta, mes: YearMonth) = p(ctx).edit().putLong(chaveEvitavel(a.grupo, mes), a.comparacao.valor).apply()
}

/** Telas internas, abertas por cima das abas. */
object Sub {
    const val CONTAS = "contas"
    const val CARTOES = "cartoes"
    const val CATEGORIAS = "categorias"
    const val FIXAS = "fixas"
    const val BACKUP = "backup"
    const val RELATORIO = "relatorio"
    const val SOBRE = "sobre"
    const val METAS = "metas"
    const val GATINHO = "gatinho"
    const val GRAFICOS = "graficos"
    const val CALENDARIO = "calendario"
    const val EVITAVEIS = "evitaveis"
    const val AVISOS = "avisos"
    fun fatura(cartaoId: Long, mes: YearMonth) = "fatura:$cartaoId:$mes"
}

@Composable
fun App(tutorial: Boolean = false, fimTutorial: () -> Unit = {}) {
    val ctx = LocalContext.current
    val repo = remember { Repositorio.doApp(ctx) }
    // Abrir um lançamento e voltar devolve a tela como estava (filtro, rolagem)
    val memoria = rememberSaveableStateHolder()
    var abaAtual by rememberSaveable { mutableStateOf(Aba.Principal) }
    val aba = abaAtual
    val irParaAba: (Aba) -> Unit = { if (it != abaAtual) { memoria.removeState(abaAtual.name); abaAtual = it } }
    var mesTexto by rememberSaveable { mutableStateOf(YearMonth.from(Relogio.hoje).toString()) }
    val mes = YearMonth.parse(mesTexto)
    var oculto by rememberSaveable { mutableStateOf(Preferencias.oculto(ctx)) }
    var subAtual by rememberSaveable { mutableStateOf<String?>(null) }
    val sub = subAtual
    // O que acabou de acontecer (salvou, pagou, excluiu), com "Desfazer" quando dá
    var recado by remember { mutableStateOf<Recado?>(null) }
    val abrirSub: (String?) -> Unit = { nova -> recado = null; subAtual?.let { if (it != nova) memoria.removeState(it) }; subAtual = nova }
    // Formulário: tipo novo ou id do lançamento sendo editado
    var formTipo by rememberSaveable { mutableStateOf<Tipo?>(null) }
    var formId by rememberSaveable { mutableStateOf<Long?>(null) }
    var menuAberto by rememberSaveable { mutableStateOf(false) }
    var novaConta by rememberSaveable { mutableStateOf(false) }
    var grupoMais by rememberSaveable { mutableStateOf(GrupoMais.Gerenciar) }
    // Versão 6: ganha as broncas de transporte e assinaturas (uma vez; se apagar, não voltam)
    LaunchedEffect(Unit) {
        val p = ctx.getSharedPreferences("preferencias", Context.MODE_PRIVATE)
        if (!p.getBoolean("avisos_v6", false)) { repo.completarAvisosPadrao(); p.edit().putBoolean("avisos_v6", true).apply() }
    }
    LaunchedEffect(Unit) { Avisos.agendar(ctx) }
    // Virou o mês com o app aberto: vai para o mês novo e lança as contas fixas dele
    var mesDeHoje by rememberSaveable { mutableStateOf(YearMonth.from(Relogio.hoje).toString()) }
    LaunchedEffect(Relogio.hoje) {
        val agora = YearMonth.from(Relogio.hoje).toString()
        if (agora != mesDeHoje) { if (mesTexto == mesDeHoje) mesTexto = agora; mesDeHoje = agora }
    }
    LaunchedEffect(Relogio.hoje, mesTexto, repo.dados.fixas) { repo.garantirFixas(YearMonth.parse(mesTexto)) }
    AvisosDosDados(repo) { formTipo = null; formId = null; abrirSub(Sub.BACKUP) }
    // Bronca do gatinho a mostrar: "categoriaId:mês:nível"
    var bronca by rememberSaveable { mutableStateOf<String?>(null) }
    bronca?.let { b ->
        val partes = b.split(":")
        val cat = partes[0].toLong()
        val m = YearMonth.parse(partes[1])
        val nivel = partes.getOrNull(2)?.toIntOrNull() ?: 1
        val aviso = repo.dados.avisos.firstOrNull { it.categoriaId == cat }
        val categoria = repo.dados.categoria(cat)
        if (aviso != null && categoria != null) {
            PopupGatinho(categoria, Calculos.gastoNaCategoria(repo.dados, cat, m), aviso.limite, nivel, oculto) { bronca = null }
        } else bronca = null
    }

    // Alice comentando o gasto evitável que acabou de ser salvo
    var alerta by remember { mutableStateOf<Evitavel.Alerta?>(null) }
    alerta?.let { a -> PopupEvitavel(a, oculto, verDetalhes = { alerta = null; abrirSub(Sub.EVITAVEIS) }) { alerta = null } }

    val mudarMes: (YearMonth) -> Unit = { mesTexto = it.toString() }
    // Abrir outra coisa encerra o "Desfazer" anterior: ele não pode passar por cima do que vier depois
    val abrirLancamento: (Lancamento) -> Unit = { recado = null; formId = it.id; formTipo = it.tipo }
    val novo: (Tipo) -> Unit = { recado = null; formId = null; formTipo = it; menuAberto = false }
    val trocarOculto = { oculto = !oculto; Preferencias.salvarOculto(ctx, oculto) }

    // Formulário por cima de tudo
    val ft = formTipo
    if (ft != null) {
        val existente = formId?.let { id -> repo.dados.lancamentos.firstOrNull { it.id == id } }
        FormLancamento(repo, ft, existente, salvo = { l ->
            if (existente == null) {
                recado = Recado(Recado.aoSalvar(repo.dados, l, Relogio.hoje, oculto))
                // O que acabou de ser lançado tem de aparecer: vai para o mês dele, sem filtro
                mesTexto = YearMonth.from(l.data).toString()
                memoria.removeState(Aba.Lancamentos.name)
            } else {
                recado = Recado(Recado.aoEditar(existente, l))
            }
            val aviso = Calculos.broncaPara(repo.dados, l)
            val m = YearMonth.from(l.data)
            val nivel = aviso?.let { Calculos.nivelBronca(Calculos.gastoNaCategoria(repo.dados, it.categoriaId, m), it.limite) } ?: 0
            if (aviso != null && nivel > 0 && !Preferencias.jaBrigou(ctx, aviso.categoriaId, m, nivel)) {
                Preferencias.marcarBronca(ctx, aviso.categoriaId, m, nivel)
                bronca = "${aviso.categoriaId}:$m:$nivel"
            } else Evitavel.alertaPara(repo.dados, l)?.let { a -> // um pop-up por vez: a bronca tem prioridade
                if (!Preferencias.jaAvisouEvitavel(ctx, a, m)) { Preferencias.marcarEvitavel(ctx, a, m); alerta = a }
            }
        }, excluidos = { l -> recado = Recado(if (l.size == 1) "Lançamento excluído." else "${l.size} parcelas excluídas.") { repo.devolver(l) } }) { formTipo = null; formId = null }
        return
    }

    val s = sub
    if (s != null) {
        BackHandler { abrirSub(null) }
        val voltar = { abrirSub(null) }
        Box(Modifier.fillMaxSize()) { memoria.SaveableStateProvider(s) { when {
            s == Sub.CONTAS -> TelaContas(repo, oculto, voltar)
            s == Sub.CARTOES -> TelaCartoes(repo, mes, oculto, voltar) { c, m -> abrirSub(Sub.fatura(c.id, m)) }
            s.startsWith("fatura:") -> {
                val partes = s.split(":")
                val cartao = repo.dados.cartao(partes[1].toLong())
                if (cartao == null) abrirSub(null)
                else TelaFatura(repo, cartao, YearMonth.parse(partes[2]), oculto, { abrirSub(Sub.CARTOES) }, abrirLancamento) { m -> abrirSub(Sub.fatura(cartao.id, m)) }
            }
            s == Sub.CATEGORIAS -> TelaCategorias(repo, voltar)
            s == Sub.FIXAS -> TelaFixas(repo, oculto, voltar)
            s == Sub.BACKUP -> TelaBackup(repo, voltar)
            s == Sub.RELATORIO -> TelaRelatorio(repo, mes, oculto, voltar)
            s == Sub.SOBRE -> TelaSobre(voltar)
            s == Sub.AVISOS -> TelaAvisos(repo, voltar)
            s == Sub.METAS -> TelaMetas(repo, oculto, voltar)
            s == Sub.GATINHO -> TelaGatinho(repo, voltar)
            s == Sub.GRAFICOS -> TelaGraficos(repo, mes, mudarMes, oculto, voltar)
            s == Sub.EVITAVEIS -> TelaEvitaveis(repo, mes, mudarMes, oculto, voltar, abrirLancamento)
            s == Sub.CALENDARIO -> TelaCalendario(repo, mes, mudarMes, oculto, voltar, abrirLancamento)
            else -> abrirSub(null)
        } }
        recado?.let { BarraRecado(it, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp)) { recado = null } } }
        return
    }

    if (menuAberto) BackHandler { menuAberto = false }
    else if (aba != Aba.Principal) BackHandler { irParaAba(Aba.Principal) }

    Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                memoria.SaveableStateProvider(aba.name) { when (aba) {
                    Aba.Principal -> TelaPrincipal(repo, mes, mudarMes, oculto, trocarOculto, abrirLancamento, abrirSub, { irParaAba(Aba.Lancamentos) }, { novaConta = true }, mostrarAlice = !tutorial) { l ->
                        repo.marcarPago(l, true)
                        recado = Recado("Pago: ${Formato.moeda(l.valor, oculto)} saiu de ${repo.dados.conta(l.contaId)?.nome ?: "conta"}.") { repo.marcarPago(l, false) }
                    }
                    Aba.Lancamentos -> TelaLancamentos(repo, mes, mudarMes, oculto, abrirLancamento)
                    Aba.Planejamento -> TelaPlanejamento(repo, mes, mudarMes, oculto, abrirSub)
                    Aba.Mais -> TelaMais(grupoMais, { grupoMais = it }, { Cores.escuro = it; Preferencias.salvarEscuro(ctx, it) }, abrirSub)
                } }
            }
            BarraAbas(aba) { irParaAba(it); menuAberto = false }
        }
        recado?.let { BarraRecado(it, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 104.dp)) { recado = null } }
        MenuMais(menuAberto, { menuAberto = it }, novo)
        // Primeira vez: a Alice ensina em 3 passos (a notificação dela só vem depois)
        if (tutorial) TutorialAlice(fimTutorial)
    }
    if (novaConta) EditarConta(null, { novaConta = false }) { repo.salvarConta(it); novaConta = false }
}

@Composable
private fun BarraAbas(aba: Aba, escolher: (Aba) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Cores.Barra)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Cores.Borda))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(68.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Aba.entries.forEachIndexed { i, a ->
                if (i == 2) Spacer(Modifier.width(76.dp)) // lugar do botão +
                val sel = a == aba
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(if (sel) Cores.BarraForte else Color.Transparent)
                        .clickable { escolher(a) }.padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(a.icone, contentDescription = null, tint = if (sel) Cores.Destaque else Cores.TextoBarraSuave, modifier = Modifier.size(22.dp))
                    TextoQueCabe(a.rotulo, 11.sp, Modifier.padding(horizontal = 2.dp), if (sel) Cores.Destaque else Cores.TextoBarraSuave, if (sel) FontWeight.Bold else FontWeight.Normal, entrelinha = 1.35.em)
                }
            }
        }
    }
}

/** Botão + no meio da barra. Aberto: Receita, Despesa, Despesa cartão e Transferência em leque. */
@Composable
private fun MenuMais(aberto: Boolean, mudar: (Boolean) -> Unit, novo: (Tipo) -> Unit) {
    val giro by animateFloatAsState(if (aberto) 45f else 0f, label = "giro")
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(aberto, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.78f))
                    .clickable(remember { MutableInteractionSource() }, null) { mudar(false) },
            )
        }
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) {
            AnimatedVisibility(aberto, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
                // Leque em arco em volta do botão +
                Box(Modifier.width(370.dp).height(260.dp)) {
                    ItemLeque("Transferência", Tipo.TRANSFERENCIA, Modifier.offset(3.dp, 120.dp)) { novo(Tipo.TRANSFERENCIA) }
                    ItemLeque("Receita", Tipo.RECEITA, Modifier.offset(76.dp, 41.dp)) { novo(Tipo.RECEITA) }
                    ItemLeque("Despesa cartão", Tipo.DESPESA_CARTAO, Modifier.offset(194.dp, 41.dp)) { novo(Tipo.DESPESA_CARTAO) }
                    ItemLeque("Despesa", Tipo.DESPESA, Modifier.offset(267.dp, 120.dp)) { novo(Tipo.DESPESA) }
                }
            }
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp).size(64.dp).clip(CircleShape).background(Cores.Destaque)
                    .border(4.dp, Cores.Barra, CircleShape).clickable { mudar(!aberto) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Add, contentDescription = if (aberto) "Fechar" else "Novo lançamento", tint = Color.White, modifier = Modifier.size(32.dp).rotate(giro))
            }
        }
    }
}

@Composable
private fun ItemLeque(texto: String, tipo: Tipo, modifier: Modifier, tocar: () -> Unit) {
    Column(modifier.width(100.dp).clickable(onClick = tocar), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(60.dp).clip(CircleShape).background(Cores.CartaoAlto).border(1.dp, Cores.Borda, CircleShape),
            contentAlignment = Alignment.Center,
        ) { IconeTipo(tipo, 46.dp) }
        Spacer(Modifier.height(6.dp))
        TextoQueCabe(texto, 13.sp, cor = Color.White, peso = FontWeight.SemiBold)
    }
}
