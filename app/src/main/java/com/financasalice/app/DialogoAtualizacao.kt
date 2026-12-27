package com.financasalice.app

import android.os.SystemClock
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ao abrir o app: se houver versão nova, pop-up "Atualizar agora / Depois". Só no APK de teste (o que vem do GitHub). */
@Composable
fun VerificarAtualizacao() {
    if (!BuildConfig.DEBUG) return
    val ctx = LocalContext.current
    var nova by remember { mutableStateOf<Atualizacao.Nova?>(null) }
    var baixando by remember { mutableStateOf(false) }
    var progresso by remember { mutableIntStateOf(0) }
    var erro by remember { mutableStateOf<String?>(null) }
    var dispensada by remember { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()
    // O Android deixa o app aberto por dias: confere de novo ao voltar para ele, no máximo a cada 6 horas
    var conferidaEm by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(Relogio.aberturas) {
        val agora = SystemClock.elapsedRealtime()
        if (baixando || conferidaEm >= 0 && agora - conferidaEm < 6 * 3_600_000L) return@LaunchedEffect
        conferidaEm = agora; dispensada = false
        nova = withContext(Dispatchers.IO) { Atualizacao.verificar(BuildConfig.VERSION_CODE) }
    }
    val n = nova ?: return
    if (dispensada) return
    AlertDialog(
        containerColor = Cores.CartaoAlto,
        onDismissRequest = { if (!baixando) dispensada = true },
        title = { Text("Nova versão disponível", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Versão ${n.codigo} (a sua é ${BuildConfig.VERSION_CODE}).", style = MaterialTheme.typography.bodySmall)
                if (n.novidades.isNotBlank()) Text(n.novidades, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                if (baixando) {
                    Text("Baixando… $progresso%", modifier = Modifier.padding(top = 12.dp))
                    LinearProgressIndicator(progress = { progresso / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                }
                erro?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
                Text("Seus dados ficam no celular: nada se perde ao atualizar.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp))
            }
        },
        confirmButton = {
            TextButton(enabled = !baixando, onClick = {
                if (!Atualizacao.podeInstalar(ctx)) {
                    erro = "Libere \"Instalar apps desta fonte\" para o Finanças Digital (abrimos a tela) e toque em Atualizar de novo."
                    Atualizacao.pedirPermissao(ctx)
                    return@TextButton
                }
                baixando = true; erro = null
                escopo.launch {
                    val r = withContext(Dispatchers.IO) { runCatching { Atualizacao.baixar(ctx, n) { progresso = it } } }
                    baixando = false
                    r.onSuccess { apk -> runCatching { Atualizacao.instalar(ctx, apk) }.onFailure { erro = "O Android não abriu o instalador. Tente de novo." } }
                        .onFailure { erro = "Não foi possível baixar. Verifique a internet." }
                }
            }) { Text("Atualizar agora") }
        },
        dismissButton = { TextButton(enabled = !baixando, onClick = { dispensada = true }) { Text("Depois") } },
    )
}
