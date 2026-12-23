package com.financasalice.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.text.TextLayoutResult
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

/** As telas funcionando de verdade (sem emulador): roda em toda compilação. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h1600dp-xxhdpi") // alta: não precisa rolar para tocar
class TelasTest {
    @get:Rule val tela = createAndroidComposeRule<ComponentActivity>()
    private lateinit var r: Repositorio
    private val dez = YearMonth.of(2026, 12)

    @Before fun preparar() {
        Relogio.hoje = LocalDate.of(2026, 12, 23)
        r = Repositorio(ArmazenamentoMemoria()) { Relogio.hoje }
        Repositorio.usarNosTestes(r)
        Alice.jaFalou = true
        Preferencias.salvarOculto(tela.activity, false)
    }

    @After fun arrumar() { Relogio.hoje = LocalDate.now(); Alice.jaFalou = false }

    private val banco get() = r.dados.contas[1]
    private fun cat(nome: String) = r.dados.categorias.first { it.nome == nome }.id
    private fun gasto(nome: String, valor: Long, dia: Int, categoria: String, pago: Boolean = true) =
        r.adicionar(Lancamento(0, Tipo.DESPESA, valor, nome, dez.atDay(dia), cat(categoria), banco.id, pago = pago))

    private fun abrir() {
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { App() } }
        passar(500)
    }
    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)
    private fun toca(texto: String) { tela.onAllNodesWithText(texto)[0].performClick(); passar(800) }
    private fun tocaDescricao(texto: String) { tela.onAllNodesWithContentDescription(texto)[0].performClick(); passar(800) }
    private fun tem(texto: String, parte: Boolean = false) = tela.onAllNodesWithText(texto, substring = parte).fetchSemanticsNodes().isNotEmpty()

    @Test fun viradaDoMesComOAppAberto() {
        r.salvarFixa(ContaFixa(0, "Luz", 20_000, 5, true, null, banco.id, dez))
        abrir()
        assertTrue(tem("Dezembro"))
        Relogio.hoje = LocalDate.of(2027, 1, 2)
        tela.waitForIdle(); passar(500)
        assertTrue(tem("Janeiro"))
        assertTrue(r.dados.lancamentos.any { it.data == LocalDate.of(2027, 1, 5) })
        assertTrue(tem("Vence 05/01") || tem("Vence", parte = true))
    }

    @Test fun quemOlhavaOutroMesContinuaNele() {
        abrir()
        tocaDescricao("Mês anterior")
        Relogio.hoje = LocalDate.of(2027, 1, 2)
        tela.waitForIdle(); passar(500)
        assertTrue(tem("Novembro 2026"))
    }

    @Test fun faturaAtrasadaApareceEAbre() {
        r.salvarCartao(Cartao(0, "Azul", 500_000, 5, 12))
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 80_000, "Tênis", LocalDate.of(2026, 11, 1), cartaoId = r.dados.cartoes[0].id))
        abrir()
        assertTrue(tem("Fatura nov/26 · Azul"))
        assertTrue(tem("Atrasada · venceu", parte = true))
        toca("Pagar")
        assertTrue(tem("Pagar fatura (R$ 800,00)"))
    }

    @Test fun filtroContinuaDepoisDeAbrirUmGasto() {
        gasto("Feira", 5_000, 3, "Mercado"); gasto("Pizza", 6_000, 4, "Lazer")
        abrir()
        toca("Transações"); toca("Mercado")
        assertTrue(tem("Mercado em dezembro"))
        toca("Feira")
        assertTrue(tem("Editar despesa"))
        tocaDescricao("Voltar")
        assertTrue(tem("Mercado em dezembro"))
        assertFalse(tem("Pizza"))
        // Trocar de aba recomeça sem filtro
        toca("Principal"); toca("Transações")
        assertTrue(tem("Pizza"))
    }

    @Test @Config(sdk = [35], qualifiers = "w411dp-h700dp-xxhdpi")
    fun listaVoltaNoMesmoLugar() {
        (1..23).forEach { gasto("Gasto $it", 1_000L + it, it, "Mercado") }
        tela.setContent { TemaAlice { App() } }
        tela.onAllNodesWithText("Transações")[0].performClick()
        tela.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
        tela.waitForIdle()
        assertFalse(tem("Gasto 23"))
        val visivel = (1..23).filter { tem("Gasto $it") }.let { it[it.size / 2] } // um do meio: o de cima pode estar sob os filtros
        tela.onAllNodesWithText("Gasto $visivel")[0].performClick()
        tela.waitForIdle()
        assertTrue(tem("Editar despesa"))
        tela.onAllNodesWithContentDescription("Voltar")[0].performClick()
        tela.waitForIdle()
        assertTrue(tem("Gasto $visivel"))
        assertFalse(tem("Gasto 23"))
    }

    @Test fun aliceFalaACadaAbertura() {
        Alice.jaFalou = false
        abrir()
        assertTrue(tem("Alice"))
        passar(Alice.TEMPO_MS + 1_000)
        assertFalse(tem("Alice"))
        // Saiu e voltou logo: não repete
        Relogio.saiu(0); Relogio.voltou(5_000, Relogio.hoje); tela.waitForIdle(); passar(800)
        assertFalse(tem("Alice"))
        Relogio.saiu(0); Relogio.voltou(Relogio.FORA_MS, Relogio.hoje); tela.waitForIdle(); passar(800)
        assertTrue(tem("Alice"))
    }

    @Test fun avisaQuandoOArquivoNaoAbre() {
        val pasta = java.nio.file.Files.createTempDirectory("dados").toFile()
        java.io.File(pasta, "dados.json").writeText("{ arquivo estragado")
        Repositorio.usarNosTestes(Repositorio(ArmazenamentoArquivo(pasta)) { Relogio.hoje })
        abrir()
        assertTrue(tem("Não consegui abrir seus dados"))
        toca("Ver opções")
        assertFalse(tem("Não consegui abrir seus dados"))
        toca("Tentar abrir de novo")
        assertTrue(tem("Ainda não abriu", parte = true))
    }

    @Test fun avisaQuandoNaoDaParaSalvar() {
        var cheio = false
        val mem = ArmazenamentoMemoria()
        val repo = Repositorio(object : Armazenamento by mem { override fun gravar(texto: String) { if (cheio) throw java.io.IOException("cheio"); mem.gravar(texto) } }) { Relogio.hoje }
        Repositorio.usarNosTestes(repo)
        abrir()
        assertFalse(tem("Não deu para salvar"))
        cheio = true
        repo.salvarMeta(Meta(0, "Viagem", 100)); tela.waitForIdle(); passar(500)
        assertTrue(tem("Não deu para salvar"))
        cheio = false
        toca("Tentar de novo")
        assertFalse(tem("Não deu para salvar"))
        assertTrue("Viagem" in mem.texto!!)
    }

    @Test fun olhoFechadoEscondeAsContasFixas() {
        r.salvarFixa(ContaFixa(0, "Aluguel", 150_000, 28, true, null, banco.id, dez))
        Preferencias.salvarOculto(tela.activity, true)
        abrir()
        toca("Mais"); toca("Contas fixas")
        assertTrue(tem("Aluguel"))
        assertFalse(tem("1.500,00", parte = true))
    }

    /** Nenhum texto com dinheiro, aba ou botão termina em "..." ou some pela metade. */
    private fun nadaCortado(onde: String, extras: Set<String> = emptySet()) {
        val nos = tela.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes()
        nos.forEach { no ->
            val texto = no.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()
            if ("R$ " !in texto && texto !in extras) return@forEach
            val l = mutableListOf<TextLayoutResult>()
            no.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(l)
            l.forEach {
                // Meio pixel de arredondamento não é corte
                val cortado = (0 until it.lineCount).any(it::isLineEllipsized) || it.didOverflowHeight || (0 until it.lineCount).any { n -> it.getLineRight(n) > it.size.width + 1 }
                assertFalse("$onde: \"$texto\" cortado", cortado)
            }
        }
    }

    private fun conferirTelas() {
        r.salvarConta(banco.copy(saldoInicial = 123_456_789))
        r.adicionar(Lancamento(0, Tipo.RECEITA, 1_234_567, "Salário", dez.atDay(5), contaId = banco.id))
        gasto("Mercado do mês", 987_654, 6, "Mercado"); gasto("Aluguel", 150_000, 28, "Moradia", pago = false)
        abrir()
        val abas = Aba.entries.map { it.rotulo }.toSet()
        nadaCortado("Principal", abas)
        tocaDescricao("Novo lançamento")
        nadaCortado("Leque", abas + setOf("Transferência", "Receita", "Despesa cartão", "Despesa"))
        toca("Despesa")
        nadaCortado("Formulário", setOf("Despesa", "Receita", "Cartão", "Transf."))
        tocaDescricao("Voltar")
        toca("Transações"); nadaCortado("Transações", abas)
        toca("Mais"); nadaCortado("Mais", abas + GrupoMais.entries.map { it.name })
    }

    @Test @Config(sdk = [35], qualifiers = "w360dp-h1600dp-xhdpi")
    fun nadaCortadoEmCelularEstreito() = conferirTelas()

    @Test @Config(sdk = [35], qualifiers = "w360dp-h2200dp-xhdpi")
    fun nadaCortadoComLetraGrande() {
        RuntimeEnvironment.setFontScale(1.5f)
        try { conferirTelas() } finally { RuntimeEnvironment.setFontScale(1f) }
    }

    /** O cadastro de conta fixa usa as abas dentro de um diálogo. */
    @Test fun abasDentroDeDialogo() {
        var escolhida = "Despesa"
        tela.setContent { TemaAlice { AlertDialog({}, confirmButton = {}, text = { Segmentos(listOf("Despesa", "Receita"), escolhida, { it }, { escolhida = it }) }) } }
        tela.onAllNodesWithText("Receita")[0].performClick()
        assertEquals("Receita", escolhida)
    }
}
