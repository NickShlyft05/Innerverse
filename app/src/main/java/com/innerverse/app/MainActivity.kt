package com.innerverse.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.innerverse.app.ai.configureAppCheck
import com.innerverse.app.data.AppContainer
import com.innerverse.app.ui.InnerverseViewModel
import com.innerverse.app.ui.navigation.InnerverseApp

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute BEFORE any ViewModel, Firebase AI Logic, Auth, or Firestore call
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            val viewModel: InnerverseViewModel = viewModel(
                factory = InnerverseViewModel.factory(
                    repository = appContainer.innerverseRepository,
                    preferencesRepository = appContainer.preferencesRepository,
                    geminiAiProvider = appContainer.geminiAiProvider,
                    offlineAiProvider = appContainer.offlineAiProvider,
                    cloudSyncGateway = appContainer.cloudSyncGateway,
                    authGateway = appContainer.authGateway
                )
            )
            InnerverseApp(viewModel = viewModel)
        }
    }
}
