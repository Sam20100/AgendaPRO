package br.com.agendapro

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.agendapro.ui.screens.MainNavigationScreen
import br.com.agendapro.ui.theme.AgendaProTheme
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.viewmodel.AgendaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val viewModel: AgendaViewModel = viewModel()

            // Regras estritas de primeiro plano: inicia em ON_RESUME e pausa em ON_PAUSE
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                viewModel.aoEntrarEmPrimeiroPlano()
            }
            LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
                viewModel.aoSairDoPrimeiroPlano()
            }

            AgendaProTheme {
                Surface(color = BentoBackgroundOled) {
                    MainNavigationScreen(viewModel = viewModel)
                }
            }
        }
    }
}
