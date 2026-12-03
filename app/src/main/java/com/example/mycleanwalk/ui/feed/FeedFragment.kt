package com.example.mycleanwalk.ui.feed

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.data.utils.LocationUtils
import com.example.mycleanwalk.databinding.FragmentFeedBinding
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker

class FeedFragment : Fragment() {

    private var _binding: FragmentFeedBinding? = null
    private val binding get() = _binding!!

    private val feedViewModel: FeedViewModel by viewModels()
    private lateinit var postAdapter: PostAdapter

    private var userLat = LocationUtils.DEFAULT_LAT
    private var userLng = LocationUtils.DEFAULT_LNG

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

        _binding = FragmentFeedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val (lat, lng) = LocationUtils.getCurrentDeviceLocation(requireContext())
        userLat = lat
        userLng = lng

        setupHeaderMapView()

        val currentUser = feedViewModel.getCurrentUser()
        if (currentUser != null) {
            binding.welcomeTextView.text = getString(R.string.welcome_user, currentUser.name)
        } else {
            binding.welcomeTextView.text = getString(R.string.welcome_default)
        }

        postAdapter = PostAdapter(
            currentUserId = currentUser?.id,
            onItemClick = { post ->
                val bundle = Bundle().apply { putString("postId", post.id) }
                findNavController().navigate(R.id.action_feedFragment_to_postDetailFragment, bundle)
            },
            onJoinClick = { post ->
                feedViewModel.toggleParticipation(post.id)
            }
        )

        binding.postsRecyclerView.adapter = postAdapter

        feedViewModel.posts.observe(viewLifecycleOwner) { posts ->
            if (posts.isNullOrEmpty()) {
                binding.emptyStateTextView.visibility = View.VISIBLE
                binding.postsRecyclerView.visibility = View.GONE
            } else {
                binding.emptyStateTextView.visibility = View.GONE
                binding.postsRecyclerView.visibility = View.VISIBLE
                postAdapter.submitList(posts)
                updateMapMarkers(posts)
            }
        }

        binding.recenterFeedMapFab.setOnClickListener {
            val (updatedLat, updatedLng) = LocationUtils.getCurrentDeviceLocation(requireContext())
            userLat = updatedLat
            userLng = updatedLng
            binding.feedTopMapView.controller.animateTo(GeoPoint(userLat, userLng), 12.5, 1000L)
            Toast.makeText(requireContext(), "Mapa centrado en tu posición GPS (${LocationUtils.formatCoordinates(userLat, userLng)}).", Toast.LENGTH_SHORT).show()
        }

        binding.createPostFab.setOnClickListener {
            findNavController().navigate(R.id.action_feedFragment_to_createPostFragment)
        }

        binding.myCleanWalksButton.setOnClickListener {
            findNavController().navigate(R.id.action_feedFragment_to_myCleanWalksFragment)
        }

        binding.logoutImageView.setOnClickListener {
            feedViewModel.logout()
            findNavController().navigate(R.id.action_feedFragment_to_loginFragment)
        }
    }

    private fun setupHeaderMapView() {
        val mapView = binding.feedTopMapView
        mapView.setTileSource(PUBLIC_TILE_SOURCE)
        mapView.setMultiTouchControls(true)

        val controller = mapView.controller
        controller.setZoom(11.5)
        controller.setCenter(GeoPoint(userLat, userLng))
    }

    private fun updateMapMarkers(posts: List<CleanWalkPost>) {
        val mapView = binding.feedTopMapView
        mapView.overlays.clear()

        for (post in posts) {
            val marker = Marker(mapView)
            marker.position = GeoPoint(post.latitude, post.longitude)
            marker.title = post.title
            marker.snippet = post.locationName
            marker.icon = getColoredPinDrawable(R.color.eco_green_primary)
            marker.setOnMarkerClickListener { _, _ ->
                val bundle = Bundle().apply { putString("postId", post.id) }
                findNavController().navigate(R.id.action_feedFragment_to_postDetailFragment, bundle)
                true
            }
            mapView.overlays.add(marker)
        }

        mapView.invalidate()
    }

    private fun getColoredPinDrawable(colorResId: Int): Drawable? {
        val drawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_location_pin)?.mutate() ?: return null
        val wrappedDrawable = DrawableCompat.wrap(drawable)
        val color = ContextCompat.getColor(requireContext(), colorResId)
        DrawableCompat.setTint(wrappedDrawable, color)
        return wrappedDrawable
    }

    override fun onResume() {
        super.onResume()
        binding.feedTopMapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.feedTopMapView.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.feedTopMapView.onDetach()
        _binding = null
    }
}
