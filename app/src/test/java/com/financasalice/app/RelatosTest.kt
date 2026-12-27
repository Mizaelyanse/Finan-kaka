package com.financasalice.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

/** "Registro um gasto e não desconta" e "o app apaga meus dados": o caminho de quem usa, tela por tela. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h1600dp-xxhdpi")
class RelatosTest {
    @get:Rule val tela = createAndroidComposeRule<ComponentActivity>()
    private lateinit var r: Repositorio
    private val hoje = LocalDate.of(2026, 12, 27)

    @Before fun preparar() {
        Relogio.hoje = hoje
        r = Repositorio(ArmazenamentoMemoria()) { Relogio.hoje }
        Repositorio.usarNosTestes(r)
        Alice.jaFalou = true
        Preferencias.salvarOculto(tela.activity, false)
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { App() } }
        passar(500)
    }
    @After fun arrumar() { Relogio.hoje = LocalDate.now(); Alice.jaFalou = false }

    private fun passar(ms: Long) { tela.waitForIdle(); tela.mainClock.advanceTimeBy(ms); tela.waitForIdle() }
    private fun toca(texto: String) { tela.onAllNodesWithText(texto)[0].performClick(); passar(800) }
    private fun tocaDescricao(texto: String) { tela.onAllNodesWithContentDescription(texto)[0].performClick(); passar(800) }
    private fun tem(texto: String, parte: Boolean = true) = tela.onAllNodesWithText(texto, substring = parte).fetchSemanticsNodes().isNotEmpty()
    private fun novo(tipo: String, valor: String) {
        tocaDescricao("Novo lançamento"); toca(tipo)
        tela.onAllNodes(hasSetTextAction())[0].performTextReplacement(valor); passar(300)
    }
    private fun saldo() = Calculos.saldoTotal(r.dados, hoje)

    @Test fun gastoComumDesconta() {
        novo("Despesa", "5000"); toca("Salvar")
        assertEquals(-5_000L, saldo())
    }

    @Test fun gastoLancadoOlhandoOutroMesDescontaEAparece() {
        tocaDescricao("Próximo mês")
        novo("Despesa", "5000"); toca("Salvar")
        assertEquals(hoje, r.dados.lancamentos.single().data)
        assertEquals(-5_000L, saldo())
        assertTrue(tem("Dezembro"))
    }

    @Test fun gastoNovoSaiDaUltimaContaUsada() {
        val banco = r.dados.contas[1]
        r.adicionar(Lancamento(0, Tipo.DESPESA, 1_000, "Feira", hoje, contaId = banco.id))
        passar(300)
        novo("Despesa", "5000"); toca("Salvar")
        assertEquals(banco.id, r.dados.lancamentos.last().contaId)
    }

    @Test fun voltarSemSalvarPergunta() {
        novo("Despesa", "5000"); tocaDescricao("Voltar")
        assertTrue(tem("Sair sem salvar?"))
    }

    @Test fun compraNoCartaoAvisaQueSoSaiNaFatura() {
        r.salvarCartao(Cartao(0, "Azul", 500_000, 5, 12)); passar(300)
        novo("Despesa cartão", "5000"); toca("Salvar")
        assertTrue(tem("fatura de"))
        assertTrue(tem("quando você pagar"))
    }

    @Test fun pagarTemDesfazer() {
        r.adicionar(Lancamento(0, Tipo.DESPESA, 5_000, "Luz", hoje, contaId = r.dados.contas[0].id, pago = false)); passar(300)
        toca("Pagar")
        assertEquals(-5_000L, saldo())
        toca("Desfazer")
        assertEquals(0L, saldo())
    }

    @Test fun contaFixaDeContaExcluidaContinuaDescontando() {
        r.dados.contas.drop(1).forEach { r.excluirConta(it) }
        r.salvarFixa(ContaFixa(0, "Luz", 5_000, 28, true, null, r.dados.contas[0].id, YearMonth.of(2027, 1)))
        r.excluirConta(r.dados.contas[0])
        r.salvarConta(Conta(0, "Nova"))
        r.garantirFixas(YearMonth.of(2027, 1))
        r.marcarPago(r.dados.lancamentos.last(), true)
        assertEquals(-5_000L, saldo())
    }

    @Test fun sairSemSalvarSoFechaSeConfirmar() {
        novo("Despesa", "5000"); tocaDescricao("Voltar")
        toca("Cancelar")
        assertTrue(tem("R$ 50,00"))
        tocaDescricao("Voltar"); toca("Sair")
        assertTrue(tem("Contas"))
        assertTrue(r.dados.lancamentos.isEmpty())
    }

    @Test fun nadaPreenchidoVoltaDireto() {
        tocaDescricao("Novo lançamento"); toca("Despesa"); tocaDescricao("Voltar")
        assertTrue(!tem("Sair sem salvar?") && tem("Saldo atual em contas"))
    }

    @Test fun excluirTemDesfazer() {
        r.adicionar(Lancamento(0, Tipo.DESPESA, 5_000, "Feira", hoje, contaId = r.dados.contas[0].id)); passar(300)
        val antes = r.dados
        toca("Feira"); tocaDescricao("Excluir"); toca("Excluir")
        assertEquals(0L, saldo())
        toca("Desfazer")
        assertEquals(antes, r.dados)
    }

    @Test fun aPagarAvisaQueNaoSaiu() {
        novo("Despesa", "5000"); toca("Já pago"); toca("Salvar")
        assertTrue(tem("Só sai do saldo quando você tocar em Pagar"))
        assertEquals(0L, saldo())
    }

    @Test fun lancamentoNovoApareceMesmoComFiltro() {
        val cat = r.dados.categorias.first { it.nome == "Lazer" }.id
        r.adicionar(Lancamento(0, Tipo.DESPESA, 1_000, "Cinema", hoje, cat, r.dados.contas[0].id)); passar(300)
        toca("Transações"); toca("Receitas")
        novo("Despesa", "7700"); toca("Salvar")
        assertTrue(tem("-R$ 77,00"))
    }
}
