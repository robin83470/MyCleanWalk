package com.example.mycleanwalk.ui.feed

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mycleanwalk.R
import com.example.mycleanwalk.data.model.CleanWalkPost
import com.example.mycleanwalk.databinding.ItemCleanWalkPostBinding

class PostAdapter(
    private val currentUserId: String?,
    private val onItemClick: (CleanWalkPost) -> Unit,
    private val onJoinClick: (CleanWalkPost) -> Unit
) : ListAdapter<CleanWalkPost, PostAdapter.PostViewHolder>(PostDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val binding = ItemCleanWalkPostBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PostViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PostViewHolder(
        private val binding: ItemCleanWalkPostBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(post: CleanWalkPost) {
            val context = binding.root.context
            binding.organizerBadge.text = context.getString(R.string.organizer_format, post.organizerName)
            binding.titleTextView.text = post.title
            binding.descriptionTextView.text = post.description
            binding.locationTextView.text = context.getString(R.string.location_format, post.locationName)
            binding.dateTextView.text = context.getString(R.string.date_format, post.date)

            val isParticipating = currentUserId != null && post.participantIds.contains(currentUserId)
            val participantCount = post.participantIds.size
            val maxAttendees = post.maxAttendees

            binding.participantsCountTextView.text = context.getString(R.string.participants_format, participantCount, maxAttendees)
            binding.postProgressBar.max = maxAttendees
            binding.postProgressBar.progress = participantCount

            if (isParticipating) {
                binding.joinButton.text = context.getString(R.string.attending)
                binding.joinButton.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.eco_mint))
                binding.joinButton.setTextColor(ContextCompat.getColor(context, R.color.eco_green_dark))
            } else {
                binding.joinButton.text = context.getString(R.string.attend)
                binding.joinButton.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.eco_green_primary))
                binding.joinButton.setTextColor(ContextCompat.getColor(context, R.color.white))
            }

            binding.root.setOnClickListener {
                onItemClick(post)
            }

            binding.joinButton.setOnClickListener {
                onJoinClick(post)
            }
        }
    }

    class PostDiffCallback : DiffUtil.ItemCallback<CleanWalkPost>() {
        override fun areItemsTheSame(oldItem: CleanWalkPost, newItem: CleanWalkPost): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: CleanWalkPost, newItem: CleanWalkPost): Boolean {
            return oldItem == newItem
        }
    }
}
