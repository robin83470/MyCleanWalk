package com.example.mycleanwalk.ui.post

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.databinding.FragmentCreatePostBinding
import java.io.File

class CreatePostFragment : Fragment() {

    private var _binding: FragmentCreatePostBinding? = null
    private val binding get() = _binding!!

    private val postViewModel: PostViewModel by viewModels()
    private var editingPostId: String? = null
    private var selectedLatitude: Double? = null
    private var selectedLongitude: Double? = null
    private var selectedImageUri: String? = null
    private var locationListener: LocationListener? = null

    private val requestLocationPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (permissions.values.any { it }) {
                readCurrentLocation()
            } else {
                Toast.makeText(
                    requireContext(),
                    R.string.location_permission_needed,
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                capturePhoto()
            } else {
                Toast.makeText(
                    requireContext(),
                    R.string.camera_permission_needed,
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private var pendingImageUri: Uri? = null
    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val imageUri = pendingImageUri
            if (success && imageUri != null) {
                selectedImageUri = imageUri.toString()
                binding.photoPreviewImageView.setImageURI(imageUri)
                binding.photoPreviewImageView.visibility = View.VISIBLE
            } else {
                imageUri?.path?.let(::File)?.delete()
            }
            pendingImageUri = null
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

        selectedLatitude = savedInstanceState?.getDouble(KEY_LATITUDE)
            ?.takeIf { savedInstanceState.containsKey(KEY_LATITUDE) }
        selectedLongitude = savedInstanceState?.getDouble(KEY_LONGITUDE)
            ?.takeIf { savedInstanceState.containsKey(KEY_LONGITUDE) }
        selectedImageUri = savedInstanceState?.getString(KEY_IMAGE_URI)
        pendingImageUri = savedInstanceState?.getString(KEY_PENDING_IMAGE_URI)?.let(Uri::parse)
        showSelectedLocation()
        showSelectedImage()

        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }

        editingPostId = arguments?.getString("postId")
        editingPostId?.let { postId ->
            postViewModel.observePostForEditing(postId).observe(viewLifecycleOwner) { post ->
                if (post == null) {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.post_not_editable),
                        Toast.LENGTH_SHORT
                    ).show()
                    findNavController().popBackStack()
                    return@observe
                }
                binding.titleEditText.setText(post.title)
                binding.descriptionEditText.setText(post.description)
                binding.locationEditText.setText(post.locationName)
                binding.dateEditText.setText(post.date)
                selectedLatitude = post.latitude
                selectedLongitude = post.longitude
                selectedImageUri = post.imageUri
                showSelectedLocation()
                showSelectedImage()
                binding.toolbar.title = getString(R.string.edit_clean_walk)
                binding.publishButton.setText(R.string.save_changes)
            }
        }

        binding.getGpsButton.setOnClickListener {
            val hasLocationPermission =
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
            if (hasLocationPermission) {
                readCurrentLocation()
            } else {
                requestLocationPermission.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }

        binding.takePictureButton.setOnClickListener {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                capturePhoto()
            } else {
                requestCameraPermission.launch(Manifest.permission.CAMERA)
            }
        }

        binding.publishButton.setOnClickListener {
            val title = binding.titleEditText.text.toString().trim()
            val description = binding.descriptionEditText.text.toString().trim()
            val location = binding.locationEditText.text.toString().trim()
            val date = binding.dateEditText.text.toString().trim()

            val postId = editingPostId
            if (postId == null) {
                postViewModel.createCleanWalk(
                    title,
                    description,
                    location,
                    date,
                    selectedLatitude,
                    selectedLongitude,
                    selectedImageUri
                )
            } else {
                postViewModel.updateCleanWalk(
                    postId,
                    title,
                    description,
                    location,
                    date,
                    selectedLatitude,
                    selectedLongitude,
                    selectedImageUri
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

    private fun readCurrentLocation() {
        val locationManager =
            requireContext().getSystemService(LocationManager::class.java)
        val enabledProviders = locationManager.getProviders(true)
        if (enabledProviders.isEmpty()) {
            Toast.makeText(
                requireContext(),
                R.string.location_services_disabled,
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            val lastKnownLocation = enabledProviders
                .mapNotNull { provider -> locationManager.getLastKnownLocation(provider) }
                .maxByOrNull(Location::getTime)
            if (lastKnownLocation != null) {
                updateSelectedLocation(lastKnownLocation)
                return
            }

            val provider = enabledProviders.firstOrNull { it == LocationManager.GPS_PROVIDER }
                ?: enabledProviders.first()
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    locationManager.removeUpdates(this)
                    locationListener = null
                    updateSelectedLocation(location)
                }
            }
            locationListener = listener
            locationManager.requestLocationUpdates(
                provider,
                0L,
                0f,
                listener,
                Looper.getMainLooper()
            )
            Toast.makeText(
                requireContext(),
                R.string.location_waiting,
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: SecurityException) {
            locationListener = null
            Toast.makeText(
                requireContext(),
                R.string.location_permission_needed,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun updateSelectedLocation(location: Location) {
        selectedLatitude = location.latitude
        selectedLongitude = location.longitude
        if (_binding != null) {
            showSelectedLocation()
        }
    }

    private fun showSelectedLocation() {
        val latitude = selectedLatitude ?: return
        val longitude = selectedLongitude ?: return
        binding.gpsCoordinatesTextView.text =
            getString(R.string.gps_coordinates_format, latitude, longitude)
        binding.gpsCoordinatesTextView.visibility = View.VISIBLE
    }

    private fun capturePhoto() {
        val picturesDirectory = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        if (picturesDirectory == null) {
            Toast.makeText(requireContext(), R.string.photo_storage_failed, Toast.LENGTH_LONG).show()
            return
        }
        val imageDirectory = File(picturesDirectory, "clean-walks")
        if (!imageDirectory.exists() && !imageDirectory.mkdirs()) {
            Toast.makeText(requireContext(), R.string.photo_storage_failed, Toast.LENGTH_LONG).show()
            return
        }

        val imageFile = File(imageDirectory, "clean_walk_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            imageFile
        )
        pendingImageUri = uri
        try {
            takePicture.launch(uri)
        } catch (_: ActivityNotFoundException) {
            imageFile.delete()
            pendingImageUri = null
            Toast.makeText(requireContext(), R.string.camera_app_unavailable, Toast.LENGTH_LONG).show()
        }
    }

    private fun showSelectedImage() {
        selectedImageUri?.let { imageUri ->
            binding.photoPreviewImageView.setImageURI(Uri.parse(imageUri))
            binding.photoPreviewImageView.visibility = View.VISIBLE
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        selectedLatitude?.let { outState.putDouble(KEY_LATITUDE, it) }
        selectedLongitude?.let { outState.putDouble(KEY_LONGITUDE, it) }
        selectedImageUri?.let { outState.putString(KEY_IMAGE_URI, it) }
        pendingImageUri?.let { outState.putString(KEY_PENDING_IMAGE_URI, it.toString()) }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        locationListener?.let { listener ->
            requireContext().getSystemService(LocationManager::class.java).removeUpdates(listener)
        }
        locationListener = null
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_LATITUDE = "selected_latitude"
        private const val KEY_LONGITUDE = "selected_longitude"
        private const val KEY_IMAGE_URI = "selected_image_uri"
        private const val KEY_PENDING_IMAGE_URI = "pending_image_uri"
    }
}
