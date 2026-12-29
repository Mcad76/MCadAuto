package com.mcad.mcadauto

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.modules.OfflineTileProvider
import org.osmdroid.tileprovider.util.SimpleRegisterReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

/** Mapa embebido osmdroid: usa MBTiles importado si está disponible, si no teselas online. */
class EmbeddedMapView(context: Context, private val host: MainActivity) : FrameLayout(context) {
    private var map: MapView? = null
    private var marker: Marker? = null
    var available: Boolean = false
        private set

    init {
        setBackgroundColor(Color.rgb(32, 46, 42))
        runCatching {
            Configuration.getInstance().load(context, context.getSharedPreferences("mcadauto_osmdroid", Context.MODE_PRIVATE))
            Configuration.getInstance().userAgentValue = context.packageName
            val view = MapView(context).apply {
                setMultiTouchControls(false)
                setBuiltInZoomControls(false)
                isClickable = false
                isFocusable = false
            }
            val mbTiles = File(host.filesDir, "offline-map.mbtiles")
            if (mbTiles.exists() && host.prefs.getBoolean("map_offline_mode", true)) {
                view.setTileProvider(OfflineTileProvider(SimpleRegisterReceiver(context), arrayOf(mbTiles)))
                view.setUseDataConnection(false)
                view.setTileSource(TileSourceFactory.DEFAULT_TILE_SOURCE)
            } else {
                view.setTileSource(TileSourceFactory.MAPNIK)
                view.setUseDataConnection(true)
            }
            view.controller.setZoom(13.0)
            val point = GeoPoint(40.4168, -3.7038)
            view.controller.setCenter(point)
            marker = Marker(view).apply {
                position = point
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Posición GPS"
            }
            view.overlayManager.add(marker)
            addView(view, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            view.onResume()
            map = view
            available = true
        }.onFailure { error ->
            addView(TextView(context).apply {
                text = "Mapa embebido no disponible (${error.localizedMessage ?: "error de inicialización"})"
                setTextColor(Color.rgb(220, 226, 232))
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(16, 16, 16, 16)
            }, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
    }

    fun setLocation(latitude: Double?, longitude: Double?) {
        val m = map ?: return
        if (latitude == null || longitude == null) return
        runCatching {
            val point = GeoPoint(latitude, longitude)
            m.controller.setCenter(point)
            marker?.position = point
            m.invalidate()
        }
    }

    fun destroy() {
        runCatching { map?.onPause(); map?.onDetach() }
        map = null
    }
}
