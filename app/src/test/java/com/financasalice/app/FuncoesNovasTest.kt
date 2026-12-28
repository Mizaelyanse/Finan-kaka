package com.financasalice.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/** Metas que descontam do saldo, conta fixa no cartão e avisos de vencimento. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FuncoesNovasTest {
    /** Os avisos de mudança na tela são entregues agora: pendurados, congelariam os testes de tela que vêm depois. */
    @After fun entregarAvisos() { Snapshot.sendApplyNotifications(); shadowOf(Looper.getMainLooper()).idle() }

    private var hoje = LocalDate.of(2026, 12, 10)
    private val mem = ArmazenamentoMemoria()
    private val r = Repositorio(mem) { hoje }
    private val dez = YearMonth.of(2026, 12)
    private val banco get() = r.dados.contas[1]
    private fun saldo() = Calculos.saldoTotal(r.dados, hoje)
    private fun meta() = r.dados.metas.single()
    private fun naMeta() = Calculos.guardadoNa(r.dados, meta())
    private fun cartao(fecha: Int = 20, vence: Int = 28): Cartao { r.salvarCartao(Cartao(0, "Azul", 100_000, fecha, vence)); return r.dados.cartoes.last() }
    private fun streaming(c: Cartao, dia: Int = 15) = r.salvarFixa(ContaFixa(0, "Streaming", 4_000, dia, true, null, null, dez, cartaoId = c.id))
    private fun compras() = r.dados.lancamentos.filter { it.tipo == Tipo.DESPESA_CARTAO }

    // ---------------- Metas ----------------

    @Test fun guardarTiraDoSaldoERetirarDevolve() {
        r.salvarConta(banco.copy(saldoInicial = 50_000)); r.salvarMeta(Meta(0, "Viagem", 100_000))
        r.moverMeta(meta(), banco.id, 10_000, true)
        assertEquals(40_000L, saldo()); assertEquals(10_000L, naMeta())
        assertEquals(0L, Calculos.gastos(r.dados, dez)) // guardar não é gastar
        r.moverMeta(meta(), banco.id, 4_000, false)
        assertEquals(44_000L, saldo()); assertEquals(6_000L, naMeta())
        assertEquals(0L, Calculos.resumo(r.dados, dez).receitas)
        assertEquals(r.dados, Json.ler(r.exportar()))
    }

    @Test fun oQueJaEstavaNaMetaNaoViraDinheiroNovo() {
        r.salvarMeta(Meta(0, "Viagem", 100_000, 30_000)) // de antes desta versão: nunca saiu do saldo
        assertEquals(0L, saldo())
        r.moverMeta(meta(), banco.id, 5_000, true)
        r.moverMeta(meta(), banco.id, 12_000, false) // 5.000 voltam para a conta; 7.000 já não eram do saldo
        assertEquals(0L, saldo()); assertEquals(23_000L, naMeta())
    }

    @Test fun mudarOuExcluirOLancamentoMudaAMeta() {
        r.salvarMeta(Meta(0, "Viagem", 100_000)); r.moverMeta(meta(), banco.id, 5_000, true)
        r.salvar(r.dados.lancamentos.single().copy(valor = 8_000))
        assertEquals(8_000L, naMeta()); assertEquals(-8_000L, saldo())
        r.excluir(r.dados.lancamentos.single())
        assertEquals(0L, naMeta()); assertEquals(0L, saldo())
    }

    @Test fun excluirAMetaDevolveODinheiro() {
        r.salvarMeta(Meta(0, "Viagem", 100_000, 1_000)); r.moverMeta(meta(), banco.id, 5_000, true)
        r.excluirMeta(meta())
        assertEquals(0L, saldo()); assertTrue(r.dados.lancamentos.isEmpty())
    }

    // ---------------- Conta fixa no cartão ----------------

    @Test fun assinaturaEntraNaFaturaTodoMes() {
        val c = cartao(); streaming(c); r.garantirFixas(dez.plusMonths(2))
        assertEquals(listOf(dez, dez.plusMonths(1), dez.plusMonths(2)), compras().map { it.faturaRef })
        assertEquals(4_000L, Calculos.totalFatura(r.dados, c, dez))
        assertEquals(0L, saldo()); assertTrue(Calculos.aPagar(r.dados, dez).isEmpty())
        // A dos próximos meses ainda não toma limite
        assertEquals(0L, Calculos.limiteUsado(r.dados, c, hoje))
        hoje = LocalDate.of(2026, 12, 15); assertEquals(4_000L, Calculos.limiteUsado(r.dados, c, hoje))
        assertEquals(r.dados, Json.ler(r.exportar()))
    }

    @Test fun diaQueJaPassouComecaNoMesQueVem() {
        val c = cartao(); streaming(c, dia = 5); r.garantirFixas(dez.plusMonths(1))
        assertEquals(listOf(LocalDate.of(2027, 1, 5)), compras().map { it.data })
    }

    @Test fun trocarDeContaParaCartaoMudaSoOsProximosMeses() {
        val c = cartao()
        r.salvarFixa(ContaFixa(0, "Academia", 9_000, 12, true, null, banco.id, dez)); r.garantirFixas(dez.plusMonths(2))
        r.salvarFixa(r.dados.fixas.single().copy(cartaoId = c.id, contaId = null, valor = 9_500))
        assertEquals(listOf(Tipo.DESPESA, Tipo.DESPESA_CARTAO, Tipo.DESPESA_CARTAO), r.dados.lancamentos.map { it.tipo })
        assertEquals(9_500L, Calculos.totalFatura(r.dados, c, dez.plusMonths(1)))
        r.salvarFixa(r.dados.fixas.single().copy(cartaoId = null, contaId = banco.id))
        assertEquals(listOf(false, false, false), r.dados.lancamentos.map { it.pago })
        assertTrue(r.dados.lancamentos.all { it.contaId == banco.id && it.faturaRef == null })
    }

    @Test fun excluirAAssinaturaDeixaOQueJaFoiCobrado() {
        val c = cartao(); streaming(c); r.garantirFixas(dez.plusMonths(2))
        hoje = LocalDate.of(2026, 12, 20); r.excluirFixa(r.dados.fixas.single())
        assertEquals(listOf(LocalDate.of(2026, 12, 15)), compras().map { it.data })
    }

    @Test fun excluirOCartaoNaoPerdeAAssinatura() {
        val c = cartao(); streaming(c); r.garantirFixas(dez.plusMonths(1)); r.excluirCartao(c)
        val f = r.dados.fixas.single()
        assertNull(f.cartaoId); assertNotNull(f.contaId)
        assertEquals(Tipo.DESPESA, r.dados.lancamentos.last().tipo); assertFalse(r.dados.lancamentos.last().pago)
    }

    @Test fun repetirTodoMesNaCompraDoCartao() {
        val c = cartao()
        r.adicionarRecorrente(Lancamento(0, Tipo.DESPESA_CARTAO, 4_000, "Música", hoje, cartaoId = c.id)); r.garantirFixas(dez.plusMonths(1))
        assertEquals(listOf(dez, dez.plusMonths(1)), compras().map { it.faturaRef })
        assertEquals(c.id, r.dados.fixas.single().cartaoId)
    }

    // ---------------- Avisos ----------------

    private fun conta(nome: String, dia: LocalDate, pago: Boolean = false) =
        r.adicionar(Lancamento(0, Tipo.DESPESA, 12_000, nome, dia, contaId = banco.id, pago = pago))
    private fun avisoEm(d: LocalDate) = Avisos.texto(Avisos.contas(r.dados, d), d, false)

    @Test fun avisaNaVesperaNoDiaEAtrasada() {
        conta("Luz", hoje); conta("Paga", hoje, pago = true)
        assertNull(avisoEm(hoje.minusDays(2)))
        assertEquals("Luz vence amanhã", avisoEm(hoje.minusDays(1))!!.titulo)
        assertEquals("Luz vence hoje", avisoEm(hoje)!!.titulo)
        assertEquals("Luz venceu 10/12", avisoEm(hoje.plusDays(1))!!.titulo)
        assertEquals(listOf(8L, 15L), (2L..20L).filter { avisoEm(hoje.plusDays(it)) != null }) // depois, uma vez por semana
    }

    @Test fun juntaVariasEIncluiFatura() {
        val c = cartao(vence = 28); hoje = LocalDate.of(2026, 12, 1)
        r.adicionar(Lancamento(0, Tipo.DESPESA_CARTAO, 8_000, "Tênis", hoje, cartaoId = c.id)); conta("Luz", LocalDate.of(2026, 12, 28))
        val t = avisoEm(LocalDate.of(2026, 12, 27))!!
        assertEquals("2 contas para pagar", t.titulo)
        assertTrue(t.linhas.any { it.startsWith("Fatura Azul vence amanhã · R$ 80,00") })
        assertFalse(Avisos.texto(Avisos.contas(r.dados, LocalDate.of(2026, 12, 27)), LocalDate.of(2026, 12, 27), true)!!.linhas.any { "R$" in it })
    }

    @Test fun contaFixaDoDiaPrimeiroAvisaNaVespera() {
        r.salvarFixa(ContaFixa(0, "Aluguel", 90_000, 1, true, null, banco.id, YearMonth.of(2027, 1)))
        assertTrue(r.dados.lancamentos.isEmpty()) // o app ainda não abriu em janeiro
        assertEquals("Aluguel vence amanhã", avisoEm(LocalDate.of(2026, 12, 31))!!.titulo)
    }

    @Test fun horaDoProximo() {
        assertEquals(LocalDateTime.of(2026, 12, 10, 9, 0), Avisos.proxima(LocalDateTime.of(2026, 12, 10, 8, 59)))
        assertEquals(LocalDateTime.of(2026, 12, 11, 9, 0), Avisos.proxima(LocalDateTime.of(2026, 12, 10, 9, 0)))
    }

    @Test fun notificaERemarcaComOAppFechado() {
        val ctx = RuntimeEnvironment.getApplication()
        val nm = shadowOf(ctx.getSystemService(NotificationManager::class.java)); val alarme = shadowOf(ctx.getSystemService(AlarmManager::class.java))
        val velho = Repositorio(ArmazenamentoMemoria()) { LocalDate.now() }
        velho.adicionar(Lancamento(0, Tipo.DESPESA, 12_000, "Luz", LocalDate.now(), contaId = velho.dados.contas[0].id, pago = false))
        Avisos.avisar(ctx, velho.dados, LocalDate.now()); assertEquals(0, nm.size()) // sem permissão, nada
        shadowOf(ctx).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        Avisos.avisar(ctx, velho.dados, LocalDate.now()); assertEquals(1, nm.size())
        assertEquals("Luz vence hoje", nm.allNotifications.single().extras.getString("android.title"))
        AvisoReceiver().onReceive(ctx, Intent(Intent.ACTION_BOOT_COMPLETED)); assertNotNull(alarme.peekNextScheduledAlarm())
        Avisos.ligar(ctx, false); assertNull(alarme.peekNextScheduledAlarm())
        nm.apply { ctx.getSystemService(NotificationManager::class.java).cancelAll() }
        Avisos.avisar(ctx, velho.dados, LocalDate.now()); assertEquals(0, nm.size())
        ctx.getSharedPreferences("preferencias", Context.MODE_PRIVATE).edit().clear().apply()
    }

    @Test fun espiarNaoMexeNosArquivos() {
        val pasta = java.nio.file.Files.createTempDirectory("espiar").toFile()
        File(pasta, "dados.json").writeText("{ estragado")
        assertNull(ArmazenamentoArquivo(pasta).espiar())
        assertEquals(listOf("dados.json"), pasta.list()!!.toList()) // continua lá, para o app avisar ao abrir
        File(pasta, "dados.anterior.json").writeText(r.exportar())
        assertEquals(r.dados, ArmazenamentoArquivo(pasta).espiar())
    }
}
