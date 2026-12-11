package com.englishlearning.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.englishlearning.app.data.repository.LanguageRepository
import com.englishlearning.app.ui.navigation.AppNavGraph
import com.englishlearning.app.ui.theme.EnglishLearningTheme
import com.englishlearning.app.ui.theme.LocalStrings
import com.englishlearning.app.ui.theme.stringsFor
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Única Activity do aplicativo.
 *
 * Responsabilidades:
 * - Exibir Splash Screen nativo (Android 12+ Splash API).
 * - Inicializar o Compose com o tema do aplicativo ([EnglishLearningTheme]) e idioma ([LocalStrings]).
 * - Delegar toda a navegação ao [AppNavGraph].
 * - Habilitada para injeção de dependência via Hilt (@AndroidEntryPoint).
 *
 * Registrada no AndroidManifest.xml como activity launcher.
 *
 * Requisito 12.1: ponto de entrada único para toda a navegação do app.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var languageRepository: LanguageRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // Instala o Splash Screen ANTES de super.onCreate()
        // Isso garante que a animação do splash seja exibida corretamente
        val splashScreen = installSplashScreen()
        
        super.onCreate(savedInstanceState)
        
        // Habilita edge-to-edge para aproveitamento total da tela em dispositivos modernos.
        enableEdgeToEdge()
        
        setContent {
            val currentLanguage by languageRepository.languageFlow.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalStrings provides stringsFor(currentLanguage)) {
                EnglishLearningTheme {
                    // O AppNavGraph gerencia todas as rotas, lógica de primeiro acesso
                    // (Onboarding) e exibição condicional da LessonScreen.
                    AppNavGraph()
                }
            }
        }
    }
}
