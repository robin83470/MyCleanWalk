package com.example.mycleanwalk.ui.post

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.mycleanwalk.R
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.databinding.FragmentPostDetailBinding
import com.google.android.material.chip.Chip

class PostDetailFragment : Fragment() {

    private var _binding: FragmentPostDetailBinding? = null
    private val binding get() = _binding!!

    private val postViewModel: PostViewModel by viewModels()
    private var currentPost: CleanWalkPost? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPostDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val postId = arguments?.getString("postId")
        if (postId == null) {
            Toast.makeText(requireContext(), "Error: Evento no encontrado.", Toast.LENGTH_SHORT).show()
            requireActivity().onBackPressedDispatcher.onBackPressed()
            return
        }

        currentPost = postViewModel.getPostDetails(postId)
        bindPostData(currentPost)

        binding.directionsButton.setOnClickListener {
            val post = currentPost ?: return@setOnClickListener
            val gmmIntentUri = android.net.Uri.parse("geo:${post.latitude},${post.longitude}?q=${android.net.Uri.encode(post.locationName)}")
            val mapIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, gmmIntentUri)
            mapIntent.setPackage("com.google.android.apps.maps")
            try {
                startActivity(mapIntent)
            } catch (_: Exception) {
                val browserIntent = android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://www.google.com/maps/search/?api=1&query=${post.latitude},${post.longitude}")
                )
                startActivity(browserIntent)
            }
        }

        if (arguments?.getBoolean("readOnly") == true) {
            binding.detailJoinButton.visibility = View.GONE
        } else {
            binding.detailJoinButton.setOnClickListener {
                val updated = postViewModel.toggleParticipation(postId)
                if (updated != null) {
                    currentPost = updated
                    bindPostData(updated)
                }
            }
        }
    }

    private fun bindPostData(post: CleanWalkPost?) {
        if (post == null) return
        val context = requireContext()
        val userId = postViewModel.getCurrentUserId()

        binding.detailOrganizerBadge.text = context.getString(R.string.organizer_format, post.organizerName)
        binding.detailTitleTextView.text = post.title
        binding.detailDescriptionTextView.text = post.description
        binding.detailLocationTextView.text = context.getString(R.string.location_format, post.locationName)
        binding.detailDateTextView.text = context.getString(R.string.date_format, post.date)

        val count = post.participantIds.size
        val max = post.maxAttendees
        binding.detailParticipantsTextView.text = context.getString(R.string.participants_detail_format, count, max)
        binding.attendeesProgressBar.max = max
        binding.attendeesProgressBar.progress = count

        // Provided materials (Mint chips)
        binding.providedChipsGroup.removeAllViews()
        val provided = post.materialsProvided.ifEmpty { listOf("Bolsas de basura", "Guantes de protección") }
        for (item in provided) {
            val chip = Chip(context).apply {
                text = "✓ $item"
                setChipBackgroundColorResource(R.color.eco_mint)
                setTextColor(ContextCompat.getColor(context, R.color.eco_green_dark))
                isClickable = false
                isCheckable = false
            }
            binding.providedChipsGroup.addView(chip)
        }

        // Required materials (Orange chips)
        binding.requiredChipsGroup.removeAllViews()
        val required = post.materialsRequired.ifEmpty { listOf("Agua en termo", "Gorra", "Protector solar") }
        for (item in required) {
            val chip = Chip(context).apply {
                text = "🎒 $item"
                setChipBackgroundColorResource(R.color.eco_amber_light)
                setTextColor(ContextCompat.getColor(context, R.color.earth_orange))
                isClickable = false
                isCheckable = false
            }
            binding.requiredChipsGroup.addView(chip)
        }

        val isParticipating = (userId != null) && post.participantIds.contains(userId)

        if (isParticipating) {
            binding.detailJoinButton.text = context.getString(R.string.leave)
            binding.detailJoinButton.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.eco_amber))
            binding.detailJoinButton.setTextColor(ContextCompat.getColor(context, R.color.white))
        } else {
            binding.detailJoinButton.text = context.getString(R.string.join_clean_walk)
            binding.detailJoinButton.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.eco_green_primary))
            binding.detailJoinButton.setTextColor(ContextCompat.getColor(context, R.color.white))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
