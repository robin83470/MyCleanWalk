package com.example.mycleanwalk.ui.map

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.mycleanwalk.data.utils.LocationUtils
import com.example.mycleanwalk.databinding.DialogLocationPickerBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint

class LocationPickerBottomSheet(
    private var currentLat: Double = LocationUtils.DEFAULT_LAT,
    private var currentLng: Double = LocationUtils.DEFAULT_LNG,
    private val onLocationConfirmed: (lat: Double, lng: Double, address: String) -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: DialogLocationPickerBinding? = null
    private val binding get() = _binding!!

    companion object {
        val PUBLIC_TILE_SOURCE = XYTileSource(
            "OSM-France",
            0, 19, 256, ".png",
            arrayOf(
                "https://a.tile.openstreetmap.fr/osmfr/",
                "https://b.tile.openstreetmap.fr/osmfr/",
                "https://c.tile.openstreetmap.fr/osmfr/"
            )
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val prefs = requireContext().getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE)
        Configuration.getInstance().load(requireContext(), prefs)
        Configuration.getInstance().userAgentValue = "MyCleanWalkCDMXEcoStepApp/1.0 (Android; MexicoCity)"

        _binding = DialogLocationPickerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Fetch live GPS location if initial coordinates were default
        if (currentLat == LocationUtils.DEFAULT_LAT && currentLng == LocationUtils.DEFAULT_LNG) {
            val (lat, lng) = LocationUtils.getCurrentDeviceLocation(requireContext()) { liveLat, liveLng ->
                if (_binding != null) {
                    currentLat = liveLat
                    currentLng = liveLng
                    binding.pickerOsmMapView.controller.setCenter(GeoPoint(liveLat, liveLng))
                    updateDisplay()
                }
            }
            currentLat = lat
            currentLng = lng
        }

        setupPickerMapView()
        updateDisplay()

        binding.confirmLocationButton.setOnClickListener {
            val center = binding.pickerOsmMapView.mapCenter as? GeoPoint
            val lat = center?.latitude ?: currentLat
            val lng = center?.longitude ?: currentLng
            val address = getEstimatedAddress(lat, lng)
            onLocationConfirmed(lat, lng, address)
            dismiss()
        }
    }

    private fun setupPickerMapView() {
        val mapView = binding.pickerOsmMapView
        mapView.setTileSource(PUBLIC_TILE_SOURCE)
        mapView.setMultiTouchControls(true)

        val controller = mapView.controller
        controller.setZoom(16.0)
        controller.setCenter(GeoPoint(currentLat, currentLng))

        mapView.addMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                val center = mapView.mapCenter as? GeoPoint ?: return false
                currentLat = center.latitude
                currentLng = center.longitude
                updateDisplay()
                return true
            }

            override fun onZoom(event: ZoomEvent?): Boolean = false
        })
    }

    private fun updateDisplay() {
        binding.pickerCoordsTextView.text = LocationUtils.formatCoordinates(currentLat, currentLng)
        binding.pickerAddressTextView.text = getEstimatedAddress(currentLat, currentLng)
    }

    private fun getEstimatedAddress(lat: Double, lng: Double): String {
        return when {
            lat in 19.41..19.43 && lng in -99.19..-99.17 -> "📍 Chapultepec, Miguel Hidalgo, CDMX"
            lat in 19.40..19.42 && lng in -99.17..-99.15 -> "📍 Parque México, Condesa, Cuauhtémoc"
            lat in 19.26..19.29 && lng in -99.11..-99.08 -> "📍 Embarcadero Cuemanco, Xochimilco"
            lat in 19.31..19.34 && lng in -99.15..-99.12 -> "📍 Canal de Miramontes, Coyoacán, CDMX"
            else -> "📍 Zona Centro, Ciudad de México (${String.format(java.util.Locale.US, "%.3f", lat)}, ${String.format(java.util.Locale.US, "%.3f", lng)})"
        }
    }

    override fun onResume() {
        super.onResume()
        binding.pickerOsmMapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.pickerOsmMapView.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.pickerOsmMapView.onDetach()
        _binding = null
    }
}
