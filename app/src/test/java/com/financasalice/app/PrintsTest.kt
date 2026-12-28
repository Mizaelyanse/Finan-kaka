package com.financasalice.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/**
 * Prints das telas desenhadas no computador, com dados de exemplo.
 * Só roda quando pedido: gradle -Dprints=/pasta testDebugUnitTest --tests "*PrintsTest*"
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PrintsTest {
    @get:Rule val tela = createAndroidComposeRule<ComponentActivity>()
    private val pasta = System.getProperty("prints").orEmpty()

    @Before fun preparar() {
        assumeTrue(pasta.isNotEmpty())
        Repositorio.usarNosTestes(exemplo())
        tela.activity.actionBar?.hide()
    }

    /** Dados de demonstração: um mês típico de uma casa. */
    private fun exemplo(): Repositorio {
        val hoje = LocalDate.now()
        val r = Repositorio(ArmazenamentoMemoria()) { hoje }
        val d0 = r.dados
        val carteira = d0.contas[0]
        val banco = d0.contas[1]
        r.salvarConta(banco.copy(nome = "Nubank", banco = "nubank", saldoInicial = 250_000))
        r.salvarConta(carteira.copy(saldoInicial = 18_000))
        r.salvarConta(Conta(0, "Poupança", 600_000))
        r.salvarCartao(Cartao(0, "Cartão Nubank", 400_000, 5, 12))
        val cartao = r.dados.cartoes.first()
        fun cat(nome: String, despesa: Boolean = true) = r.dados.categorias.first { it.nome == nome && it.despesa == despesa }.id
        val m = YearMonth.from(hoje)
        fun dia(n: Int) = m.atDay(n.coerceAtMost(hoje.dayOfMonth))
        r.adicionar(Lancamento(0, Tipo.RECEITA, 520_000, "Salário", dia(5), cat("Salário", false), banco.id))
        r.adicionar(Lancamento(0, Tipo.RECEITA, 85_000, "Freela", dia(12), cat("Renda extra", false), banco.id))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 62_340, "Mercado do mês", dia(6), cat("Mercado"), banco.id))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 4_500, "Padaria", dia(9), cat("Alimentação"), carteira.id))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 18_000, "Gasolina", dia(10), cat("Transporte"), banco.id))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 9_990, "Internet", dia(8), cat("Contas da casa"), banco.id))
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 15_990, "Farmácia", dia(3), cat("Saúde"), cartaoId = cartao.id))
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 120_000, "Geladeira", dia(2), cat("Compras"), cartaoId = cartao.id), parcelas = 6)
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 8_900, "Pizza", dia(13), cat("Lazer"), cartaoId = cartao.id))
        r.adicionar(Lancamento(0, Tipo.TRANSFERENCIA, 30_000, "Reserva", dia(6), contaId = banco.id, contaDestinoId = r.dados.contas.last().id))
        r.salvarFixa(ContaFixa(0, "Aluguel", 150_000, 28, true, cat("Moradia"), banco.id, m))
        r.salvarFixa(ContaFixa(0, "Luz", 21_000, 25, true, cat("Contas da casa"), banco.id, m))
        r.salvarMeta(Meta(0, "Viagem de férias", 800_000, 310_000, hoje.plusMonths(7)))
        r.salvarMeta(Meta(0, "Reserva de emergência", 1_500_000, 600_000))
        r.salvarOrcamento(cat("Mercado"), 80_000)
        r.salvarOrcamento(cat("Alimentação"), 40_000)
        r.salvarOrcamento(cat("Lazer"), 10_000)
        return r
    }

    /** Desenha todas as janelas abertas (tela, menus e diálogos), como o print do celular. */
    private fun print(nome: String, espera: Long = 1200) {
        tela.mainClock.advanceTimeBy(espera)
        tela.waitForIdle()
        val raiz = tela.activity.window.decorView
        val bmp = Bitmap.createBitmap(raiz.width, raiz.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        val global = wmg.getMethod("getInstance").invoke(null)
        @Suppress("UNCHECKED_CAST")
        val janelas = wmg.getDeclaredField("mViews").apply { isAccessible = true }.get(global) as List<View>
        janelas.filter { it.isShown || it == raiz }.forEach { v ->
            val lp = v.layoutParams as? WindowManager.LayoutParams
            val dialogo = v != raiz && lp != null && lp.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0
            if (dialogo) c.drawColor(android.graphics.Color.argb((lp!!.dimAmount * 255).toInt(), 0, 0, 0))
            val xy = if (dialogo) intArrayOf((raiz.width - v.width) / 2, (raiz.height - v.height) / 2)
                else IntArray(2).also { v.getLocationOnScreen(it) }
            c.save(); c.translate(xy[0].toFloat(), xy[1].toFloat()); v.draw(c); c.restore()
        }
        File(pasta).mkdirs()
        File(pasta, "$nome.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun clica(texto: String) {
        tela.onAllNodesWithText(texto)[0].apply { runCatching { performScrollTo() } }.performClick()
        tela.mainClock.advanceTimeBy(800)
    }

    private fun clicaDescricao(texto: String) {
        tela.onAllNodesWithContentDescription(texto)[0].performClick()
        tela.mainClock.advanceTimeBy(800)
    }

    private fun abrir() {
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { App() } }
        tela.mainClock.advanceTimeBy(500)
    }

    @Test fun abertura() {
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { AberturaApp(true) {} } }
        var t = 0L
        listOf(900L, 1_400L, 1_700L, 2_900L, 3_900L, 5_300L).forEachIndexed { i, ate ->
            print("01_intro_$i", espera = ate - t); t = ate
        }
    }

    @Test fun aberturaNormal() {
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { AberturaApp(false) {} } }
        print("02_abertura")
    }

    @Test fun boasVindas() {
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { TelaBoasVindas {} } }
        print("02b_boas_vindas")
        clica("Não gostei")
        print("02c_boas_vindas_fugindo")
    }

    @Test fun tutorial() {
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { App(tutorial = true) } }
        tela.mainClock.advanceTimeBy(500)
        print("02d_tutorial_1")
        clica("Bora")
        print("02e_tutorial_2")
        clica("Entendi")
        print("02f_tutorial_3")
    }

    @Test fun noturno() {
        Cores.escuro = true
        try {
            abrir()
            print("20_noite_principal")
            clica("Transações")
            print("21_noite_transacoes")
            clica("Mais")
            print("22_noite_mais")
            clica("Sobre")
            tela.onAllNodesWithText("Sobre")[1].performClick()
            print("24_noite_sobre")
            clicaDescricao("Voltar")
            clicaDescricao("Novo lançamento")
            clica("Despesa")
            print("23_noite_despesa")
        } finally { Cores.escuro = false }
    }

    @Test fun gatinho() {
        tela.mainClock.autoAdvance = false
        val c = Categoria(1, "Alimentação", true, 0xFFC9A66B)
        tela.setContent { TemaAlice { PopupGatinho(c, 34_250, 30_000) {} } }
        print("14_bronca_gatinho")
    }

    // Diálogo com campo de texto nunca termina no Robolectric: a lista e os campos são testados em separado.
    @Test fun listaDeBancos() {
        var escolhido = ""
        tela.setContent { TemaAlice { EscolherBanco({}) { escolhido = it } } }
        print("27_escolher_banco")
        tela.onAllNodesWithText("Itaú")[0].performClick()
        assertEquals("itau", escolhido)
    }

    @Test fun camposDaConta() {
        var trocou = false
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { Box(Modifier.fillMaxSize().background(Cores.CartaoAlto).padding(24.dp)) { CamposConta("itau", { trocou = true }, "Itaú", {}, 125_000, {}, false, {}) } } }
        print("28_conta_itau")
        clica("Banco")
        assertEquals(true, trocou)
    }

    @Test fun contasComIcone() {
        Alice.jaFalou = true
        val r = Repositorio.doApp(tela.activity)
        r.salvarConta(Conta(0, "Itaú", 125_000, banco = "itau")); r.salvarConta(Conta(0, "Caixa", 40_000, banco = "caixa"))
        abrir()
        print("29_contas_com_icone")
    }

    /** Filtro por cor da categoria (pedido de usuária): toca na cor e vê só aquela categoria. */
    @Test fun filtroPorCategoria() {
        Alice.jaFalou = true
        val r = Repositorio.doApp(tela.activity)
        val conta = r.dados.contas[0].id
        val m = LocalDate.now().withDayOfMonth(1)
        listOf(Triple("Lanchonete do Zé", 1_195L, 15), Triple("Sorveteria", 2_600L, 12), Triple("Espetinho", 3_800L, 7), Triple("Marmita", 1_808L, 3)).forEach { (n, v, dia) ->
            r.adicionar(Lancamento(0, Tipo.DESPESA, v, n, m.withDayOfMonth(dia), r.dados.categorias.first { it.nome == "Alimentação" }.id, conta))
        }
        r.adicionar(Lancamento(0, Tipo.DESPESA, 10_000, "Ração", m.withDayOfMonth(9), r.dados.categorias.first { it.nome == "Pets" }.id, conta))
        abrir()
        clica("Transações")
        print("25_filtro_todas")
        clica("Alimentação")
        print("26_filtro_alimentacao")
        tela.onAllNodesWithText("Lanchonete do Zé").assertCountEquals(1)
        tela.onAllNodesWithText("Ração").assertCountEquals(0)
        tela.onAllNodesWithText("5 lançamentos").assertCountEquals(1)
        clica("Alimentação") // de novo: volta para todas
        tela.onAllNodesWithText("5 lançamentos").assertCountEquals(0)
    }

    /** Fluxo inteiro: digita "iFood", o app marca sozinho, salva e a Alice comenta. */
    @Test @Config(sdk = [35], qualifiers = "w411dp-h1500dp-xxhdpi") // alta: rolar com o relógio parado trava o teste
    fun evitaveis() {
        Alice.jaFalou = true
        val r = Repositorio.doApp(tela.activity)
        r.dados.avisos.forEach { r.excluirAviso(it.categoriaId) }
        val banco = r.dados.contas[1].id
        val hoje = LocalDate.now()
        fun g(v: Long, n: String, atras: Long) = r.adicionar(Lancamento(0, Tipo.DESPESA, v, n, hoje.minusDays(atras), contaId = banco, evitavel = true))
        g(46_000, "iFood", 40); g(58_900, "iFood", 1); g(8_990, "Pizza", 2)
        g(2_300, "Uber", 1); g(1_850, "Uber", 3); g(3_100, "Uber", 4); g(12_990, "Shopee", 5); g(4_700, "Só um docinho", 6)
        abrir()
        clicaDescricao("Novo lançamento"); clica("Despesa")
        tela.onNode(hasSetTextAction() and hasText("R$ 0,00")).performTextReplacement("6590")
        tela.onNode(hasSetTextAction() and hasText("Descrição (ex.: mercado)")).performTextReplacement("iFood")
        tela.mainClock.advanceTimeBy(300)
        print("17_form_evitavel")
        clica("Salvar")
        print("18_alice_evitavel")
        clica("Quero ver o estrago")
        print("19_evitaveis")
        clicaDescricao("Voltar")
        print("19b_quadro_principal")
    }

    /** O botão "Gasto evitável" fica no fim do formulário: dá para rolar até ele e tocar. */
    @Test fun rolaAteGastoEvitavel() {
        tela.setContent { TemaAlice { FormLancamento(Repositorio.doApp(tela.activity), Tipo.DESPESA, null) {} } }
        tela.onAllNodesWithText("Gasto evitável")[0].performScrollTo().performClick()
        tela.onAllNodesWithText("Gasto evitável")[0].performScrollTo().assertIsDisplayed()
    }

    /** Fatura atrasada em "Contas a pagar" e os textos de aviso. */
    @Test @Config(sdk = [35], qualifiers = "w411dp-h1500dp-xxhdpi")
    fun contasAPagar() {
        Alice.jaFalou = true
        val r = Repositorio.doApp(tela.activity)
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 45_000, "Tênis", LocalDate.now().minusMonths(1).withDayOfMonth(1), cartaoId = r.dados.cartoes[0].id))
        abrir()
        print("30_contas_a_pagar")
    }

    @Test @Config(sdk = [35], qualifiers = "w411dp-h1100dp-xxhdpi")
    fun desfazerRestauracao() {
        Repositorio.doApp(tela.activity).let { it.importar(it.exportar()) }
        abrir()
        clica("Mais"); clica("Backup e restaurar")
        print("31_backup")
    }

    @Test @Config(sdk = [35], qualifiers = "w360dp-h720dp-xhdpi")
    fun celularEstreitoELetraGrande() {
        Alice.jaFalou = true
        org.robolectric.RuntimeEnvironment.setFontScale(1.5f)
        try {
            abrir()
            print("32_letra_grande_principal")
            clicaDescricao("Novo lançamento")
            print("33_letra_grande_leque")
            clica("Despesa")
            print("34_letra_grande_form")
        } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    }

    @Test @Config(sdk = [35], qualifiers = "w360dp-h720dp-xhdpi")
    fun celularEstreito() {
        Alice.jaFalou = true
        abrir()
        print("35_estreito_principal")
        clica("Transações")
        print("36_estreito_transacoes")
    }

    @Test fun gatinhoMoto() {
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { PopupGatinho(Categoria(4, "Transporte", true, 0xFF6C8EBF), 46_000, 30_000, 2) {} } }
        print("15_bronca_transporte")
    }

    @Test fun gatinhoControle() {
        tela.mainClock.autoAdvance = false
        tela.setContent { TemaAlice { PopupGatinho(Categoria(11, "Assinaturas", true, 0xFF5F7A8C), 21_970, 10_000, 3) {} } }
        print("16_bronca_assinaturas")
    }

    @Test @Config(sdk = [35], qualifiers = "w411dp-h1600dp-xxhdpi") // alta: rolar com o relógio parado trava o teste
    fun recadoECopias() {
        val pasta = java.nio.file.Files.createTempDirectory("prints").toFile()
        var dia = LocalDate.of(2026, 12, 24)
        val r = Repositorio(ArmazenamentoArquivo(pasta) { dia }) { dia }
        repeat(4) { r.adicionar(Lancamento(0, Tipo.DESPESA, 5_000, "Feira", dia, contaId = r.dados.contas[0].id)); dia = dia.plusDays(1) }
        r.adicionar(Lancamento(0, Tipo.DESPESA, 12_000, "Luz", dia, contaId = r.dados.contas[0].id, pago = false))
        Repositorio.usarNosTestes(r)
        abrir()
        tela.waitForIdle()
        clica("Pagar"); tela.waitForIdle(); tela.mainClock.advanceTimeBy(500)
        print("35_recado_pagar")
        clica("Mais"); clica("Backup e restaurar")
        print("36_copias_automaticas")
    }

    @Test @Config(sdk = [35], qualifiers = "w411dp-h1600dp-xxhdpi") // alta: rolar com o relógio parado trava o teste
    fun funcoesNovas() {
        val r = Repositorio.doApp(tela.activity); val hoje = LocalDate.now()
        r.moverMeta(r.dados.metas.first(), r.dados.contas.first { !it.arquivada }.id, 15_000, true)
        r.salvarFixa(ContaFixa(0, "Streaming", 3_990, 28, true, null, null, YearMonth.from(hoje).plusMonths(1), cartaoId = r.dados.cartoes[0].id))
        r.adicionar(Lancamento(0, Tipo.DESPESA, 12_000, "Luz", hoje, contaId = r.dados.contas[0].id, pago = false))
        abrir(); tela.waitForIdle()
        print("37_principal_nova")
        clica("Mais"); clica("Contas fixas"); print("38_fixa_no_cartao"); clicaDescricao("Voltar")
        clica("Avisos de vencimento"); print("39_avisos")
    }

    @Test fun telas() {
        abrir()
        print("03_principal")
        clicaDescricao("Novo lançamento")
        print("04_menu_mais")
        clica("Despesa")
        print("05_nova_despesa")
        clicaDescricao("Voltar")
        clica("Transações")
        print("06_transacoes")
        clica("Planejamento")
        print("07_planejamento")
        clica("Mais")
        print("08_mais_gerenciar")
        clica("Acompanhar")
        print("09_mais_acompanhar")
        clica("Gráficos")
        print("10_graficos")
        clicaDescricao("Voltar")
        clica("Calendário")
        print("11_calendario")
        clicaDescricao("Voltar")
        clica("Gerenciar")
        clica("Metas")
        print("12_metas")
        clicaDescricao("Voltar")
        clica("Cartões de crédito")
        clica("Ver fatura")
        print("13_fatura")
    }
}
