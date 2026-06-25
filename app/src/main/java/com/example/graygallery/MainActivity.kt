package com.example.graygallery

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.graygallery.ui.theme.MyFileProviderTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyFileProviderTheme {
                MyFileProviderApp()
            }
        }
    }
}

@Composable
fun MyFileProviderApp() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.DASHBOARD) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach {
                item(
                    icon = {
                        Icon(
                            painterResource(it.icon),
                            contentDescription = it.label
                        )
                    },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        }
    ) {

        when(currentDestination.label) {
            AppDestinations.DASHBOARD.label -> DashboardScreen(currentDestination.label)
            AppDestinations.GALLERY.label -> GalleryScreen(currentDestination.label)
        }

    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    label: String,
    viewModel: AppViewModel = viewModel()
) {
    val context = LocalContext.current
    val images by viewModel.images.observeAsState(emptyList())
    val notificationText by viewModel.notificationText.observeAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { isSaved ->
        val uri = cameraImageUri
        if (isSaved && uri != null) {
            viewModel.addTakenPicture(uri)
        }
    }

    val selectPictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.saveSelectedPicture(context, uri)
        }
    }

    LaunchedEffect(notificationText?.id) {
        val message = notificationText ?: return@LaunchedEffect
        viewModel.clearNotification(message.id)
        snackbarScope.launch {
            snackbarHostState.showSnackbar(message.text)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Dashboard") },
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Hello $label!")
            Text(text = "Images: ${images.size}")

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    cameraImageUri = viewModel.createImageUri(context)
                    cameraImageUri?.let { uri ->
                        takePictureLauncher.launch(uri)
                    }
                }
            ) {
                Text("takePicture")
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = { selectPictureLauncher.launch("image/*") }
            ) {
                Text("selectPicture")
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.saveRandomImageFromInternet(context) }
            ) {
                Text("saveRandomImageFromInternet")
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.clearFile(context) }
            ) {
                Text("clearFile")
            }
        }
    }

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    label: String,
    viewModel: AppViewModel = viewModel()
) {
    val images by viewModel.images.observeAsState(emptyList())

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Gallery") },
            )
        }
    ) { innerPadding ->
        if (images.isEmpty()) {
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(text = "Hello $label!")
                Text(text = "No images")
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(images) { image ->
                    AsyncImage(
                        model = image,
                        contentDescription = image.lastPathSegment ?: "Image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

    }

}


enum class AppDestinations(
    val label: String,
    val icon: Int,
) {
    DASHBOARD("Dashboard", R.drawable.ic_dashboard_black_24dp),
    GALLERY("Gallery", R.drawable.ic_gallery_black_24),
}
