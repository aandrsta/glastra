package com.dimsseung.glasstra

import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.compose.LifecycleStartEffect

/** A plain edge-to-edge app window. Only the actual service can add indicators here. */
class BarCheckActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val initialDark = isSystemInDarkTheme()
            val samples = remember { listOf("Terang" to Color(0xfff4f6fa),
                "Gelap" to Color(0xff111723), "Biru tua" to Color(0xff122d67)) }
            var selected by rememberSaveable(initialDark) { mutableIntStateOf(if (initialDark) 1 else 0) }
            val bg by animateColorAsState(samples[selected].second, label = "latar")
            val dark = !darkInkOn(bg.luminance())
            var immersive by rememberSaveable { mutableStateOf(false) }
            // This app owns the test background. Never carry its override into another app.
            LifecycleStartEffect(dark) {
                GlobalBarService.checkTheme = dark
                onStopOrDispose { GlobalBarService.checkTheme = null }
            }
            LaunchedEffect(dark, immersive) {
                val appearance = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                window.insetsController?.apply {
                    setSystemBarsAppearance(if (dark) 0 else appearance, appearance)
                    if (immersive) hide(WindowInsets.Type.systemBars()) else show(WindowInsets.Type.systemBars())
                }
            }
            val fg = if (dark) White else Color(0xff111723)
            val blue = if (dark) Color(0xff77bdff) else Color(0xff0063cd)
            BoxWithConstraints(Modifier.fillMaxSize().background(bg), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalUnit provides minOf(maxWidth/1080, maxHeight/1330)) {
                    Column(Modifier.width(904.u).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        TextLine("↑", 102, 540, blue)
                        Spacer(Modifier.height(24.u))
                        TextLine("Uji bilah", 74, 700, fg)
                        Spacer(Modifier.height(28.u))
                        TextLine(if (immersive) "Periksa apakah indikator ikut hilang saat bilah sistem disembunyikan."
                            else "Coba tiga warna latar dan periksa kontras jam serta baterai. Usap dari tepi atas untuk membuka panel.",
                            42, 460, fg.copy(.78f), centered = true, lines = 5)
                        Spacer(Modifier.height(68.u))
                        Row(Modifier.fillMaxWidth().background(fg.copy(.08f), CircleShape).padding(8.u)) {
                            samples.forEachIndexed { index, sample ->
                                TextLine(sample.first, 40, 560, fg,
                                    Modifier.weight(1f).background(if (selected == index) bg else Color.Transparent, CircleShape)
                                        .clickable { selected = index }.padding(vertical = 32.u), centered = true)
                            }
                        }
                        Spacer(Modifier.height(34.u))
                        TextLine(if (immersive) "Keluar dari layar penuh" else "Uji layar penuh", 43, 560, blue,
                            Modifier.fillMaxWidth().clickable { immersive = !immersive }.padding(vertical = 36.u), centered = true)
                        TextLine("Kembali ke pengaturan bilah", 42, 580, White, Modifier.fillMaxWidth()
                            .background(Color(0xff0667da), CircleShape).clickable { finish() }
                            .padding(vertical = 40.u), centered = true)
                        Spacer(Modifier.height(48.u))
                        TextLine("Di sini warna mengikuti latar uji. Di aplikasi lain, warna mengikuti profil aplikasi atau tema HP.",
                            34, 440, fg.copy(.68f), centered = true, lines = 4)
                    }
                }
            }
        }
    }
}
