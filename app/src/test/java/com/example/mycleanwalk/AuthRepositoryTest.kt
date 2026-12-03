package com.example.mycleanwalk

import com.example.mycleanwalk.data.model.Resource
import com.example.mycleanwalk.data.repository.AuthRepository
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {

    private val repository = AuthRepository.getInstance()

    @Before
    fun logOutBeforeTest() {
        repository.logout()
    }

    @After
    fun logOutAfterTest() {
        repository.logout()
    }

    @Test
    fun registerCreatesUserAndRejectsDuplicateEmail() {
        val email = uniqueEmail()

        val result = repository.register("  Ana Lopez  ", email, "safe-password")

        assertTrue(result is Resource.Success)
        val user = (result as Resource.Success).data
        assertEquals("Ana Lopez", user.name)
        assertEquals(email, user.email)
        assertEquals(user, repository.getCurrentUser())

        assertTrue(repository.register("Another User", email, "another-password") is Resource.Error)
    }

    @Test
    fun loginAcceptsRegisteredCredentialsAndLogoutClearsSession() {
        val email = uniqueEmail()
        val registeredUser = (repository.register("Ana Lopez", email, "safe-password") as Resource.Success).data
        repository.logout()

        assertTrue(repository.login(email, "wrong-password") is Resource.Error)

        val loginResult = repository.login(email, "safe-password")
        assertTrue(loginResult is Resource.Success)
        assertEquals(registeredUser, repository.getCurrentUser())

        repository.logout()
        assertNull(repository.getCurrentUser())
    }

    @Test
    fun loginAndRegistrationRejectBlankRequiredFields() {
        assertTrue(repository.login("", "password") is Resource.Error)
        assertTrue(repository.login("user@example.test", " ") is Resource.Error)
        assertTrue(repository.register("", uniqueEmail(), "password") is Resource.Error)
        assertTrue(repository.register("Name", " ", "password") is Resource.Error)
        assertTrue(repository.register("Name", uniqueEmail(), "") is Resource.Error)
        assertNull(repository.getCurrentUser())
    }

    @Test
    fun loginRejectsUnknownEmail() {
        assertTrue(repository.login(uniqueEmail(), "password") is Resource.Error)
        assertNull(repository.getCurrentUser())
    }

    private fun uniqueEmail() = "${UUID.randomUUID()}@example.test"
}
