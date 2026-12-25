package com.bynarycoder.storyliberty.feature

import com.bynarycoder.storyliberty.feature.sensing.domain.SignalQuality
import com.bynarycoder.storyliberty.feature.sensing.domain.signalQuality
import com.bynarycoder.storyliberty.feature.reader.domain.isFreshSignal
import com.bynarycoder.storyliberty.feature.reader.domain.lightTrailFor
import com.bynarycoder.storyliberty.feature.reader.domain.LanternAppearance
import com.bynarycoder.storyliberty.feature.reader.domain.lanternAppearance
import com.bynarycoder.storyliberty.feature.story.domain.Story
import com.bynarycoder.storyliberty.feature.story.domain.StoryChoice
import com.bynarycoder.storyliberty.feature.story.domain.StoryEngine
import com.bynarycoder.storyliberty.feature.story.domain.StoryNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanternAndStoryTest {
    @Test fun lanternUsesExpressionOnlyWhenEnabled() {
        assertEquals(LanternAppearance.OFF, lanternAppearance("Happy", false))
        assertEquals(LanternAppearance.WAITING, lanternAppearance(null, true))
        assertEquals(LanternAppearance.HAPPY, lanternAppearance("Happy", true))
        assertEquals(LanternAppearance.NEUTRAL, lanternAppearance("Neutral", true))
        assertEquals(LanternAppearance.SAD, lanternAppearance("Sad", true))
        assertEquals(LanternAppearance.OTHER, lanternAppearance("unknown", true))
    }
    @Test fun freshSignalAndOptionalRoutes() {
        assertTrue(isFreshSignal(true, 1000L, 10_999L))
        assertFalse(isFreshSignal(true, 1000L, 11_001L))
        assertFalse(isFreshSignal(false, 1000L, 2000L))
        assertFalse(isFreshSignal(true, null, 2000L))
        assertEquals(null, lightTrailFor(null))
        assertEquals("The scattered stars", lightTrailFor("Happy")?.title)
        assertEquals("The hidden map", lightTrailFor("Neutral")?.title)
        assertEquals("The quiet garden", lightTrailFor("Sad")?.title)
        assertEquals("The red thread", lightTrailFor("Angry")?.title)
        assertEquals("The sea bird's message", lightTrailFor("Happy", "Adventure")?.title)
        assertEquals("The quiet shelf", lightTrailFor("Sad", "Mystery")?.title)
        assertEquals(null, lightTrailFor(null, "Adventure"))
    }
    @Test fun signalQualityNeverInventsFreshReadings() {
        assertEquals(SignalQuality.WAITING, signalQuality(null, false, 1000, 15000))
        assertEquals(SignalQuality.ESTIMATE, signalQuality(1000, false, 2000, 15000))
        assertEquals(SignalQuality.SDK_STABLE, signalQuality(1000, true, 2000, 15000))
        assertEquals(SignalQuality.STALE, signalQuality(1000, true, 16001, 15000))
        assertEquals(SignalQuality.ESTIMATE, signalQuality(2000, false, 1900, 15000))
    }
    @Test fun storyChoiceBackAndRestart() {
        val story = Story(id = "test", title = "Test", startNode = "start", nodes = listOf(
            StoryNode(id = "start", text = "Start", choices = listOf(StoryChoice("Go", "end"))),
            StoryNode(id = "end", text = "End"),
        ))
        val engine = StoryEngine(story)
        engine.choose("missing")
        assertEquals("start", engine.currentNodeId)
        engine.choose("end")
        assertTrue(engine.isAtEnd)
        assertTrue(engine.goBack())
        assertFalse(engine.isAtEnd)
        engine.choose("end")
        engine.restart()
        assertEquals("start", engine.currentNodeId)
    }
}
