package com.example.mycleanwalk.ui.post

import android.Manifest
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.utils.LocationUtils
import com.example.mycleanwalk.databinding.FragmentCreatePostBinding
import com.example.mycleanwalk.ui.map.LocationPickerBottomSheet

class CreatePostFragment : Fragment() {

    private var _binding: FragmentCreatePostBinding? = null
    private val binding get() = _binding!!

    private val postViewModel: PostViewModel by viewModels()
    private var editingPostId: String? = null

    private var currentLat = LocationUtils.DEFAULT_LAT
    private var currentLng = LocationUtils.DEFAULT_LNG

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions.entries.any { it.value }
        if (isGranted) {
            updateGPSLocation()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreatePostBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        editingPostId = arguments?.getString("postId")
        if (editingPostId == null) {
            if (!LocationUtils.hasLocationPermission(requireContext())) {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            } else {
                updateGPSLocation()
            }

            binding.coordinatesTextView.text = LocationUtils.formatCoordinates(currentLat, currentLng)
        }

        binding.useGpsButton.setOnClickListener {
            if (!LocationUtils.hasLocationPermission(requireContext())) {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            } else {
                updateGPSLocation()
                Toast.makeText(requireContext(), "Obteniendo posición GPS actual...", Toast.LENGTH_SHORT).show()
            }
        }

        binding.adjustPinButton.setOnClickListener {
            val picker = LocationPickerBottomSheet(currentLat, currentLng) { lat, lng, address ->
                currentLat = lat
                currentLng = lng
                binding.coordinatesTextView.text = LocationUtils.formatCoordinates(lat, lng)
                if (binding.locationEditText.text.isNullOrBlank()) {
                    binding.locationEditText.setText(address.removePrefix("📍 "))
                }
                Toast.makeText(requireContext(), "Ubicación del evento fijada: $address", Toast.LENGTH_SHORT).show()
            }
            picker.show(childFragmentManager, "LocationPickerBottomSheet")
        }

        editingPostId?.let { postId ->
            val post = postViewModel.getPostForEditing(postId)
            if (post == null) {
                Toast.makeText(requireContext(), getString(R.string.post_not_editable), Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
                return
            }
            binding.titleEditText.setText(post.title)
            binding.descriptionEditText.setText(post.description)
            binding.locationEditText.setText(post.locationName)
            binding.dateEditText.setText(post.date)
            currentLat = post.latitude
            currentLng = post.longitude
            binding.coordinatesTextView.text = LocationUtils.formatCoordinates(currentLat, currentLng)
            binding.maxAttendeesEditText.setText(post.maxAttendees.toString())
            binding.providedMaterialsEditText.setText(post.materialsProvided.joinToString(", "))
            binding.requiredMaterialsEditText.setText(post.materialsRequired.joinToString(", "))
            binding.createTitleTextView.setText(R.string.edit_clean_walk)
            binding.publishButton.setText(R.string.save_changes)
        }

        binding.publishButton.setOnClickListener {
            val title = binding.titleEditText.text.toString().trim()
            val description = binding.descriptionEditText.text.toString().trim()
            val location = binding.locationEditText.text.toString().trim()
            val date = binding.dateEditText.text.toString().trim()
            val maxAttendeesStr = binding.maxAttendeesEditText.text.toString().trim()
            val providedRaw = binding.providedMaterialsEditText.text.toString().trim()
            val requiredRaw = binding.requiredMaterialsEditText.text.toString().trim()

            val maxAttendees = maxAttendeesStr.toIntOrNull() ?: 20
            val providedList = if (providedRaw.isNotBlank()) providedRaw.split(",").map { it.trim() } else listOf("Bolsas compostables", "Guantes de protección")
            val requiredList = if (requiredRaw.isNotBlank()) requiredRaw.split(",").map { it.trim() } else listOf("Botella de agua", "Gorra")

            val postId = editingPostId
            if (postId == null) {
                postViewModel.createCleanWalkFull(
                    title = title,
                    description = description,
                    locationName = location,
                    date = date,
                    latitude = currentLat,
                    longitude = currentLng,
                    materialsProvided = providedList,
                    materialsRequired = requiredList,
                    maxAttendees = maxAttendees
                )
            } else {
                postViewModel.updateCleanWalk(
                    postId = postId,
                    title = title,
                    description = description,
                    locationName = location,
                    date = date,
                    latitude = currentLat,
                    longitude = currentLng,
                    materialsProvided = providedList,
                    materialsRequired = requiredList,
                    maxAttendees = maxAttendees
                )
            }
        }

        postViewModel.createState.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.publishButton.isEnabled = false
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.publishButton.isEnabled = true
                    postViewModel.clearState()
                    val message = if (editingPostId == null) {
                        R.string.post_published
                    } else {
                        R.string.post_updated
                    }
                    Toast.makeText(requireContext(), getString(message), Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.publishButton.isEnabled = true
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
                null -> {
                    binding.progressBar.visibility = View.GONE
                    binding.publishButton.isEnabled = true
                }
            }
        }
    }

    private fun updateGPSLocation() {
        val (lat, lng) = LocationUtils.getCurrentDeviceLocation(requireContext()) { liveLat, liveLng ->
            if (_binding != null) {
                currentLat = liveLat
                currentLng = liveLng
                binding.coordinatesTextView.text = LocationUtils.formatCoordinates(liveLat, liveLng)
            }
        }
        currentLat = lat
        currentLng = lng
        binding.coordinatesTextView.text = LocationUtils.formatCoordinates(lat, lng)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
