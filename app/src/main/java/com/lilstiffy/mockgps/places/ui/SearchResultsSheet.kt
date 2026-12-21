package com.lilstiffy.mockgps.places.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lilstiffy.mockgps.core.geo.LatLng
import com.lilstiffy.mockgps.places.domain.PlaceMatch

/** The places a search for [term] found, to pick one from; distances are from [from]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchResultsSheet(
    term: String,
    matches: List<PlaceMatch>,
    from: LatLng?,
    onDismissRequest: () -> Unit,
    onPick: (PlaceMatch) -> Unit,
) {
    ModalBottomSheet(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.75f),
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Text(
                modifier = Modifier.padding(horizontal = 16.dp),
                text = "Results for \"$term\"",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            LazyColumn(contentPadding = PaddingValues(8.dp)) {
                items(matches) { match ->
                    SearchResultRow(match = match, from = from, onClick = { onPick(match) })
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(match: PlaceMatch, from: LatLng?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
        val title = match.name ?: match.address.orEmpty()
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2
        )
        placeFacts(match, from)?.let { facts ->
            Text(
                text = buildAnnotatedString {
                    facts.split(RATING_STAR).forEachIndexed { i, part ->
                        if (i > 0) withStyle(SpanStyle(color = STAR_YELLOW)) { append(RATING_STAR) }
                        append(part)
                    }
                },
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        if (match.name != null && match.address != null) {
            Text(
                text = match.address,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
        match.photoUrl?.let { url ->
            Spacer(Modifier.height(8.dp))
            AsyncImage(
                model = url,
                contentDescription = match.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    // Shows while the photo loads (or if it can't), instead of a blank gap.
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
    Divider()
}

// The rating star's colour on Google's and Vela's cards.
private val STAR_YELLOW = Color(0xFFFBBC04)
