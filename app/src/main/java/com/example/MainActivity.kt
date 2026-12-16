package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.BirrTapDatabase
import com.example.data.BirrTapRepository
import com.example.data.UserPreferencesRepository
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.stringsFor
import com.example.notifications.GoatNotificationHelper
import com.example.ui.BirrTapApp
import com.example.ui.BirrTapViewModel
import com.example.ui.theme.BirrTapTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val pendingNavRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }

        runCatching { GoatNotificationHelper.ensureChannels(applicationContext) }
        pendingNavRoute.value = intent?.getStringExtra(GoatNotificationHelper.EXTRA_NAV_ROUTE)

        val database = BirrTapDatabase.getInstance(applicationContext)
        val preferencesRepository = UserPreferencesRepository(applicationContext)
        val repository = BirrTapRepository(
            appContext = applicationContext,
            dao = database.birrTapDao(),
            preferencesRepository = preferencesRepository,
        )

        setContent {
            val viewModel: BirrTapViewModel = viewModel(
                factory = BirrTapViewModel.factory(repository)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val deepLinkRoute by pendingNavRoute.collectAsStateWithLifecycle()
            val darkTheme = uiState.preferences.darkTheme
            val language = uiState.preferences.language

            LaunchedEffect(darkTheme) {
                runCatching {
                    enableEdgeToEdge(
                        statusBarStyle = if (darkTheme) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT,
                            )
                        },
                        navigationBarStyle = if (darkTheme) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT,
                            )
                        },
                    )
                }
            }

            CompositionLocalProvider(
                LocalStrings provides stringsFor(language)
            ) {
                BirrTapTheme(
                    darkTheme = darkTheme,
                    isAmharic = language == AppLanguage.AMHARIC,
                ) {
                    BirrTapApp(
                        uiState = uiState,
                        viewModel = viewModel,
                        pendingNavRoute = deepLinkRoute,
                        onConsumedNavRoute = { pendingNavRoute.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val targetRoute = intent.getStringExtra(GoatNotificationHelper.EXTRA_NAV_ROUTE)
        if (!targetRoute.isNullOrBlank()) {
            pendingNavRoute.value = targetRoute
        }
    }
}
