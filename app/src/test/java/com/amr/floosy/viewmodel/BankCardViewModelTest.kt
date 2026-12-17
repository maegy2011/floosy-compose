package com.amr.floosy.viewmodel

import com.amr.floosy.data.repository.BankCardRepositoryImpl
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.presentation.viewmodel.BankCardViewModel
import com.amr.floosy.presentation.viewmodel.UiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import app.cash.turbine.test
import kotlinx.coroutines.test.TestDispatcher

@OptIn(ExperimentalCoroutinesApi::class)
class BankCardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: BankCardRepository
    private lateinit var movementRepository: BankMovementRepository
    private lateinit var viewModel: BankCardViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        movementRepository = mockk(relaxed = true)
        coEvery { repository.getAll() } returns flowOf(emptyList())
        viewModel = BankCardViewModel(repository, movementRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `load emits empty list initially`() = runTest(testDispatcher) {
        viewModel.cards.test {
            assertEquals(emptyList<BankCard>(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `load uiState emits success`() = runTest(testDispatcher) {
        viewModel.uiState.test {
            // Loading then Success
            val first = awaitItem()
            assertTrue(first is UiState.Loading || first is UiState.Success)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `add calls repository insert`() = runTest(testDispatcher) {
        val card = BankCard(id = "1", name = "Test")
        viewModel.add(card)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.insert(card) }
    }

    @Test
    fun `delete calls repository delete`() = runTest(testDispatcher) {
        val card = BankCard(id = "1", name = "Test")
        viewModel.delete(card)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.delete(card) }
    }

    @Test
    fun `deleteById calls repository deleteById`() = runTest(testDispatcher) {
        coEvery { repository.getById("1") } returns null
        viewModel.deleteById("1")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.deleteById("1") }
    }
}