package com.financasalice.app

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Aviso de vencimento: todo dia de manhã, só quando há algo vencendo hoje, amanhã ou atrasado. */
object Avisos {
    const val HORA = 9
    private const val CANAL = "vencimentos"
    private const val NUMERO = 1
    const val ACAO = "com.financasalice.app.AVISAR"

    // ---------------- O que avisar (sem nada de Android) ----------------

    data class Conta(val nome: String, val valor: Centavos, val vence: LocalDate)
    data class Texto(val titulo: String, val linhas: List<String>)

    /** Contas e faturas em aberto que merecem aviso [hoje]. A atrasada avisa no dia seguinte e depois uma vez por semana. */
    fun contas(d: Dados, hoje: LocalDate): List<Conta> {
        // Amanhã pode ser outro mês, e a conta fixa dele ainda não ter sido lançada
        val amanha = hoje.plusDays(1)
        val x = Calculos.gerarFixas(d, YearMonth.from(amanha))
        val todas = Calculos.aPagar(x, YearMonth.from(amanha)).map { Conta(it.descricao.ifBlank { x.categoria(it.categoriaId)?.nome ?: "Conta" }, it.valor, it.data) } +
            Calculos.faturasAbertas(x, YearMonth.from(amanha)).map { Conta("Fatura ${it.cartao.nome}", it.falta, it.vencimento) }
        return todas.filter { c ->
            val atraso = ChronoUnit.DAYS.between(c.vence, hoje)
            atraso in -1L..1L || (atraso > 1 && atraso % 7 == 1L)
        }.sortedBy { it.vence }
    }

    fun texto(contas: List<Conta>, hoje: LocalDate, oculto: Boolean): Texto? {
        if (contas.isEmpty()) return null
        fun quando(c: Conta) = when {
            c.vence == hoje -> "vence hoje"
            c.vence.isAfter(hoje) -> "vence amanhã"
            else -> "venceu ${Formato.diaMes(c.vence)}"
        }
        fun valor(c: Conta) = if (oculto) "" else " · ${Formato.moeda(c.valor)}"
        val unica = contas.singleOrNull()
        return if (unica != null) Texto("${unica.nome} ${quando(unica)}", listOf(if (oculto) "Toque para abrir" else Formato.moeda(unica.valor)))
        else Texto("${contas.size} contas para pagar", contas.map { "${it.nome} ${quando(it)}${valor(it)}" })
    }

    // ---------------- Agenda ----------------

    private fun p(ctx: Context) = ctx.getSharedPreferences("preferencias", Context.MODE_PRIVATE)
    fun ligado(ctx: Context) = p(ctx).getBoolean("avisos_ligados", true)
    fun ligar(ctx: Context, v: Boolean) { p(ctx).edit().putBoolean("avisos_ligados", v).apply(); agendar(ctx) }
    fun convidou(ctx: Context) = p(ctx).getBoolean("avisos_convite", false)
    fun marcarConvite(ctx: Context) = p(ctx).edit().putBoolean("avisos_convite", true).apply()

    fun permitido(ctx: Context) = (Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        ctx.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    fun proxima(agora: LocalDateTime): LocalDateTime =
        agora.toLocalDate().atTime(HORA, 0).let { if (it.isAfter(agora)) it else it.plusDays(1) }

    /** Marca o próximo aviso (sem hora exata: o Android junta com outros e gasta menos bateria). */
    fun agendar(ctx: Context) {
        val alarme = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, AvisoReceiver::class.java).setAction(ACAO), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (!ligado(ctx)) { alarme.cancel(pi); return }
        alarme.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, proxima(LocalDateTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi)
    }

    fun avisar(ctx: Context, d: Dados, hoje: LocalDate) {
        if (!ligado(ctx) || !permitido(ctx)) return
        val t = texto(contas(d, hoje), hoje, Preferencias.oculto(ctx)) ?: return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANAL, "Contas vencendo", NotificationManager.IMPORTANCE_DEFAULT))
        val abrir = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(
            NUMERO,
            Notification.Builder(ctx, CANAL).setSmallIcon(R.drawable.ic_aviso).setColor(0xFF4E8A66.toInt())
                .setContentTitle(t.titulo).setContentText(t.linhas.first())
                .setStyle(Notification.InboxStyle().also { s -> t.linhas.take(6).forEach(s::addLine) })
                .setVisibility(Notification.VISIBILITY_PRIVATE) // na tela bloqueada, sem os valores
                .setContentIntent(abrir).setAutoCancel(true).build(),
        )
    }
}

/** Acorda na hora do aviso, quando o celular liga e quando o app é atualizado (o Android apaga o que estava marcado). */
class AvisoReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Avisos.ACAO) runCatching { Repositorio.soLeitura(ctx)?.let { Avisos.avisar(ctx, it, LocalDate.now()) } }
        Avisos.agendar(ctx)
    }
}

/** Pede a permissão de notificar. Com [insistir], se o Android já não pergunta mais, abre a tela de ajustes. */
@Composable
private fun pedirPermissao(insistir: Boolean, depois: () -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { deu ->
        val aindaPergunta = Build.VERSION.SDK_INT >= 33 && (ctx as? android.app.Activity)?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == true
        if (!deu && insistir && !aindaPergunta) runCatching { ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        depois()
    }
    return {
        if (Build.VERSION.SDK_INT >= 33) pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        else { runCatching { ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }; depois() }
    }
}

/** Uma vez só, junto das contas a pagar: oferece o aviso para quem ainda não deixou o app notificar. */
@Composable
fun ConviteAvisos() {
    val ctx = LocalContext.current
    var mostrar by remember { mutableStateOf(!Avisos.convidou(ctx) && Avisos.ligado(ctx) && !Avisos.permitido(ctx)) }
    if (!mostrar) return
    val fechar = { Avisos.marcarConvite(ctx); mostrar = false }
    val ativar = pedirPermissao(insistir = false, fechar)
    Bloco {
        Text("Quer um aviso quando a conta for vencer?", fontWeight = FontWeight.SemiBold)
        Text("De manhã, só nos dias em que tiver algo para pagar.", color = Cores.TextoSuave, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = ativar) { Text("Quero", color = Cores.Destaque, fontWeight = FontWeight.Bold) }
            TextButton(onClick = fechar) { Text("Agora não", color = Cores.TextoSuave) }
        }
    }
}

/** Mais → Avisos de vencimento. */
@Composable
fun TelaAvisos(repo: Repositorio, voltar: () -> Unit) {
    val ctx = LocalContext.current
    var ligado by remember { mutableStateOf(Avisos.ligado(ctx)) }
    var permitido by remember(Relogio.aberturas) { mutableStateOf(Avisos.permitido(ctx)) }
    val permitir = pedirPermissao(insistir = true) { permitido = Avisos.permitido(ctx) }
    Column(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Topo("Avisos de vencimento", voltar)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp)) {
            Bloco {
                Interruptor("Avisar quando a conta vencer", ligado, "Por volta das ${Avisos.HORA} da manhã: na véspera, no dia e se atrasar. Vale para contas a pagar e faturas do cartão.") {
                    ligado = it; Avisos.ligar(ctx, it)
                    if (it && !permitido) permitir()
                }
                if (ligado && !permitido) {
                    Spacer(Modifier.height(14.dp))
                    Text("O celular ainda não deixa o app mostrar avisos.", color = Cores.AvisoTexto, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    BotaoPrincipal("Permitir avisos", tocar = permitir)
                }
            }
            Spacer(Modifier.height(14.dp))
            Bloco(titulo = "Hoje e amanhã") {
                val t = Avisos.texto(Avisos.contas(repo.dados, Relogio.hoje), Relogio.hoje, Preferencias.oculto(ctx))
                if (t == null) Vazio("Nada vencendo.")
                else { Text(t.titulo, fontWeight = FontWeight.SemiBold); t.linhas.forEach { Text(it, color = Cores.TextoSuave, fontSize = 13.sp) } }
            }
        }
    }
}
