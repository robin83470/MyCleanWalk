package com.example.mycleanwalk

import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.model.User
import com.example.mycleanwalk.data.repository.PostRepository
import java.util.UUID
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PostRepositoryTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Test
    fun createPostTrimsFieldsAndAddsOrganizerAsParticipant() {
        val repository = PostRepository.getInstance()
        val organizer = newUser()

        val result = repository.createPost(
            "  Cleanup  ",
            "  Bring gloves  ",
            "  Chapultepec  ",
            "  Saturday  ",
            organizer
        )

        assertTrue(result is Resource.Success)
        val post = (result as Resource.Success).data
        assertEquals("Cleanup", post.title)
        assertEquals("Bring gloves", post.description)
        assertEquals("Chapultepec", post.locationName)
        assertEquals("Saturday", post.date)
        assertEquals(organizer.id, post.organizerId)
        assertTrue(organizer.id in post.participantIds)

        repository.deletePost(post.id, organizer)
    }

    @Test
    fun createPostRejectsBlankRequiredFields() {
        val repository = PostRepository.getInstance()
        val organizer = newUser()

        assertTrue(repository.createPost("", "Description", "Location", "Date", organizer) is Resource.Error)
        assertTrue(repository.createPost("Title", " ", "Location", "Date", organizer) is Resource.Error)
        assertTrue(repository.createPost("Title", "Description", "", "Date", organizer) is Resource.Error)
        assertTrue(repository.createPost("Title", "Description", "Location", " ", organizer) is Resource.Error)
        assertTrue(repository.getPostsForUser(organizer.id).isEmpty())
    }

    @Test
    fun organizerCanUpdateAndDeleteOwnPost() {
        val repository = PostRepository.getInstance()
        val organizer = newUser()
        val post = createPost(organizer)

        val updateResult = repository.updatePost(
            post.id,
            "Updated title",
            "Updated description",
            "Updated location",
            "Updated date",
            organizer
        )

        assertTrue(updateResult is Resource.Success)
        assertEquals("Updated title", repository.getPostById(post.id)?.title)

        val deleteResult = repository.deletePost(post.id, organizer)
        assertTrue(deleteResult is Resource.Success)
        assertNull(repository.getPostById(post.id))
    }

    @Test
    fun anotherUserCannotUpdateOrDeletePost() {
        val repository = PostRepository.getInstance()
        val organizer = newUser()
        val otherUser = newUser()
        val post = createPost(organizer)

        val updateResult = repository.updatePost(
            post.id,
            "Unauthorized title",
            "Description",
            "Location",
            "Date",
            otherUser
        )
        val deleteResult = repository.deletePost(post.id, otherUser)

        assertTrue(updateResult is Resource.Error)
        assertTrue(deleteResult is Resource.Error)
        assertFalse(repository.getPostById(post.id)?.title == "Unauthorized title")
        assertEquals(post, repository.getPostById(post.id))

        repository.deletePost(post.id, organizer)
    }

    @Test
    fun getPostsForUserIncludesCreatedAndJoinedPostsOnly() {
        val repository = PostRepository.getInstance()
        val user = newUser()
        val otherOrganizer = newUser()
        val unrelatedOrganizer = newUser()
        val createdPost = createPost(user)
        val joinedPost = createPost(otherOrganizer)
        val unrelatedPost = createPost(unrelatedOrganizer)

        assertTrue(repository.toggleParticipation(joinedPost.id, user.id) is Resource.Success)

        val userPosts = repository.getPostsForUser(user.id)
        val userPostIds = userPosts.map { it.id }.toSet()

        assertTrue(createdPost.id in userPostIds)
        assertTrue(joinedPost.id in userPostIds)
        assertFalse(unrelatedPost.id in userPostIds)

        repository.deletePost(createdPost.id, user)
        repository.deletePost(joinedPost.id, otherOrganizer)
        repository.deletePost(unrelatedPost.id, unrelatedOrganizer)
    }

    @Test
    fun userCanCancelParticipationAndPostDisappearsFromTheirList() {
        val repository = PostRepository.getInstance()
        val organizer = newUser()
        val participant = newUser()
        val post = createPost(organizer)

        assertTrue(repository.toggleParticipation(post.id, participant.id) is Resource.Success)

        val result = repository.cancelParticipation(post.id, participant.id)

        assertTrue(result is Resource.Success)
        assertFalse(participant.id in repository.getPostById(post.id)?.participantIds.orEmpty())
        assertFalse(post.id in repository.getPostsForUser(participant.id).map { it.id })
        assertTrue(post.id in repository.getPostsForUser(organizer.id).map { it.id })

        repository.deletePost(post.id, organizer)
    }

    @Test
    fun toggleParticipationJoinsAndLeavesPost() {
        val repository = PostRepository.getInstance()
        val organizer = newUser()
        val participant = newUser()
        val post = createPost(organizer)

        val joined = repository.toggleParticipation(post.id, participant.id)
        assertTrue(joined is Resource.Success)
        assertTrue(participant.id in (joined as Resource.Success).data.participantIds)

        val left = repository.toggleParticipation(post.id, participant.id)
        assertTrue(left is Resource.Success)
        assertFalse(participant.id in (left as Resource.Success).data.participantIds)

        repository.deletePost(post.id, organizer)
    }

    private fun createPost(organizer: User) =
        (PostRepository.getInstance().createPost(
            "Title",
            "Description",
            "Location",
            "Date",
            organizer
        ) as Resource.Success).data

    private fun newUser() = User(
        id = UUID.randomUUID().toString(),
        name = "Test organizer",
        email = "${UUID.randomUUID()}@example.test"
    )
}
