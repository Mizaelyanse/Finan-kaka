package com.financasalice.app

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import org.robolectric.Shadows.shadowOf
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

/** Segunda auditoria (versão 24): cada erro encontrado tem o seu teste para não voltar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h1600dp-xxhdpi")
class Auditoria2Test {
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
    @After fun arrumar() { Relogio.hoje = LocalDate.now(); Alice.jaFalou = false; Cores.escuro = false }

    private fun passar(ms: Long) { tela.waitForIdle(); tela.mainClock.advanceTimeBy(ms); tela.waitForIdle() }
    private fun toca(texto: String) { tela.onAllNodesWithText(texto)[0].performClick(); passar(800) }
    private fun tocaDescricao(texto: String) { tela.onAllNodesWithContentDescription(texto)[0].performClick(); passar(800) }
    private fun tem(texto: String) = tela.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun escreve(campo: Int, valor: String) { tela.onAllNodes(hasSetTextAction())[campo].performTextReplacement(valor); passar(300) }
    private fun gasto(nome: String, pago: Boolean = true, data: LocalDate = hoje) {
        r.adicionar(Lancamento(0, Tipo.DESPESA, 5_000, nome, data, contaId = r.dados.contas[0].id, pago = pago)); passar(300)
    }

    // ---- Diálogo com campo de texto nunca "descansa" no Robolectric: lê as janelas direto, sem esperar ----
    private fun nos(): List<SemanticsNode> {
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        @Suppress("UNCHECKED_CAST")
        val janelas = wmg.getDeclaredField("mViews").apply { isAccessible = true }.get(wmg.getMethod("getInstance").invoke(null)) as List<View>
        val saida = mutableListOf<SemanticsNode>()
        fun no(n: SemanticsNode) { saida += n; n.children.forEach(::no) }
        fun ver(v: View) { if (v is RootForTest) no(v.semanticsOwner.rootSemanticsNode); if (v is ViewGroup) (0 until v.childCount).forEach { ver(v.getChildAt(it)) } }
        // Com um diálogo aberto, só dá para tocar nele
        ver(janelas.last { it.isShown })
        return saida
    }
    private fun andar(ms: Long = 400) { Snapshot.sendApplyNotifications(); shadowOf(Looper.getMainLooper()).idle(); tela.mainClock.advanceTimeBy(ms); shadowOf(Looper.getMainLooper()).idle() }
    private fun SemanticsNode.nome() = (config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: "") + (config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "")
    private fun SemanticsNode.tocar() = config.getOrNull(SemanticsActions.OnClick)?.action?.invoke()
    private fun botao(nome: String, parte: Boolean = false) = nos().last { it.config.contains(SemanticsActions.OnClick) && (it.nome() == nome || (parte && nome in it.nome())) }

    @Test fun doisToquesEmSalvarLancamUmaVezSo() {
        tocaDescricao("Novo lançamento"); toca("Despesa"); escreve(0, "5000")
        val tocar = tela.onAllNodes(hasText("Salvar") and hasClickAction())[0].fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        tela.runOnUiThread { tocar(); tocar() }
        passar(500)
        assertEquals(1, r.dados.lancamentos.size)
    }

    @Test fun doisToquesEmPagarFaturaPagamUmaVezSo() {
        r.salvarCartao(Cartao(0, "Azul", 500_000, 5, 12))
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 8_000, "Tênis", LocalDate.of(2026, 11, 20), cartaoId = r.dados.cartoes[0].id)); passar(300)
        toca("Pagar"); botao("Pagar fatura (R$ 80,00)").tocar(); andar()
        val pagar = botao("Pagar"); pagar.tocar(); pagar.tocar(); andar()
        assertEquals(1, r.dados.lancamentos.count { it.tipo == Tipo.PAGAMENTO_FATURA })
    }

    @Test fun desfazerNaoPassaPorCimaDeUmaEdicao() {
        gasto("Luz", pago = false)
        toca("Pagar"); toca("Luz"); escreve(0, "9900"); toca("Salvar alterações")
        if (tem("Desfazer")) toca("Desfazer")
        assertEquals(9_900L, r.dados.lancamentos.single().valor)
    }

    @Test fun compraNovaVemComOUltimoCartao() {
        r.salvarCartao(Cartao(0, "Azul", 500_000, 5, 12)); r.salvarCartao(Cartao(0, "Roxo", 500_000, 5, 12))
        val roxo = r.dados.cartoes[1].id
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 8_000, "Tênis", hoje, cartaoId = roxo)); passar(300)
        tocaDescricao("Novo lançamento"); toca("Despesa cartão"); escreve(0, "5000"); toca("Salvar")
        assertEquals(roxo, r.dados.lancamentos.last().cartaoId)
    }

    @Test fun gatinhoRespeitaOOlhoFechado() {
        Preferencias.salvarOculto(tela.activity, true)
        val c = r.dados.categorias.first { it.nome == "Lazer" }
        tela.activity.setContentView(androidx.compose.ui.platform.ComposeView(tela.activity).apply { setContent { TemaAlice { App() } } })
        passar(500)
        r.salvarAviso(AvisoGato(c.id, 1_000)); passar(300)
        tocaDescricao("Novo lançamento"); toca("Despesa"); escreve(0, "777700"); toca("Lazer"); toca("Salvar")
        assertTrue(tem("Bronca nível"))
        assertFalse(tem("7.777,00"))
    }

    @Test @Config(sdk = [35], qualifiers = "w360dp-h500dp-xhdpi")
    fun cadastroDeCartaoRolaEmTelaPequena() {
        toca("Mais"); botao("Limite, faturas e pagamento", parte = true).tocar(); andar(800)
        botao("+ Novo cartão").tocar(); andar(800)
        assertTrue(nos().any { "Dia do vencimento" in it.nome() })
        assertTrue(nos().any { it.config.contains(SemanticsActions.ScrollBy) })
    }

    @Test fun calendarioContinuaNoDiaEscolhido() {
        gasto("Feira", data = LocalDate.of(2026, 12, 9))
        toca("Mais"); toca("Acompanhar"); toca("Calendário"); toca("9"); toca("Feira"); tocaDescricao("Voltar")
        assertTrue(tem("Feira"))
    }

    @Test fun naoPagoContinuaNaoPagoAoMudarAData() {
        tocaDescricao("Novo lançamento"); toca("Despesa"); escreve(0, "5000"); toca("Já pago")
        botao("Data, 27/12/2026", parte = true).tocar(); andar(800)
        nos().first { it.config.contains(SemanticsActions.OnClick) && "December 20," in it.nome() }.tocar(); andar()
        botao("OK").tocar(); andar(800)
        toca("Salvar")
        val l = r.dados.lancamentos.single()
        assertEquals(LocalDate.of(2026, 12, 20), l.data)
        assertFalse(l.pago)
    }

    @Test fun salvarFicaAcimaDoTeclado() {
        tocaDescricao("Novo lançamento"); toca("Despesa")
        val teclado = 1_000
        val raiz = tela.activity.window.decorView
        tela.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(raiz, WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, teclado)).setVisible(WindowInsetsCompat.Type.ime(), true).build()) }
        passar(500)
        val b = tela.onAllNodes(hasText("Salvar") and hasClickAction())[0].fetchSemanticsNode().boundsInRoot
        assertTrue("botão até ${b.bottom} de ${raiz.height}", b.bottom <= raiz.height - teclado)
    }

    @Test fun editarParaOutroMesDizParaOndeFoi() {
        gasto("Feira", data = LocalDate.of(2026, 12, 9))
        assertEquals("Salvo. Este lançamento agora está em janeiro 2027.", Recado.aoEditar(r.dados.lancamentos[0], r.dados.lancamentos[0].copy(data = LocalDate.of(2027, 1, 9))))
    }

    /** Toca em tudo, sem ordem: não pode travar nem fechar sozinho. */
    @Test fun macacoSolto1() = macaco(7)
    @Test fun macacoSolto2() = macaco(99)
    @Test fun macacoSolto3() = macaco(2026)
    private fun macaco(semente: Int) {
        r.salvarCartao(Cartao(0, "Azul", 500_000, 5, 12))
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 80_000, "Tênis", LocalDate.of(2026, 11, 1), cartaoId = r.dados.cartoes[0].id), 3)
        r.salvarFixa(ContaFixa(0, "Luz", 20_000, 5, true, null, r.dados.contas[0].id, YearMonth.of(2026, 11)))
        r.salvarMeta(Meta(0, "Viagem", 100_000, 90_000)); r.salvarFixa(ContaFixa(0, "Streaming", 3_990, 28, true, null, null, YearMonth.of(2026, 12), cartaoId = r.dados.cartoes[0].id)); gasto("ifood")
        val s = Random(semente)
        val fim = System.currentTimeMillis() + 25_000
        val caminho = ArrayDeque<String>(); val lugares = mutableSetOf<String>(); var toques = 0
        try {
            while (System.currentTimeMillis() < fim && toques < 700) {
                val todos = nos()
                val alvo = todos.filter { it.config.contains(SemanticsActions.OnClick) && !it.config.contains(SemanticsProperties.Disabled) }.random(s)
                caminho += alvo.nome(); lugares += alvo.nome(); if (caminho.size > 12) caminho.removeFirst()
                todos.filter { it.config.contains(SemanticsActions.SetText) }.forEach { if (s.nextInt(3) == 0) it.config[SemanticsActions.SetText].action?.invoke(AnnotatedString("${s.nextInt(99_999)}")) }
                alvo.tocar(); andar(); toques++
                assertEquals(r.dados, Json.ler(r.exportar()))
            }
        } catch (e: Throwable) { throw AssertionError("depois de $toques toques: ${caminho.joinToString(" > ")} :: $e", e) }
        println("MACACO $toques toques, ${lugares.size} botões diferentes, ${r.dados.lancamentos.size} lançamentos")
        assertTrue("só $toques toques", toques > 100)
    }
}
