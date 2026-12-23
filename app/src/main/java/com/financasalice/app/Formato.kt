package com.financasalice.app

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formato {
    private val br = Locale("pt", "BR")
    private val nomesMes = listOf("Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho", "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro")
    private val diasSemana = listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")

    /** R$ 1.234,56 (negativo: -R$ 1.234,56). */
    fun moeda(c: Centavos): String {
        val nf = NumberFormat.getNumberInstance(br).apply { minimumFractionDigits = 2; maximumFractionDigits = 2 }
        val v = nf.format(kotlin.math.abs(c) / 100.0)
        return (if (c < 0) "-R$ " else "R$ ") + v
    }

    /** Valor escondido (botão do olho). */
    fun moeda(c: Centavos, oculto: Boolean) = if (oculto) "R$ •••••" else moeda(c)

    fun numero(c: Centavos): String = NumberFormat.getNumberInstance(br).apply { minimumFractionDigits = 2; maximumFractionDigits = 2; isGroupingUsed = false }.format(c / 100.0)

    fun mes(m: YearMonth, comAno: Boolean = m.year != YearMonth.from(Relogio.hoje).year) = nomesMes[m.monthValue - 1] + if (comAno) " ${m.year}" else ""
    fun mesCurto(m: YearMonth) = nomesMes[m.monthValue - 1].take(3).lowercase() + "/" + (m.year % 100).toString().padStart(2, '0')
    fun data(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    fun diaMes(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("dd/MM"))

    /** "Hoje", "Ontem" ou "terça, 15 de dezembro". */
    fun diaPorExtenso(d: LocalDate, hoje: LocalDate = Relogio.hoje): String = when (d) {
        hoje -> "Hoje"
        hoje.minusDays(1) -> "Ontem"
        hoje.plusDays(1) -> "Amanhã"
        else -> "${diasSemana[d.dayOfWeek.value - 1]}, ${d.dayOfMonth} de ${nomesMes[d.monthValue - 1].lowercase()}" +
            if (d.year != hoje.year) " de ${d.year}" else ""
    }

    /** Texto digitado ("1234,5" ou "1.234,50") em centavos. */
    fun lerValor(t: String): Centavos? {
        val limpo = t.replace("R$", "").replace(" ", "").replace(".", "").replace(",", ".")
        return limpo.toBigDecimalOrNull()?.movePointRight(2)?.toLong()
    }
}
