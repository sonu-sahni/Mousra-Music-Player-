package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ThemeMode
import com.example.ui.navigation.AuraNavGraph
import com.example.ui.theme.AuraBeatTheme
import com.example.ui.viewmodel.AiDiscoverViewModel
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as AuraBeatApp).container

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.provideFactory(container)
            )
            val aiDiscoverViewModel: AiDiscoverViewModel = viewModel(
                factory = AiDiscoverViewModel.provideFactory(container)
            )

            val context = LocalContext.current
            val userProfile by mainViewModel.userProfile.collectAsStateWithLifecycle()

            val requiredAudioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }

            val permissionsToRequest = buildList {
                add(requiredAudioPermission)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { grants ->
                val audioGranted = grants[requiredAudioPermission] == true ||
                    ContextCompat.checkSelfPermission(context, requiredAudioPermission) == PackageManager.PERMISSION_GRANTED
                if (audioGranted) {
                    mainViewModel.scanLibrary(showEmptyMessage = true)
                }
            }

            val audioImportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments()
            ) { uris ->
                if (uris.isNotEmpty()) {
                    mainViewModel.importFiles(uris)
                }
            }

            LaunchedEffect(Unit) {
                val hasAudioPermission = ContextCompat.checkSelfPermission(
                    context,
                    requiredAudioPermission
                ) == PackageManager.PERMISSION_GRANTED
                if (hasAudioPermission) {
                    mainViewModel.scanLibrary(showEmptyMessage = false)
                }
            }

            AuraBeatTheme(themeMode = userProfile?.themeMode ?: ThemeMode.DARK) {
                AuraNavGraph(
                    mainViewModel = mainViewModel,
                    aiDiscoverViewModel = aiDiscoverViewModel,
                    onRequestScanPermission = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            requiredAudioPermission
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            mainViewModel.scanLibrary(showEmptyMessage = true)
                        } else {
                            permissionLauncher.launch(permissionsToRequest)
                        }
                    },
                    onRequestImportFiles = {
                        audioImportLauncher.launch(arrayOf("audio/*"))
                    }
                )
            }
        }
    }
}
