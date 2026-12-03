package com.example.mycleanwalk.ui.map

import android.Manifest
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.utils.GeohashUtils
import com.example.mycleanwalk.data.utils.LocationUtils
import com.example.mycleanwalk.databinding.FragmentMapBinding
import com.example.mycleanwalk.ui.feed.FeedViewModel
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker

class MapFragment : Fragment() {

    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!

    private val feedViewModel: FeedViewModel by viewModels()

    private var userLat = LocationUtils.DEFAULT_LAT
    private var userLng = LocationUtils.DEFAULT_LNG

    private var selectedPost: CleanWalkPost? = null
    private var allPosts: List<CleanWalkPost> = emptyList()

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions.entries.any { it.value }
        if (isGranted) {
            updateLiveGPSCenter()
        }
    }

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

        _binding = FragmentMapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupMapView()

        if (!LocationUtils.hasLocationPermission(requireContext())) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            updateLiveGPSCenter()
        }

        feedViewModel.posts.observe(viewLifecycleOwner) { posts ->
            allPosts = posts
            if (posts.isNotEmpty() && selectedPost == null) {
                selectedPost = posts.first()
                updateSummaryCard(selectedPost)
            }
            populateMapMarkers()
        }

        binding.chipAll.setOnClickListener {
            binding.osmMapView.controller.animateTo(GeoPoint(userLat, userLng), 13.0, 1000L)
            updateSummaryCard(allPosts.firstOrNull())
        }

        binding.chipNearby.setOnClickListener {
            val nearby = allPosts.filter {
                GeohashUtils.calculateDistanceKm(userLat, userLng, it.latitude, it.longitude) <= 10.0
            }
            if (nearby.isNotEmpty()) {
                val first = nearby.first()
                binding.osmMapView.controller.animateTo(GeoPoint(first.latitude, first.longitude), 14.0, 1000L)
                updateSummaryCard(first)
            } else {
                Toast.makeText(requireContext(), "No hay eventos a menos de 10 km.", Toast.LENGTH_SHORT).show()
            }
        }

        binding.chipReported.setOnClickListener {
            val reportPos = GeoPoint(19.3245, -99.1389)
            binding.osmMapView.controller.animateTo(reportPos, 14.5, 1000L)

            binding.summaryCard.visibility = View.VISIBLE
            binding.summaryBadgeTextView.text = "🚨 Zona Contaminada Reportada"
            binding.summaryTitleTextView.text = "Residuos plásticos en Canal Miramontes"
            val distKm = GeohashUtils.calculateDistanceKm(userLat, userLng, 19.3245, -99.1389)
            val distStr = GeohashUtils.formatDistance(distKm)
            binding.summaryLocationTextView.text = "📍 Canal de Miramontes, Coyoacán ($distStr)"
            binding.summaryDateTextView.text = "Gravedad: GRAVE | Estado: Pendiente"
            binding.summaryAttendeesTextView.text = "🚨 Punto crítico"
            binding.summaryAttendButton.text = "Crear Clean Walk aquí"
            binding.summaryAttendButton.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.earth_orange))
            binding.summaryAttendButton.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            binding.summaryAttendButton.setOnClickListener {
                findNavController().navigate(R.id.createPostFragment)
            }
        }

        binding.recenterFab.setOnClickListener {
            updateLiveGPSCenter()
            Toast.makeText(requireContext(), "Mapa centrado en tu posición GPS (${LocationUtils.formatCoordinates(userLat, userLng)}).", Toast.LENGTH_SHORT).show()
        }

        binding.summaryDetailButton.setOnClickListener {
            val post = selectedPost ?: return@setOnClickListener
            val bundle = Bundle().apply { putString("postId", post.id) }
            findNavController().navigate(R.id.postDetailFragment, bundle)
        }

        binding.summaryAttendButton.setOnClickListener {
            val post = selectedPost ?: return@setOnClickListener
            feedViewModel.toggleParticipation(post.id)
        }
    }

    private fun setupMapView() {
        val mapView = binding.osmMapView
        mapView.setTileSource(PUBLIC_TILE_SOURCE)
        mapView.setMultiTouchControls(true)

        val controller = mapView.controller
        controller.setZoom(13.0)
        controller.setCenter(GeoPoint(userLat, userLng))
    }

    private fun updateLiveGPSCenter() {
        val (lat, lng) = LocationUtils.getCurrentDeviceLocation(requireContext()) { liveLat, liveLng ->
            if (_binding != null) {
                userLat = liveLat
                userLng = liveLng
                binding.osmMapView.controller.animateTo(GeoPoint(liveLat, liveLng), 13.5, 1000L)
            }
        }
        userLat = lat
        userLng = lng
        binding.osmMapView.controller.setCenter(GeoPoint(lat, lng))
    }

    private fun populateMapMarkers() {
        val mapView = binding.osmMapView
        mapView.overlays.clear()

        // 1. Add Clean Walk Event Markers (Green)
        for (post in allPosts) {
            val marker = Marker(mapView)
            marker.position = GeoPoint(post.latitude, post.longitude)
            marker.title = post.title
            marker.snippet = post.locationName
            marker.icon = getColoredPinDrawable(R.color.eco_green_primary)
            marker.setOnMarkerClickListener { _, _ ->
                updateSummaryCard(post)
                true
            }
            mapView.overlays.add(marker)
        }

        // 2. Add Contaminated Zone Report Marker (Orange)
        val reportPos = GeoPoint(19.3245, -99.1389)
        val reportMarker = Marker(mapView)
        reportMarker.position = reportPos
        reportMarker.title = "🚨 Zona Contaminada: Canal Miramontes"
        reportMarker.snippet = "Acumulación severa de plásticos"
        reportMarker.icon = getColoredPinDrawable(R.color.earth_orange)
        reportMarker.setOnMarkerClickListener { _, _ ->
            binding.chipReported.performClick()
            true
        }
        mapView.overlays.add(reportMarker)

        mapView.invalidate()
    }

    private fun getColoredPinDrawable(colorResId: Int): Drawable? {
        val drawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_location_pin)?.mutate() ?: return null
        val wrappedDrawable = DrawableCompat.wrap(drawable)
        val color = ContextCompat.getColor(requireContext(), colorResId)
        DrawableCompat.setTint(wrappedDrawable, color)
        return wrappedDrawable
    }

    private fun updateSummaryCard(post: CleanWalkPost?) {
        if (post == null) {
            binding.summaryCard.visibility = View.GONE
            return
        }
        binding.summaryCard.visibility = View.VISIBLE
        selectedPost = post

        val context = requireContext()
        val userId = feedViewModel.getCurrentUser()?.id
        val distKm = GeohashUtils.calculateDistanceKm(userLat, userLng, post.latitude, post.longitude)
        val distStr = GeohashUtils.formatDistance(distKm)

        binding.summaryBadgeTextView.text = context.getString(R.string.organizer_format, post.organizerName)
        binding.summaryTitleTextView.text = post.title
        binding.summaryLocationTextView.text = "📍 ${post.locationName} ($distStr)"
        binding.summaryDateTextView.text = context.getString(R.string.date_format, post.date)

        val count = post.participantIds.size
        val max = post.maxAttendees
        binding.summaryAttendeesTextView.text = context.getString(R.string.participants_format, count, max)

        val isParticipating = userId != null && post.participantIds.contains(userId)

        if (isParticipating) {
            binding.summaryAttendButton.text = context.getString(R.string.attending)
            binding.summaryAttendButton.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.eco_mint))
            binding.summaryAttendButton.setTextColor(ContextCompat.getColor(context, R.color.eco_green_dark))
        } else {
            binding.summaryAttendButton.text = context.getString(R.string.attend)
            binding.summaryAttendButton.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.eco_green_primary))
            binding.summaryAttendButton.setTextColor(ContextCompat.getColor(context, R.color.white))
        }

        binding.summaryAttendButton.setOnClickListener {
            feedViewModel.toggleParticipation(post.id)
        }
    }

    override fun onResume() {
        super.onResume()
        binding.osmMapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.osmMapView.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.osmMapView.onDetach()
        _binding = null
    }
}
