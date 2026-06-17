package com.example.earthquakes.map.baidu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.ViewGroup
import androidx.lifecycle.LifecycleOwner
import com.baidu.mapapi.SDKInitializer
import com.baidu.mapapi.map.BaiduMap
import com.baidu.mapapi.map.BitmapDescriptor
import com.baidu.mapapi.map.BitmapDescriptorFactory
import com.baidu.mapapi.map.MapStatusUpdateFactory
import com.baidu.mapapi.map.MapView
import com.baidu.mapapi.map.MarkerOptions
import com.baidu.mapapi.map.TitleOptions
import com.baidu.mapapi.model.LatLng
import com.example.earthquakes.map.IMapProvider
import com.example.earthquakes.map.MapType

class BaiduMapsProvider(private val context: Context) : IMapProvider {

    override val mapType: MapType = MapType.BAIDU_MAPS
    override val displayName: String = "百度地图"

    private var mapView: MapView? = null
    private var baiduMap: BaiduMap? = null
    private var markerIcon: BitmapDescriptor? = null

    private fun defaultMarkerIcon(): BitmapDescriptor {
        markerIcon?.let { return it }
        val size = 48
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D32F2F")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, paint)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 4f, stroke)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, 6f, dot)
        val icon = BitmapDescriptorFactory.fromBitmap(bmp)
        markerIcon = icon
        return icon
    }

    override fun initialize(container: ViewGroup, lifecycleOwner: LifecycleOwner) {
        mapView = MapView(container.context).also {
            baiduMap = it.map
        }
        container.addView(mapView)
    }

    /**
     * WGS84 → BD09 coordinate conversion
     * Baidu Maps uses BD09 coordinate system.
     * Step 1: WGS84 → GCJ02
     * Step 2: GCJ02 → BD09
     */
    private fun wgs84ToBd09(wgs84: LatLng): LatLng {
        val gcj02 = wgs84ToGcj02(wgs84.latitude, wgs84.longitude)
        return gcj02ToBd09(gcj02.latitude, gcj02.longitude)
    }

    private fun wgs84ToGcj02(lat: Double, lng: Double): LatLng {
        if (outOfChina(lat, lng)) return LatLng(lat, lng)
        var dLat = transformLat(lng - 105.0, lat - 35.0)
        var dLng = transformLng(lng - 105.0, lat - 35.0)
        val radLat = lat / 180.0 * Math.PI
        var magic = Math.sin(radLat)
        magic = 1 - 0.00669342162296594323 * magic * magic
        val sqrtMagic = Math.sqrt(magic)
        dLat = (dLat * 180.0) / ((6378245.0 * (1 - 0.00669342162296594323)) / (magic * sqrtMagic) * Math.PI)
        dLng = (dLng * 180.0) / (6378245.0 / sqrtMagic * Math.cos(radLat) * Math.PI)
        return LatLng(lat + dLat, lng + dLng)
    }

    private fun gcj02ToBd09(lat: Double, lng: Double): LatLng {
        val x = lng
        val y = lat
        val z = Math.sqrt(x * x + y * y) + 0.00002 * Math.sin(y * Math.PI * 3000.0 / 180.0)
        val theta = Math.atan2(y, x) + 0.000003 * Math.cos(x * Math.PI * 3000.0 / 180.0)
        val bdLng = z * Math.cos(theta) + 0.0065
        val bdLat = z * Math.sin(theta) + 0.006
        return LatLng(bdLat, bdLng)
    }

    private fun transformLat(lng: Double, lat: Double): Double {
        var ret = -100.0 + 2.0 * lng + 3.0 * lat + 0.2 * lat * lat + 0.1 * lng * lat + 0.2 * Math.sqrt(Math.abs(lng))
        ret += (20.0 * Math.sin(6.0 * lng * Math.PI) + 20.0 * Math.sin(2.0 * lng * Math.PI)) * 2.0 / 3.0
        ret += (20.0 * Math.sin(lat * Math.PI) + 40.0 * Math.sin(lat / 3.0 * Math.PI)) * 2.0 / 3.0
        ret += (160.0 * Math.sin(lat / 12.0 * Math.PI) + 320.0 * Math.sin(lat * Math.PI / 30.0)) * 2.0 / 3.0
        return ret
    }

    private fun transformLng(lng: Double, lat: Double): Double {
        var ret = 300.0 + lng + 2.0 * lat + 0.1 * lng * lng + 0.1 * lng * lat + 0.1 * Math.sqrt(Math.abs(lng))
        ret += (20.0 * Math.sin(6.0 * lng * Math.PI) + 20.0 * Math.sin(2.0 * lng * Math.PI)) * 2.0 / 3.0
        ret += (20.0 * Math.sin(lng * Math.PI) + 40.0 * Math.sin(lng / 3.0 * Math.PI)) * 2.0 / 3.0
        ret += (150.0 * Math.sin(lng / 12.0 * Math.PI) + 300.0 * Math.sin(lng / 30.0 * Math.PI)) * 2.0 / 3.0
        return ret
    }

    private fun outOfChina(lat: Double, lng: Double): Boolean {
        return lng < 72.004 || lng > 137.8347 || lat < 0.8293 || lat > 55.8271
    }

    override fun addMarker(latitude: Double, longitude: Double, title: String, snippet: String?) {
        val bdLatLng = wgs84ToBd09(LatLng(latitude, longitude))
        val extraInfo = Bundle().apply {
            putString("snippet", snippet)
        }
        val markerOptions = MarkerOptions()
            .position(bdLatLng)
            .title(title)
            .icon(defaultMarkerIcon())
            .titleOptions(
                TitleOptions()
                    .text(title)
                    .titleBgColor(Color.parseColor("#CC000000"))
                    .titleFontColor(Color.WHITE)
            )
            .extraInfo(extraInfo)
        baiduMap?.addOverlay(markerOptions)
    }

    override fun moveCamera(latitude: Double, longitude: Double, zoomLevel: Float) {
        val bdLatLng = wgs84ToBd09(LatLng(latitude, longitude))
        baiduMap?.setMapStatus(MapStatusUpdateFactory.newLatLngZoom(bdLatLng, zoomLevel))
    }

    override fun onDestroy() {
        mapView = null
        baiduMap = null
        markerIcon?.recycle()
        markerIcon = null
    }
}