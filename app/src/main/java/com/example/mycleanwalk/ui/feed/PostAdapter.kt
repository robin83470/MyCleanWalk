package com.example.mycleanwalk.ui.feed

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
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
    private val onJoinClick: (CleanWalkPost) -> Unit,
    private val isMyCleanWalksList: Boolean = false,
    private val onEditClick: (CleanWalkPost) -> Unit = {},
    private val onDeleteClick: (CleanWalkPost) -> Unit = {}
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
            val isOwnedByCurrentUser = currentUserId != null && post.organizerId == currentUserId
            val participantCount = post.participantIds.size
            val maxAttendees = post.maxAttendees

            val participantsText = if (isMyCleanWalksList) {
                R.string.participants_short_format
            } else {
                R.string.participants_format
            }
            binding.participantsCountTextView.text = if (isMyCleanWalksList) {
                context.getString(participantsText, participantCount)
            } else {
                context.getString(participantsText, participantCount, maxAttendees)
            }
            binding.postProgressBar.max = maxAttendees
            binding.postProgressBar.progress = participantCount
            val showCancelParticipation = isMyCleanWalksList && isParticipating && !isOwnedByCurrentUser
            binding.joinButton.visibility =
                if (!isMyCleanWalksList || showCancelParticipation) View.VISIBLE else View.GONE
            binding.editButton.visibility =
                if (isMyCleanWalksList && isOwnedByCurrentUser) View.VISIBLE else View.GONE
            binding.deleteButton.visibility =
                if (isMyCleanWalksList && isOwnedByCurrentUser) View.VISIBLE else View.GONE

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
            binding.editButton.setOnClickListener {
                onEditClick(post)
            }
            binding.deleteButton.setOnClickListener {
                onDeleteClick(post)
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
