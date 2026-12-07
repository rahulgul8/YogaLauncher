package `in`.tuwi.yogaphone.story

import org.json.JSONException
import org.json.JSONObject

data class Chapter(val title: String, val lines: List<String>)
data class Story(val title: String, val chapters: List<Chapter>)

object StoryParser {
    /** Throws IllegalArgumentException when there are no chapters or a chapter has no lines. */
    fun parse(json: String): Story {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw IllegalArgumentException("Story is not valid JSON: ${e.message}", e)
        }
        val title = root.optString("title", "")
        val array = root.optJSONArray("chapters")
            ?: throw IllegalArgumentException("Story has no chapters")
        if (array.length() == 0) throw IllegalArgumentException("Story has no chapters")
        val chapters = ArrayList<Chapter>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
                ?: throw IllegalArgumentException("Chapter $i is not an object")
            val linesArray = obj.optJSONArray("lines")
                ?: throw IllegalArgumentException("Chapter $i has no lines")
            if (linesArray.length() == 0) throw IllegalArgumentException("Chapter $i has no lines")
            val lines = ArrayList<String>(linesArray.length())
            for (j in 0 until linesArray.length()) lines.add(linesArray.optString(j))
            chapters.add(Chapter(obj.optString("title", ""), lines))
        }
        return Story(title, chapters)
    }
}
