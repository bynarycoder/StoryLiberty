package com.bynarycoder.storyliberty.feature.story.data

import android.content.Context
import com.bynarycoder.storyliberty.feature.story.domain.Story
import com.bynarycoder.storyliberty.feature.story.domain.StoryNode
import com.bynarycoder.storyliberty.feature.story.domain.StoryChoice
import com.bynarycoder.storyliberty.feature.story.domain.StoryRepository
import org.json.JSONArray
import org.json.JSONObject

/**
 * Loads [Story] definitions from bundled JSON assets in `assets/stories/`.
 * Uses org.json (built into Android) to avoid an extra serialization dependency.
 */
class AssetStoryRepository(private val context: Context) : StoryRepository {

    fun listStoryIds(): List<String> =
        context.assets.list("stories")?.filter { it.endsWith(".json") } ?: emptyList()

    override fun loadStory(id: String): Story? {
        val json = context.assets.open("stories/$id").bufferedReader().use { it.readText() }
        return parseStory(JSONObject(json))
    }

    override fun loadAll(): List<Story> = listStoryIds().mapNotNull { loadStory(it) }

    private fun parseStory(obj: JSONObject): Story {
        val nodes = mutableListOf<StoryNode>()
        val arr: JSONArray = obj.getJSONArray("nodes")
        for (i in 0 until arr.length()) {
            val n = arr.getJSONObject(i)
            val choices = mutableListOf<StoryChoice>()
            val cArr = n.optJSONArray("choices")
            if (cArr != null) {
                for (j in 0 until cArr.length()) {
                    val c = cArr.getJSONObject(j)
                    choices += StoryChoice(text = c.getString("text"), next = c.getString("next"))
                }
            }
            nodes += StoryNode(
                id = n.getString("id"),
                text = n.getString("text"),
                choices = choices,
                mood = n.optString("mood").ifBlank { null },
            )
        }
        return Story(
            id = obj.getString("id"),
            title = obj.getString("title"),
            author = obj.optString("author", "StoryLiberty"),
            genre = obj.optString("genre", "Fantasy").ifBlank { "Fantasy" },
            description = obj.optString("description", ""),
            coverColor = obj.optString("coverColor", "#6D5DF6"),
            startNode = obj.getString("startNode"),
            nodes = nodes,
        )
    }
}
