package at.lukas.fotoapp.daten

import androidx.paging.PagingSource
import androidx.paging.PagingState

/** Lädt die eigenen Fotos seitenweise vom Server, neueste zuerst. Schlüssel = Offset. */
class FotoQuelle(private val api: FotoApi) : PagingSource<Int, Foto>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Foto> {
        val offset = params.key ?: 0
        return try {
            val seite = api.fotos(offset, params.loadSize.coerceAtMost(MAX_LIMIT))
            val naechster = offset + seite.items.size
            LoadResult.Page(
                data = seite.items,
                prevKey = null,
                nextKey = if (seite.items.isEmpty() || naechster >= seite.total) null else naechster,
            )
        } catch (e: ApiFehler) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, Foto>): Int? = null

    companion object {
        const val SEITE = 100
        const val MAX_LIMIT = 500
    }
}
