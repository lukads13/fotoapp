package at.lukas.fotoapp.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import at.lukas.fotoapp.FotoAppKontext
import at.lukas.fotoapp.daten.Foto
import at.lukas.fotoapp.daten.FotoQuelle
import coil3.compose.AsyncImage

class FotosViewModel(app: Application) : AndroidViewModel(app) {
    val k = FotoAppKontext.von(app)
    val fotos = Pager(PagingConfig(pageSize = FotoQuelle.SEITE, initialLoadSize = FotoQuelle.SEITE)) {
        FotoQuelle(k.api)
    }.flow.cachedIn(viewModelScope)
}

/** Raster aller eigenen Fotos; Tippen öffnet das Vollbild. */
@Composable
fun FotoRaster(fotos: LazyPagingItems<Foto>, onOeffnen: (Int) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val k = remember { FotoAppKontext.von(context) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 110.dp),
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(count = fotos.itemCount, key = fotos.itemKey { it.id }) { index ->
            val foto = fotos[index]
            Box(
                Modifier.aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(enabled = foto != null) { onOeffnen(index) },
            ) {
                if (foto != null) {
                    AsyncImage(
                        model = k.api.vorschauUrl(foto.id, 256),
                        imageLoader = k.bildLader,
                        contentDescription = foto.filename,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

/** Vollbild mit Wischen zwischen den Fotos, Zoom per Zwei-Finger-Geste und Doppeltippen. */
@Composable
fun Vollbild(fotos: LazyPagingItems<Foto>, start: Int, onSchliessen: () -> Unit) {
    BackHandler(onBack = onSchliessen)
    val pager = rememberPagerState(initialPage = start) { fotos.itemCount }
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxSize().background(Color.Black),
        key = { fotos.peek(it)?.id ?: -it.toLong() },
    ) { seite ->
        val foto = fotos[seite]
        if (foto == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            VollbildFoto(foto)
        }
    }
}

@Composable
private fun VollbildFoto(foto: Foto) {
    val context = LocalContext.current
    val k = remember { FotoAppKontext.von(context) }
    var original by remember(foto.id) { mutableStateOf(false) }
    var zoom by remember(foto.id) { mutableFloatStateOf(1f) }
    var versatz by remember(foto.id) { mutableStateOf(Offset.Zero) }

    Box(Modifier.fillMaxSize()) {
        AsyncImage(
            model = if (original) k.api.originalUrl(foto.id) else k.api.vorschauUrl(foto.id, 1280),
            imageLoader = k.bildLader,
            contentDescription = foto.filename,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(foto.id) {
                    detectTapGestures(onDoubleTap = {
                        if (zoom > 1f) { zoom = 1f; versatz = Offset.Zero } else zoom = 2.5f
                    })
                }
                .pointerInput(foto.id) {
                    // Zwei Finger zoomen; verschoben wird nur bei gezoomtem Bild.
                    // Ein-Finger-Wischen bei Zoom 1 bleibt für den Pager frei (nicht verbraucht).
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val ereignis = awaitPointerEvent()
                            val finger = ereignis.changes.count { it.pressed }
                            if (finger >= 2 || zoom > 1f) {
                                zoom = (zoom * ereignis.calculateZoom()).coerceIn(1f, 6f)
                                versatz = if (zoom > 1f) versatz + ereignis.calculatePan() else Offset.Zero
                                ereignis.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (ereignis.changes.any { it.pressed })
                    }
                }
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = versatz.x
                    translationY = versatz.y
                },
        )
        if (!original) {
            OutlinedButton(
                onClick = { original = true },
                modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp),
            ) { Text("Original laden", color = Color.White) }
        }
    }
}

@Composable
fun fotosLaden(vm: FotosViewModel = viewModel()): LazyPagingItems<Foto> = vm.fotos.collectAsLazyPagingItems()
