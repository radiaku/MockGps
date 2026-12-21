package com.lilstiffy.mockgps.map.ui

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lilstiffy.mockgps.MainActivity
import com.lilstiffy.mockgps.R
import com.lilstiffy.mockgps.core.ui.roundedShadow
import com.lilstiffy.mockgps.mocking.domain.MockSetupStep
import com.lilstiffy.mockgps.mocking.ui.MockSetupDialog
import com.lilstiffy.mockgps.places.ui.FavoritesListComponent
import com.lilstiffy.mockgps.places.ui.SearchComponent
import com.lilstiffy.mockgps.places.ui.SearchResultsSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    mapViewModel: MapViewModel = viewModel(factory = MapViewModel.Factory),
    activity: MainActivity,
) {
    val scope = rememberCoroutineScope()

    val isMocking = mapViewModel.mockState.value.isMocking
    var mockSetupStep by remember { mutableStateOf<MockSetupStep?>(null) }
    val cameraState = rememberMapCameraState()
    var footerHeightPx by remember { mutableStateOf(0) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showBottomSheet by remember { mutableStateOf(false) }

    // Set when the my-location button asked for the permission, so the result can finish the job.
    var locateAfterPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val locationGranted = granted[ACCESS_FINE_LOCATION] == true ||
            granted[ACCESS_COARSE_LOCATION] == true
        if (locationGranted) {
            mapViewModel.startMyLocationUpdates()
            mapViewModel.locateOnStartup()
            if (locateAfterPermission) {
                locateAfterPermission = false
                mapViewModel.goToMyLocation(onNeedPermission = {})
            }
        } else if (locateAfterPermission) {
            locateAfterPermission = false
            mapViewModel.myLocationPermissionDenied()
        }
    }

    // Follow the real location only while the screen is in the foreground.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewModel.startMyLocationUpdates()
                Lifecycle.Event.ON_PAUSE -> mapViewModel.stopMyLocationUpdates()
                else -> Unit
            }
        }
        // Adding the observer replays the events up to the current state, so an already resumed
        // screen starts right away.
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapViewModel.stopMyLocationUpdates()
        }
    }

    LaunchedEffect(Unit) {
        val startupPermissions = buildList {
            add(ACCESS_FINE_LOCATION)
            add(ACCESS_COARSE_LOCATION)
            // So the mocking notification is visible.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(startupPermissions.toTypedArray())
        mapViewModel.showStartPoint()
    }

    LaunchedEffect(mapViewModel.message.value) {
        mapViewModel.message.value?.let { message ->
            Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
            mapViewModel.messageShown()
        }
    }

    LaunchedEffect(mapViewModel.cameraRequest.value) {
        mapViewModel.cameraRequest.value?.let { request ->
            cameraState.animateTo(request.target, request.animate)
            mapViewModel.cameraRequestHandled()
        }
    }

    fun animateCamera() {
        cameraState.animateTo(mapViewModel.markerPosition.value)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PointPickerMap(
            modifier = Modifier.fillMaxSize(),
            marker = mapViewModel.markerPosition.value,
            myLocation = mapViewModel.myLocationDot.value,
            darkTheme = isSystemInDarkTheme(),
            cameraState = cameraState,
            onMapClick = { latLng ->
                if (!isMocking) {
                    mapViewModel.updateMarkerPosition(latLng)
                }
            },
            bottomInset = with(LocalDensity.current) { footerHeightPx.toDp() },
        )

        Column(
            modifier = Modifier.statusBarsPadding()
        ) {
            SearchComponent(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    // Fixed, not a share of the screen: the field needs room for its 20sp text.
                    .height(72.dp)
                    .fillMaxWidth()
                    .padding(4.dp)
                    .roundedShadow(32.dp)
                    .zIndex(32f),
                onSearch = { searchTerm ->
                    // We don't want to support switching locations while already mocking
                    if (isMocking) {
                        Toast.makeText(
                            activity,
                            "You can't search while mocking location",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@SearchComponent
                    }

                    mapViewModel.search(searchTerm) {
                        animateCamera()
                    }
                }
            )

            // Favorites button.
            IconButton(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .align(Alignment.End),
                onClick = { showBottomSheet = true },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Blue, contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.List,
                    contentDescription = "show favorites"
                )
            }

            // My location button.
            IconButton(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .align(Alignment.End),
                onClick = {
                    if (isMocking) {
                        Toast.makeText(
                            activity,
                            "You can't switch location while mocking",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@IconButton
                    }
                    mapViewModel.goToMyLocation(onNeedPermission = {
                        locateAfterPermission = true
                        permissionLauncher.launch(arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION))
                    })
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Blue, contentColor = Color.White
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_my_location),
                    contentDescription = "Go to my location"
                )
            }
        }

        FooterComponent(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { footerHeightPx = it.height }
                .fillMaxWidth(1f)
                .navigationBarsPadding()
                .padding(4.dp)
                .zIndex(32f)
                .roundedShadow(16.dp),
            addressLine = mapViewModel.addressLine.value,
            latLng = mapViewModel.markerPosition.value,
            photoUrl = mapViewModel.placePhotoUrl.value,
            isMocking = isMocking,
            isFavorite = mapViewModel.markerPositionIsFavorite.value,
            problem = mapViewModel.mockState.value.problem,
            onFixProblem = { mockSetupStep = it },
            onStart = {
                if (!isMocking) {
                    val missingStep = mapViewModel.missingMockSetupStep()
                    if (missingStep != null) {
                        mockSetupStep = missingStep
                        return@FooterComponent
                    }
                }
                activity.toggleMocking()
                if (mapViewModel.mockState.value.isMocking && mapViewModel.shouldAskToRunInBackground()) {
                    mapViewModel.askedToRunInBackground()
                    askToRunInBackground(activity)
                }
            },
            onFavorite = { mapViewModel.toggleFavoriteForLocation() }
        )

        if (mapViewModel.searchResults.value.isNotEmpty()) {
            SearchResultsSheet(
                term = mapViewModel.searchTerm.value,
                matches = mapViewModel.searchResults.value,
                from = mapViewModel.markerPosition.value,
                onDismissRequest = { mapViewModel.searchResultsDismissed() },
                onPick = { mapViewModel.pickSearchResult(it) },
            )
        }

        mockSetupStep?.let { MockSetupDialog(step = it, onDismiss = { mockSetupStep = null }) }

        if (showBottomSheet) {
            FavoritesListComponent(
                onDismissRequest = {
                    showBottomSheet = false
                },
                sheetState = sheetState,
                data = mapViewModel.favoriteEntries(),
                onEntryClicked = { clickedEntry ->
                    if (isMocking) {
                        Toast.makeText(
                            activity,
                            "You can't switch location while mocking",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@FavoritesListComponent
                    }
                    mapViewModel.apply {
                        mapViewModel.updateMarkerPosition(clickedEntry.latLng)
                        scope.launch {
                            sheetState.hide()
                            showBottomSheet = false
                        }
                        animateCamera()
                    }
                }
            )
        }

    }
}

/** Asks the user to exempt the app from battery optimisation, so the system doesn't stop mocking. */
private fun askToRunInBackground(activity: MainActivity) {
    val request = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${activity.packageName}")
    )
    try {
        activity.startActivity(request)
    } catch (e: ActivityNotFoundException) {
        try {
            activity.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        } catch (e: ActivityNotFoundException) {
            // This device has no such screen; mocking still works, only less reliably in the background.
        }
    }
}
