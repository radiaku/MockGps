package com.lilstiffy.mockgps.map.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.sharp.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.core.geo.prettyPrint
import com.lilstiffy.mockgps.core.ui.theme.ButtonGreen
import com.lilstiffy.mockgps.core.ui.theme.ButtonRed
import com.lilstiffy.mockgps.core.ui.theme.Gold
import com.lilstiffy.mockgps.mocking.domain.MockProblem
import com.lilstiffy.mockgps.mocking.domain.MockSetupStep
import com.lilstiffy.mockgps.mocking.domain.reason
import com.lilstiffy.mockgps.mocking.domain.setupStep

@Composable
fun FooterComponent(
    modifier: Modifier = Modifier,
    addressLine: String?,
    latLng: LatLng,
    /** A photo of the place, shown to the right of the address when there is one. */
    photoUrl: String? = null,
    isMocking: Boolean,
    isFavorite: Boolean = false,
    /** Why a running session isn't reaching the phone's location; shown as a warning. */
    problem: MockProblem? = null,
    onFixProblem: (MockSetupStep) -> Unit = {},
    onStart: () -> Unit,
    onFavorite: () -> Unit,
) {
    Box(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
        ) {
            problem?.let {
                ProblemWarning(it, onFixProblem)
                Spacer(modifier = Modifier.height(12.dp))
            }

            // The address and coordinates, with the place's photo (if any) filling their right side.
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(end = if (photoUrl != null) PHOTO_WIDTH + 12.dp else 0.dp)
                ) {
                    // Location section
                    Row {
                        Icon(
                            modifier = Modifier
                                .height(32.dp)
                                .width(32.dp)
                                .align(Alignment.CenterVertically),
                            imageVector = Icons.Filled.Home,
                            tint = Color.Gray,
                            contentDescription = "address"
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .fillMaxWidth(if (photoUrl != null) 1f else 0.85f),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            text = addressLine ?: "\n"
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Coordinates section
                    Row {
                        Icon(
                            modifier = Modifier
                                .height(32.dp)
                                .width(32.dp)
                                .align(Alignment.CenterVertically),
                            imageVector = Icons.Filled.Place,
                            tint = Color.Red,
                            contentDescription = "coordinates"
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            modifier = Modifier
                                .align(Alignment.CenterVertically),
                            color = MaterialTheme.colorScheme.onSurface,
                            text = latLng.prettyPrint()
                        )
                    }
                }

                photoUrl?.let { url ->
                    // matchParentSize: the text decides the height, the photo only fills it.
                    Box(modifier = Modifier.matchParentSize()) {
                        AsyncImage(
                            model = url,
                            contentDescription = addressLine,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(PHOTO_WIDTH)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                // Shows while the photo loads (or if it can't), instead of a blank gap.
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Button row
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {

                // Favorite button.
                IconButton(
                    modifier = Modifier
                        .width(32.dp)
                        .height(32.dp)
                        .align(Alignment.CenterVertically),
                    onClick = {
                        onFavorite()
                    },
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = if (isFavorite) Gold else Color.LightGray,
                    )
                ) {
                    Icon(
                        modifier = Modifier
                            .height(32.dp)
                            .width(32.dp)
                            .align(Alignment.CenterVertically),
                        imageVector = Icons.Sharp.Star,
                        contentDescription = "toggle favorite"
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Toggle mocking button
                IconToggleButton(
                    modifier = Modifier
                        .height(48.dp)
                        .fillMaxWidth(),
                    checked = isMocking,
                    colors = IconButtonDefaults.filledIconToggleButtonColors(
                        checkedContainerColor = ButtonRed,
                        containerColor = ButtonGreen,
                        contentColor = Color.White
                    ),
                    onCheckedChange = {
                        onStart()
                    },
                ) {
                    Row {
                        Icon(
                            modifier = Modifier
                                .align(Alignment.CenterVertically),
                            imageVector = if (isMocking) Icons.Filled.Close else Icons.Filled.PlayArrow,
                            tint = Color.White,
                            contentDescription = "toggle mocking"
                        )

                        Text(
                            modifier = Modifier
                                .align(Alignment.CenterVertically),
                            style = TextStyle(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            ),
                            text = if (isMocking) "Stop mocking" else "Start mocking"
                        )
                    }
                }
            }

        }
    }
}

/** An error-coloured line saying the location isn't being faked, with a Fix button when the user can fix it. */
@Composable
private fun ProblemWarning(problem: MockProblem, onFix: (MockSetupStep) -> Unit) {
    val step = problem.setupStep()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            text = "Location isn't being faked: ${problem.reason()}"
        )
        if (step != null) {
            TextButton(onClick = { onFix(step) }) { Text("Fix") }
        }
    }
}

private val PHOTO_WIDTH = 112.dp
