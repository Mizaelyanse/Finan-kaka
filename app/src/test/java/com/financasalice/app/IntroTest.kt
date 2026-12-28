package com.financasalice.app

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IntroTest {
    @get:Rule val tela = createAndroidComposeRule<ComponentActivity>()
    private val prefs get() = tela.activity.getSharedPreferences("abertura", Context.MODE_PRIVATE)
    @Before fun limpar() { prefs.edit().clear().apply(); tela.mainClock.autoAdvance = false }

    private fun duracao(intro: Boolean): Long {
        var fim = 0
        tela.setContent { TemaAlice { AberturaApp(intro) { fim++ } } }
        val inicio = tela.mainClock.currentTime
        while (fim == 0 && tela.mainClock.currentTime - inicio < 20_000) tela.mainClock.advanceTimeByFrame()
        val t = tela.mainClock.currentTime - inicio
        tela.mainClock.advanceTimeBy(1_000)
        assertEquals("termina uma vez só", 1, fim)
        return t
    }

    @Test fun introDuraSeisSegundos() { val t = duracao(true); assertTrue("$t ms", t in 5_950..6_150) }
    @Test fun aberturaNormalERapida() { val t = duracao(false); assertTrue("$t ms", t in 950..1_150) }

    @Test fun textoDaIntro() {
        tela.setContent { TemaAlice { AberturaApp(true) {} } }
        tela.mainClock.advanceTimeBy(5_000)
        assertEquals(1, tela.onAllNodesWithText("Criado por").fetchSemanticsNodes().size)
        assertEquals(1, tela.onAllNodesWithContentDescription(Intro.TEXTO_2).fetchSemanticsNodes().size)
    }

    @Test fun soNaPrimeiraEntrada() {
        assertFalse(Abertura.viuIntro(tela.activity)); assertFalse(Abertura.viuBoasVindas(tela.activity))
        Abertura.marcarVista(tela.activity)
        assertTrue(Abertura.viuIntro(tela.activity)); assertTrue(Abertura.viuBoasVindas(tela.activity))
    }

    @Test fun quemJaUsavaVeAIntroMasNaoAsBoasVindas() {
        prefs.edit().putBoolean("vista_gato", true).apply()
        assertFalse(Abertura.viuIntro(tela.activity)); assertTrue(Abertura.viuBoasVindas(tela.activity))
    }
}
