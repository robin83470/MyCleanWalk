package com.example.mycleanwalk.ui.reports

import android.Manifest
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.data.repository.ReportRepository
import com.example.mycleanwalk.data.utils.LocationUtils
import com.example.mycleanwalk.databinding.FragmentCreateReportBinding
import com.example.mycleanwalk.ui.map.LocationPickerBottomSheet

class CreateReportFragment : Fragment() {

    private var _binding: FragmentCreateReportBinding? = null
    private val binding get() = _binding!!

    private val reportRepository = ReportRepository.getInstance()
    private val authRepository = AuthRepository.getInstance()

    private var selectedImageUri: Uri? = null
    private var currentLat = LocationUtils.DEFAULT_LAT
    private var currentLng = LocationUtils.DEFAULT_LNG

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            binding.reportImageView.setImageURI(uri)
            binding.reportImageView.visibility = View.VISIBLE
            binding.imagePlaceholderLayout.visibility = View.GONE
            Toast.makeText(requireContext(), "Fotografía de evidencia adjuntada con éxito.", Toast.LENGTH_SHORT).show()
        }
    }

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
        _binding = FragmentCreateReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Request runtime permission or fetch current GPS location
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
                if (binding.reportLocationEditText.text.isNullOrBlank()) {
                    binding.reportLocationEditText.setText(address.removePrefix("📍 "))
                }
                Toast.makeText(requireContext(), "Ubicación fijada en el mapa: $address", Toast.LENGTH_SHORT).show()
            }
            picker.show(childFragmentManager, "LocationPickerBottomSheet")
        }

        binding.imagePickerCard.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        binding.submitReportButton.setOnClickListener {
            val title = binding.reportTitleEditText.text.toString().trim()
            val location = binding.reportLocationEditText.text.toString().trim()
            val description = binding.reportDescriptionEditText.text.toString().trim()

            val currentUser = authRepository.getCurrentUser()
            if (currentUser == null) {
                Toast.makeText(requireContext(), "Debes iniciar sesión para publicar un reporte.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val wasteType = when (binding.wasteTypeChipGroup.checkedChipId) {
                binding.chipPlastic.id -> "Plástico"
                binding.chipDebris.id -> "Escombro"
                binding.chipOrganic.id -> "Orgánico"
                else -> "Mixto"
            }

            val severity = when (binding.severityChipGroup.checkedChipId) {
                binding.chipSeverityLight.id -> "Leve"
                binding.chipSeveritySevere.id -> "Grave"
                else -> "Moderado"
            }

            val result = reportRepository.createReport(
                title = title,
                description = description,
                locationName = location,
                wasteType = wasteType,
                severity = severity,
                latitude = currentLat,
                longitude = currentLng,
                currentUser = currentUser
            )

            when (result) {
                is Resource.Success -> {
                    Toast.makeText(requireContext(), "¡Reporte publicado con éxito!", Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }
                is Resource.Error -> {
                    Toast.makeText(requireContext(), result.message, Toast.LENGTH_SHORT).show()
                }
                else -> {}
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
