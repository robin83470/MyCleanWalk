package com.example.mycleanwalk.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.mycleanwalk.R
import com.example.mycleanwalk.databinding.FragmentProfileBinding
import com.example.mycleanwalk.ui.feed.FeedViewModel
import com.google.android.material.chip.Chip

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val feedViewModel: FeedViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentUser = feedViewModel.getCurrentUser()
        if (currentUser != null) {
            binding.profileInitialTextView.text = currentUser.name.take(1).uppercase()
            binding.profileNameTextView.text = currentUser.name
            binding.profileUsernameTextView.text = if (currentUser.username.isNotEmpty()) "@${currentUser.username}" else currentUser.email
            binding.profileCityTextView.text = "📍 ${currentUser.city}"
            binding.profileBioTextView.text = currentUser.bio.ifEmpty { "Eco-voluntario en EcoStep CDMX" }

            binding.kgMetricTextView.text = String.format(java.util.Locale.US, "%.1f", currentUser.kgCollected)
            binding.kmMetricTextView.text = String.format(java.util.Locale.US, "%.1f", currentUser.kmWalked)
            binding.eventsMetricTextView.text = currentUser.eventsAttended.toString()

            binding.badgesChipGroup.removeAllViews()
            val badges = currentUser.badges.ifEmpty { listOf("Primer Paso", "Guardián Verde", "Héroe CDMX") }
            for (badge in badges) {
                val chip = Chip(requireContext()).apply {
                    text = "🏆 $badge"
                    setChipBackgroundColorResource(R.color.eco_mint)
                    setTextColor(requireContext().getColor(R.color.eco_green_primary))
                    isClickable = false
                    isCheckable = false
                }
                binding.badgesChipGroup.addView(chip)
            }
        }

        binding.profileLogoutButton.setOnClickListener {
            feedViewModel.logout()
            findNavController().navigate(R.id.loginFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
