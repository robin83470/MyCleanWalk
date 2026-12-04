package com.example.mycleanwalk.ui.feed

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
            binding.syncStatusTextView.visibility =
                if (post.isSynced) View.GONE else View.VISIBLE

            val isParticipating = currentUserId != null && post.participantIds.contains(currentUserId)
            val isOwnedByCurrentUser = currentUserId != null && post.organizerId == currentUserId
            val participantCount = post.participantIds.size
            val participantsText = if (isMyCleanWalksList) {
                R.string.participants_short_format
            } else {
                R.string.participants_format
            }
            binding.participantsCountTextView.text = context.getString(participantsText, participantCount)
            val showCancelParticipation = isMyCleanWalksList && isParticipating && !isOwnedByCurrentUser
            binding.joinButton.visibility =
                if (!isMyCleanWalksList || showCancelParticipation) View.VISIBLE else View.GONE
            binding.editButton.visibility =
                if (isMyCleanWalksList && isOwnedByCurrentUser) View.VISIBLE else View.GONE
            binding.deleteButton.visibility =
                if (isMyCleanWalksList && isOwnedByCurrentUser) View.VISIBLE else View.GONE

            if (isParticipating) {
                binding.joinButton.text = context.getString(R.string.leave)
                binding.joinButton.setBackgroundColor(ContextCompat.getColor(context, R.color.eco_amber_light))
                binding.joinButton.setTextColor(ContextCompat.getColor(context, R.color.eco_amber))
            } else {
                binding.joinButton.text = context.getString(R.string.join)
                binding.joinButton.setBackgroundColor(ContextCompat.getColor(context, R.color.eco_green_container))
                binding.joinButton.setTextColor(ContextCompat.getColor(context, R.color.eco_green_primary))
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
