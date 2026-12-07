package `in`.tuwi.yogaphone.story

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryProgressTest {
    private val day1 = "2026-12-07"
    private val day2 = "2026-12-08"
    private val day3 = "2026-12-09"

    private val json = """
        {
          "title": "Tiny Story",
          "chapters": [
            {"title": "1. First", "lines": ["line 1", "line 2"]},
            {"title": "2. Second", "lines": ["line 3", "line 4"]},
            {"title": "3. Third", "lines": ["line 5", "line 6"]}
          ]
        }
    """.trimIndent()

    private val story = StoryParser.parse(json)

    @Test fun parsesTitleChaptersAndLines() {
        assertEquals("Tiny Story", story.title)
        assertEquals(3, story.chapters.size)
        assertEquals("1. First", story.chapters[0].title)
        assertEquals(listOf("line 1", "line 2"), story.chapters[0].lines)
        assertEquals(listOf("line 3", "line 4"), story.chapters[1].lines)
        assertEquals(listOf("line 5", "line 6"), story.chapters[2].lines)
    }

    @Test fun rejectsStoryWithoutChapters() {
        assertThrows(IllegalArgumentException::class.java) {
            StoryParser.parse("""{"title":"x","chapters":[]}""")
        }
    }

    @Test fun rejectsChapterWithoutLines() {
        assertThrows(IllegalArgumentException::class.java) {
            StoryParser.parse("""{"title":"x","chapters":[{"title":"1","lines":[]}]}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            StoryParser.parse("""{"title":"x","chapters":[{"title":"1"}]}""")
        }
    }

    @Test fun rejectsBrokenJson() {
        assertThrows(IllegalArgumentException::class.java) { StoryParser.parse("not json") }
    }

    @Test fun revealingThreeTimesOnOneDayGivesTwoLinesThenNothing() {
        val start = StoryProgress(chapter = 0, revealed = 0, date = day1)
        val (afterFirst, first) = StoryRules.revealNext(start, story, day1)
        assertEquals("line 1", first)
        assertEquals(1, afterFirst.revealed)
        assertEquals(0, afterFirst.chapter)
        assertEquals(day1, afterFirst.date)

        val (afterSecond, second) = StoryRules.revealNext(afterFirst, story, day1)
        assertEquals("line 2", second)
        assertEquals(2, afterSecond.revealed)
        assertEquals(0, afterSecond.chapter)

        val (afterThird, third) = StoryRules.revealNext(afterSecond, story, day1)
        assertNull(third)
        assertEquals(afterSecond, afterThird)
    }

    @Test fun nextDayMovesToTheSecondChapter() {
        val read = StoryProgress(chapter = 0, revealed = 2, date = day1)
        val rolled = StoryRules.rollTo(read, story, day2)
        assertEquals(1, rolled.chapter)
        assertEquals("2. Second", story.chapters[rolled.chapter].title)
        assertEquals(0, rolled.revealed)
        assertEquals(day2, rolled.date)

        val (afterReveal, line) = StoryRules.revealNext(rolled, story, day2)
        assertEquals("line 3", line)
        assertEquals(1, afterReveal.chapter)
        assertEquals(1, afterReveal.revealed)
    }

    @Test fun aDayWithNothingRevealedDoesNotAdvance() {
        val idle = StoryProgress(chapter = 0, revealed = 0, date = day1)
        val rolled = StoryRules.rollTo(idle, story, day2)
        assertEquals(0, rolled.chapter)
        assertEquals(0, rolled.revealed)
        assertEquals(day2, rolled.date)

        // Still nothing read, so the chapter stays put on the following day too.
        val again = StoryRules.rollTo(rolled, story, day3)
        assertEquals(0, again.chapter)
        assertEquals(0, again.revealed)
        assertEquals(day3, again.date)
    }

    @Test fun neverMovesPastTheLastChapter() {
        val last = StoryProgress(chapter = 2, revealed = 2, date = day1)
        val rolled = StoryRules.rollTo(last, story, day2)
        assertEquals(2, rolled.chapter)
        assertEquals(0, rolled.revealed)
        assertEquals(day2, rolled.date)

        val later = StoryRules.rollTo(rolled, story, day3)
        assertEquals(2, later.chapter)
        assertEquals(0, later.revealed)
    }

    @Test fun finishedOnlyAtTheEnd() {
        assertFalse(StoryRules.finished(StoryProgress(0, 0, day1), story))
        assertFalse(StoryRules.finished(StoryProgress(0, 2, day1), story))
        assertFalse(StoryRules.finished(StoryProgress(1, 2, day1), story))
        assertFalse(StoryRules.finished(StoryProgress(2, 1, day1), story))
        assertTrue(StoryRules.finished(StoryProgress(2, 2, day1), story))
    }

    @Test fun revealNextAlwaysWorksOnTodaysChapter() {
        // A stale progress from yesterday is rolled first, so the new day starts on the next chapter.
        val stale = StoryProgress(chapter = 0, revealed = 1, date = day1)
        val (afterReveal, line) = StoryRules.revealNext(stale, story, day2)
        assertEquals("line 3", line)
        assertEquals(1, afterReveal.chapter)
        assertEquals(1, afterReveal.revealed)
        assertEquals(day2, afterReveal.date)
    }
}
