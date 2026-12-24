package com.proestate.app.ui.screens.auth

import com.proestate.app.R
import com.proestate.app.core.util.UiText
import com.proestate.app.domain.model.OrganizationMembership
import com.proestate.app.domain.model.UserRole
import com.proestate.app.test.FakeAuthRepository
import com.proestate.app.test.FakePreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.After
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)

class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setupDispatchers() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownDispatchers() {
        Dispatchers.resetMain()
    }

    private lateinit var authRepo: FakeAuthRepository
    private lateinit var prefsRepo: FakePreferencesRepository
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setup() {
        authRepo = FakeAuthRepository()
        prefsRepo = FakePreferencesRepository()
        viewModel = AuthViewModel(authRepo, prefsRepo)
    }

    @Test
    fun `initial state has correct defaults`() = runTest {
        val state = viewModel.uiState.value
        assertFalse(state.isLoggedIn)
        assertFalse(state.isRegisterMode)
        assertFalse(state.isLoading)
        assertNull(state.currentUserId)
        assertNull(state.activeOrganizationId)
        assertNull(state.activeOrganizationName)
        assertNull(state.activeUserRole)
        assertEquals("USD", state.activeCurrency)
        assertTrue(state.organizations.isEmpty())
        assertNull(state.errorMessage)
        assertNull(state.successMessage)
    }

    @Test
    fun `checkSession when logged in updates state and loads orgs`() = runTest {
        val membership = OrganizationMembership(
            id = "mem-1",
            organizationId = "org-1",
            organizationName = "Test Org",
            defaultCurrency = "USD",
            userId = "test-user-id",
            role = UserRole.ORG_ADMIN,
            isActive = true
        )
        authRepo.addOrganization(membership)
        authRepo.setLoggedIn(true)
        authRepo.setCurrentUserId("test-user-id")

        viewModel.checkSession()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isLoggedIn)
        assertEquals("test-user-id", state.currentUserId)
        assertEquals(1, state.organizations.size)
        assertEquals("Test Org", state.organizations[0].organizationName)
    }

    @Test
    fun `checkSession when not logged in clears state`() = runTest {
        authRepo.setLoggedIn(false)

        viewModel.checkSession()

        val state = viewModel.uiState.value
        assertFalse(state.isLoggedIn)
        assertNull(state.currentUserId)
        assertTrue(state.organizations.isEmpty())
    }

    @Test
    fun `toggleAuthMode switches between login and register`() = runTest {
        assertFalse(viewModel.uiState.value.isRegisterMode)
        viewModel.toggleAuthMode()
        assertTrue(viewModel.uiState.value.isRegisterMode)
        viewModel.toggleAuthMode()
        assertFalse(viewModel.uiState.value.isRegisterMode)
    }

    @Test
    fun `signIn with blank credentials shows error`() = runTest {
        viewModel.signIn("", "password")
        assertEquals(UiText.Res(R.string.err_enter_credentials), viewModel.uiState.value.errorMessage)

        viewModel.clearMessages()
        viewModel.signIn("email@test.com", "")
        assertEquals(UiText.Res(R.string.err_enter_credentials), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `signIn success updates state and loads orgs`() = runTest {
        val membership = OrganizationMembership(
            id = "mem-1",
            organizationId = "org-1",
            organizationName = "Test Org",
            defaultCurrency = "USD",
            userId = "test-user-id",
            role = UserRole.ORG_ADMIN,
            isActive = true
        )
        authRepo.addOrganization(membership)

        viewModel.signIn("test@test.com", "password")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isLoggedIn)
        assertEquals("test-user-id", state.currentUserId)
        assertEquals(1, state.organizations.size)
        assertNull(state.errorMessage)
    }

    @Test
    fun `signIn failure shows backend error`() = runTest {
        authRepo.setShouldFailSignIn(true)

        viewModel.signIn("test@test.com", "password")
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
        assertFalse(viewModel.uiState.value.isLoggedIn)
    }

    @Test
    fun `signUp with blank fields shows error`() = runTest {
        viewModel.signUp("", "password", "name")
        assertEquals(UiText.Res(R.string.err_fill_all_fields), viewModel.uiState.value.errorMessage)

        viewModel.clearMessages()
        viewModel.signUp("test@test.com", "", "name")
        assertEquals(UiText.Res(R.string.err_fill_all_fields), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `signUp success when already logged in shows success and loads orgs`() = runTest {
        val membership = OrganizationMembership(
            id = "mem-1",
            organizationId = "org-1",
            organizationName = "Test Org",
            defaultCurrency = "USD",
            userId = "test-user-id",
            role = UserRole.ORG_ADMIN,
            isActive = true
        )
        authRepo.addOrganization(membership)

        viewModel.signUp("test@test.com", "password", "Test User")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isLoggedIn)
        assertEquals(UiText.Res(R.string.msg_account_created), state.successMessage)
        assertEquals(1, state.organizations.size)
    }

    @Test
    fun `signUp failure shows backend error`() = runTest {
        authRepo.setShouldFailSignUp(true)

        viewModel.signUp("test@test.com", "password", "Test User")
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `sendPasswordReset with blank email shows error`() = runTest {
        viewModel.sendPasswordReset("")
        assertEquals(UiText.Res(R.string.err_enter_email), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `sendPasswordReset success shows success message`() = runTest {
        viewModel.sendPasswordReset("test@test.com")
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.reset_link_sent), viewModel.uiState.value.successMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `sendPasswordReset failure shows backend error`() = runTest {
        authRepo.setShouldFailSendReset(true)

        viewModel.sendPasswordReset("test@test.com")
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `loadUserOrganizations success updates organizations list`() = runTest {
        val membership = OrganizationMembership(
            id = "mem-1",
            organizationId = "org-1",
            organizationName = "Test Org",
            defaultCurrency = "USD",
            userId = "test-user-id",
            role = UserRole.ORG_ADMIN,
            isActive = true
        )
        authRepo.addOrganization(membership)

        viewModel.loadUserOrganizations()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.organizations.size)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `selectOrganization saves to preferences and updates state`() = runTest {
        val membership = OrganizationMembership(
            id = "mem-1",
            organizationId = "org-1",
            organizationName = "Test Org",
            defaultCurrency = "SAR",
            userId = "test-user-id",
            role = UserRole.PROPERTY_MANAGER,
            isActive = true
        )

        viewModel.selectOrganization(membership)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("org-1", state.activeOrganizationId)
        assertEquals("Test Org", state.activeOrganizationName)
        assertEquals(UserRole.PROPERTY_MANAGER, state.activeUserRole)
        assertEquals("SAR", state.activeCurrency)
    }

    @Test
    fun `createOrganization with blank name shows error`() = runTest {
        viewModel.createOrganization("", "USD")
        assertEquals(UiText.Res(R.string.err_org_name), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `createOrganization success updates active org and shows success`() = runTest {
        viewModel.createOrganization("New Org", "EUR")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("new-org-id", state.activeOrganizationId)
        assertEquals("New Org", state.activeOrganizationName)
        assertEquals(UserRole.ORG_ADMIN, state.activeUserRole)
        assertEquals("EUR", state.activeCurrency)
        assertEquals(UiText.Res(R.string.msg_org_created), state.successMessage)
    }

    @Test
    fun `clearActiveOrganization clears active org and reloads orgs`() = runTest {
        val membership = OrganizationMembership(
            id = "mem-1",
            organizationId = "org-1",
            organizationName = "Test Org",
            defaultCurrency = "USD",
            userId = "test-user-id",
            role = UserRole.ORG_ADMIN,
            isActive = true
        )
        authRepo.addOrganization(membership)
        viewModel.selectOrganization(membership)

        viewModel.clearActiveOrganization()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.activeOrganizationId)
        assertNull(state.activeOrganizationName)
        assertNull(state.activeUserRole)
        // Organizations should be reloaded
        assertEquals(1, state.organizations.size)
    }

    @Test
    fun `signOut clears all state`() = runTest {
        val membership = OrganizationMembership(
            id = "mem-1",
            organizationId = "org-1",
            organizationName = "Test Org",
            defaultCurrency = "USD",
            userId = "test-user-id",
            role = UserRole.ORG_ADMIN,
            isActive = true
        )
        authRepo.addOrganization(membership)
        viewModel.selectOrganization(membership)

        viewModel.signOut()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoggedIn)
        assertNull(state.currentUserId)
        assertNull(state.activeOrganizationId)
        assertTrue(state.organizations.isEmpty())
    }

    @Test
    fun `clearMessages clears error and success messages`() = runTest {
        authRepo.setShouldFailSignIn(true)
        viewModel.signIn("test@test.com", "password")
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.clearMessages()

        assertNull(viewModel.uiState.value.errorMessage)
        assertNull(viewModel.uiState.value.successMessage)
    }
}
