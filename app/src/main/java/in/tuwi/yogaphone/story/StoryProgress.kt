package `in`.tuwi.yogaphone.story

/** chapter is a 0-based index; revealed = lines of that chapter shown so far; date = ISO local date of the last change. */
data class StoryProgress(val chapter: Int = 0, val revealed: Int = 0, val date: String = "")

object StoryRules {
    /** Roll to today's chapter: if date differs from today and revealed > 0, move to chapter + 1 (but never past the last chapter) with revealed 0; if date differs and revealed == 0, stay on the same chapter with revealed 0. Always sets date = today. */
    fun rollTo(progress: StoryProgress, story: Story, today: String): StoryProgress {
        if (story.chapters.isEmpty()) return progress.copy(date = today)
        if (progress.date == today) return progress.copy(date = today)
        val last = story.chapters.lastIndex
        if (progress.revealed > 0) return StoryProgress((progress.chapter + 1).coerceAtMost(last), 0, today)
        return StoryProgress(progress.chapter, 0, today)
    }

    /** After rollTo: reveal one more line of today's chapter. Returns the new progress and the revealed line, or the same progress and null when every line of today's chapter is already revealed. */
    fun revealNext(progress: StoryProgress, story: Story, today: String): Pair<StoryProgress, String?> {
        val rolled = rollTo(progress, story, today)
        if (story.chapters.isEmpty()) return rolled to null
        if (rolled.chapter !in story.chapters.indices) return rolled to null
        val chapter = story.chapters[rolled.chapter]
        if (rolled.revealed >= chapter.lines.size) return rolled to null
        return rolled.copy(revealed = rolled.revealed + 1) to chapter.lines[rolled.revealed]
    }

    /** True when the last chapter is fully revealed. */
    fun finished(progress: StoryProgress, story: Story): Boolean {
        val chapters = story.chapters
        if (chapters.isEmpty()) return false
        val last = chapters.last()
        return progress.chapter == chapters.lastIndex && progress.revealed >= last.lines.size
    }
}
