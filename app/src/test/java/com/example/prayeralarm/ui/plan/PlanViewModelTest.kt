package com.example.prayeralarm.ui.plan

import com.example.prayeralarm.data.local.FakePlanDao
import com.example.prayeralarm.data.local.entity.GoalEntity
import com.example.prayeralarm.data.local.entity.RepeatDays
import com.example.prayeralarm.data.local.entity.TaskEntity
import com.example.prayeralarm.data.local.entity.TopicEntity
import com.example.prayeralarm.data.local.entity.TopicIcon
import com.example.prayeralarm.domain.model.PrayerType
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlanViewModelTest {
    private val dao = FakePlanDao()
    private val dispatcher = UnconfinedTestDispatcher()
    private val scope = CoroutineScope(dispatcher)
    private lateinit var viewModel: PlanViewModel

    private val today = LocalDate.of(2026, 12, 24)
    private val tomorrow = today.plusDays(1)
    private val state get() = viewModel.uiState.value
    private fun after(prayer: PrayerType, day: LocalDate = today) = state.itemsAfter(prayer, day)

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = PlanViewModel(dao)
        scope.launch { viewModel.uiState.collect {} }
        viewModel.save(TopicEntity(name = "English", icon = TopicIcon.LANGUAGE))
    }

    @After fun tearDown() {
        scope.cancel()
        Dispatchers.resetMain()
    }

    private fun addGoal(progress: Int = 0, target: Int = 3, nextStep: String = "", days: Int = RepeatDays.EVERY_DAY) = viewModel.save(
        GoalEntity(
            topicId = state.topics.first().id, title = "Finish the course", nextStep = nextStep,
            progress = progress, target = target, prayer = PrayerType.ISHA, days = days
        )
    )

    @Test
    fun `an open task stays until it is done and is gone the next day`() {
        viewModel.save(TaskEntity(title = "Call the bank", prayer = PrayerType.DHUHR))
        assertEquals(listOf("Call the bank"), after(PrayerType.DHUHR, tomorrow).map { it.title })
        assertTrue(after(PrayerType.ASR).isEmpty())

        viewModel.toggle(after(PrayerType.DHUHR).single(), today)
        assertTrue(after(PrayerType.DHUHR).single().isDone)
        assertTrue(after(PrayerType.DHUHR, tomorrow).isEmpty())
    }

    @Test
    fun `a daily task comes back open every day`() {
        viewModel.save(TaskEntity(title = "Brush teeth", prayer = PrayerType.FAJR, isBefore = true, days = RepeatDays.EVERY_DAY))
        assertTrue(after(PrayerType.FAJR).isEmpty())
        viewModel.toggle(state.itemsBefore(PrayerType.FAJR, today).single(), today)
        assertTrue(state.itemsBefore(PrayerType.FAJR, today).single().isDone)

        assertFalse(state.itemsBefore(PrayerType.FAJR, tomorrow).single().isDone)
        viewModel.toggle(state.itemsBefore(PrayerType.FAJR, tomorrow).single(), tomorrow)
        assertTrue(state.itemsBefore(PrayerType.FAJR, tomorrow).single().isDone)
    }

    @Test
    fun `a weekly goal shows up only on its weekdays`() {
        // 2026-12-24 is a Thursday.
        val days = RepeatDays.of(DayOfWeek.THURSDAY) or RepeatDays.of(DayOfWeek.SUNDAY)
        addGoal(days = days)
        val shown = (0L..7L).filter { after(PrayerType.ISHA, today.plusDays(it)).isNotEmpty() }
        assertEquals(listOf(0L, 3L, 7L), shown)
    }

    @Test
    fun `habits come first, then goals, then one-off tasks`() {
        viewModel.save(TaskEntity(title = "Call the bank", prayer = PrayerType.ISHA))
        addGoal()
        viewModel.save(TaskEntity(title = "Read", prayer = PrayerType.ISHA, days = RepeatDays.EVERY_DAY))
        assertEquals(listOf("Read", "Finish the course", "Call the bank"), after(PrayerType.ISHA).map { it.title })
    }

    @Test
    fun `a goal step adds progress once a day and comes back the next day`() {
        addGoal()
        viewModel.toggle(after(PrayerType.ISHA).single(), today)
        assertEquals(1, state.goals.single().progress)
        assertTrue(after(PrayerType.ISHA).single().isDone)

        assertFalse(after(PrayerType.ISHA, tomorrow).single().isDone)
        viewModel.toggle(after(PrayerType.ISHA, tomorrow).single(), tomorrow)
        assertEquals(2, state.goals.single().progress)
    }

    @Test
    fun `taking a tick back takes the progress back`() {
        addGoal(progress = 1)
        repeat(2) { viewModel.toggle(after(PrayerType.ISHA).single(), today) }
        assertEquals(1, state.goals.single().progress)
        assertFalse(after(PrayerType.ISHA).single().isDone)
    }

    @Test
    fun `a reached goal can be undone today and leaves the day tomorrow`() {
        addGoal(progress = 2)
        viewModel.toggle(after(PrayerType.ISHA).single(), today)
        assertTrue(state.goals.single().isReached)
        assertEquals(1, after(PrayerType.ISHA).size)
        assertTrue(after(PrayerType.ISHA, tomorrow).isEmpty())
    }

    @Test
    fun `a step shows its topic icon and falls back to the goal title`() {
        addGoal()
        addGoal(nextStep = "Lesson 7")
        val steps = after(PrayerType.ISHA)
        assertEquals(listOf("Finish the course", "Lesson 7"), steps.map { it.title })
        assertEquals(TopicIcon.LANGUAGE, (steps.first() as DayItem.Step).icon)
    }

    @Test
    fun `topic progress is the average of its goals`() {
        val topic = state.topics.single()
        assertEquals(0f, state.shareOf(topic), 0f)
        addGoal(progress = 1, target = 4)
        addGoal(progress = 3, target = 4)
        assertEquals(0.5f, state.shareOf(topic), 0.001f)
    }

    @Test
    fun `a new topic opens and deleting it removes its goals`() {
        val english = state.topics.single()
        assertEquals(english, state.openTopic)
        viewModel.save(TopicEntity(name = "Life", icon = TopicIcon.HEART))
        assertEquals("Life", state.openTopic?.name)

        viewModel.openTopic(english)
        addGoal()
        viewModel.delete(english)
        assertTrue(state.goals.isEmpty())
        assertEquals("Life", state.openTopic?.name)

        viewModel.delete(state.topics.single())
        assertNull(state.openTopic)
    }
}
