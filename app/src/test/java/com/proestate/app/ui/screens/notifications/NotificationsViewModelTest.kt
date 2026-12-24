package com.proestate.app.ui.screens.notifications

import com.proestate.app.domain.model.AppNotification
import com.proestate.app.test.FakeOperationsRepository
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
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setupDispatchers() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDownDispatchers() {
        Dispatchers.resetMain()
    }

    private lateinit var operationsRepo: FakeOperationsRepository
    private lateinit var viewModel: NotificationsViewModel

    @Before
    fun setup() {
        operationsRepo = FakeOperationsRepository()
        viewModel = NotificationsViewModel(operationsRepo)
    }

    @Test
    fun `initial state has correct defaults`() = runTest {
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.notifications.isEmpty())
        assertNull(state.errorMessage)
    }

    @Test
    fun `loadNotifications success updates notifications`() = runTest {
        val notification = AppNotification(
            id = "notif-1",
            organizationId = "org-1",
            userId = "user-1",
            title = "Payment Due",
            body = "Installment due tomorrow",
            notificationType = "DUE_INSTALLMENT",
            referenceId = "inst-1",
            dedupKey = "due-inst-1",
            isRead = false,
            createdAt = Instant.now()
        )
        operationsRepo.addNotification(notification)

        viewModel.loadNotifications("org-1")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.notifications.size)
        assertEquals("Payment Due", state.notifications[0].title)
        assertNull(state.errorMessage)
    }

    @Test
    fun `loadNotifications failure shows error`() = runTest {
        operationsRepo.setShouldFail(true, "DB error")

        viewModel.loadNotifications("org-1")
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `markAsRead updates notification`() = runTest {
        val notification = AppNotification(
            id = "notif-1",
            organizationId = "org-1",
            userId = "user-1",
            title = "Payment Due",
            body = "Installment due tomorrow",
            notificationType = "DUE_INSTALLMENT",
            referenceId = "inst-1",
            dedupKey = "due-inst-1",
            isRead = false,
            createdAt = Instant.now()
        )
        operationsRepo.addNotification(notification)

        viewModel.loadNotifications("org-1")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.notifications[0].isRead)

        viewModel.markAsRead("notif-1")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notifications[0].isRead)
    }

    @Test
    fun `clearError clears error message`() = runTest {
        operationsRepo.setShouldFail(true, "Error")
        viewModel.loadNotifications("org-1")
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.clearError()

        assertNull(viewModel.uiState.value.errorMessage)
    }
}
