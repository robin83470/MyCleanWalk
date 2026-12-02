package com.example.mycleanwalk.ui.post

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

        val isParticipating = (userId != null) && post.participantIds.contains(userId)
        val count = post.participantIds.size

        binding.detailParticipantsTextView.text = context.getString(R.string.participants_detail_format, count)

        if (isParticipating) {
            binding.detailJoinButton.text = context.getString(R.string.leave)
            binding.detailJoinButton.setBackgroundColor(ContextCompat.getColor(context, R.color.eco_amber))
        } else {
            binding.detailJoinButton.text = context.getString(R.string.join_clean_walk)
            binding.detailJoinButton.setBackgroundColor(ContextCompat.getColor(context, R.color.eco_green_primary))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
