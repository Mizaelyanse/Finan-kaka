package com.financasalice.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.YearMonth

/** Aviso curto depois de salvar, pagar ou excluir: diz o que aconteceu com o dinheiro e, se der, desfaz. */
class Recado(val texto: String, val desfazer: (() -> Unit)? = null) {
    companion object {
        const val TEMPO_MS = 7_000L

        /** Mudou de mês: diz para onde foi, senão parece que sumiu. */
        fun aoEditar(antes: Lancamento, l: Lancamento): String {
            val m = YearMonth.from(l.data)
            return if (m == YearMonth.from(antes.data)) "Alterações salvas." else "Salvo. Este lançamento agora está em ${Formato.mes(m).lowercase()}."
        }

        /** O que um lançamento novo fez (ou ainda não fez) com o saldo. */
        fun aoSalvar(d: Dados, l: Lancamento, hoje: LocalDate, oculto: Boolean): String {
            val v = Formato.moeda(l.valor, oculto)
            val conta = d.conta(l.contaId)?.nome ?: "conta"
            val depois = l.data.isAfter(hoje)
            return when (l.tipo) {
                Tipo.DESPESA -> if (l.pago) "Salvo: $v saiu de $conta." else "Salvo em contas a pagar. Só sai do saldo quando você tocar em Pagar."
                Tipo.RECEITA -> if (l.pago) "Salvo: $v entrou em $conta." else "Salvo como a receber. Só entra no saldo quando você marcar como recebido."
                Tipo.DESPESA_CARTAO -> {
                    val fatura = d.cartao(l.cartaoId)?.let { Formato.mes(Calculos.mesFatura(it, l.data), true).lowercase() }.orEmpty()
                    "Salvo na fatura de $fatura. Só sai do saldo quando você pagar a fatura."
                }
                Tipo.TRANSFERENCIA -> "Salvo: $v ${if (depois) "vai passar" else "passou"} de $conta para ${d.conta(l.contaDestinoId)?.nome ?: "outra conta"}" + if (depois) " em ${Formato.diaMes(l.data)}." else "."
                Tipo.PAGAMENTO_FATURA -> "Pagamento salvo."
            }
        }
    }
}

@Composable
fun BarraRecado(recado: Recado, modifier: Modifier = Modifier, fechar: () -> Unit) {
    LaunchedEffect(recado) { delay(Recado.TEMPO_MS); fechar() }
    Row(
        modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF2B2B2E)).padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(recado.texto, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        TextButton(onClick = { recado.desfazer?.invoke(); fechar() }) {
            Text(if (recado.desfazer != null) "Desfazer" else "OK", color = Color(0xFF9BE0B4), fontWeight = FontWeight.Bold)
        }
    }
}
