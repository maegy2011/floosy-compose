package com.amr.floosy.viewmodel

import com.amr.floosy.domain.model.SalaryPost
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.presentation.viewmodel.SalaryViewModel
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
import org.junit.Test
import app.cash.turbine.test

@OptIn(ExperimentalCoroutinesApi::class)
class SalaryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: SalaryPostRepository
    private lateinit var viewModel: SalaryViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        coEvery { repository.getAll() } returns flowOf(emptyList())
        viewModel = SalaryViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `posts empty initially`() = runTest(testDispatcher) {
        viewModel.posts.test {
            assertEquals(emptyList<SalaryPost>(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `uiState emits`() = runTest(testDispatcher) {
        viewModel.uiState.test {
            val first = awaitItem()
            assertTrue(first is UiState.Loading || first is UiState.Success)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `addOrUpdate inserts when id zero`() = runTest(testDispatcher) {
        val post = SalaryPost(id = 0L, amount = 100.0, dateTime = "2024-01")
        viewModel.addOrUpdate(post)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.insert(post) }
    }

    @Test
    fun `addOrUpdate updates when id nonzero`() = runTest(testDispatcher) {
        val post = SalaryPost(id = 5L, amount = 100.0, dateTime = "2024-01")
        viewModel.addOrUpdate(post)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.update(post) }
    }

    @Test
    fun `deleteById calls repository`() = runTest(testDispatcher) {
        viewModel.deleteById(7L)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.deleteById(7L) }
    }
}