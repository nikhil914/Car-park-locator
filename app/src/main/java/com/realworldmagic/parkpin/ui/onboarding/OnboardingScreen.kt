package com.realworldmagic.parkpin.ui.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class IntroPage(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val bullets: List<Pair<ImageVector, String>>,
    /** Shows the quick-save setup buttons under the text. */
    val setup: Boolean = false,
)

private val pages = listOf(
    IntroPage(
        Icons.Filled.DirectionsCar,
        "Save your spot in one tap",
        "Tap the big button when you leave your car. ParkPin waits for the best GPS fix it can get.",
        listOf(
            Icons.Filled.TouchApp to "Add the floor, a note, a photo or a meter timer",
            Icons.Filled.Timer to "Get a reminder before the meter runs out",
        ),
    ),
    IntroPage(
        Icons.Filled.Explore,
        "Find it again, even offline",
        "A compass arrow, the distance and the walking time guide you back. No signal needed.",
        listOf(
            Icons.Filled.ViewInAr to "AR view: a pin floats over your car through the camera",
            Icons.Filled.WifiOff to "Download the map around your car for offline use",
        ),
    ),
    IntroPage(
        Icons.Filled.Widgets,
        "Save without opening the app",
        "Set up at least one now, so saving is easy when you're in a hurry. You can change this later in Settings.",
        listOf(
            Icons.Filled.Lock to "Everything stays on your phone. No account, no tracking.",
        ),
        setup = true,
    ),
)

/** First-run intro: three swipeable pages with Skip / Next / Get started. */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.lastIndex
    val snackbar = remember { SnackbarHostState() }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
            if (!last) TextButton(onClick = onDone) { Text("Skip") }
            else Spacer(Modifier.height(48.dp))
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
            IntroPageContent(pages[index], showMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } })
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp).semantics {
                contentDescription = "Page ${pager.currentPage + 1} of ${pages.size}"
            },
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(pages.size) { i ->
                val selected = i == pager.currentPage
                val w by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dot")
                Box(
                    Modifier.padding(horizontal = 4.dp).size(width = w, height = 8.dp).background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    )
                )
            }
        }
        SnackbarHost(snackbar)
        Button(
            onClick = { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp).height(56.dp),
        ) {
            Text(if (last) "Get started" else "Next", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun IntroPageContent(page: IntroPage, showMessage: (String) -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(160.dp).background(Brush.linearGradient(listOf(primary, secondary)), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(page.icon, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(72.dp))
        }
        Spacer(Modifier.height(32.dp))
        Text(
            page.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            page.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        if (page.setup) QuickSaveSetup(showMessage)
        page.bullets.forEach { (icon, text) ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
