package com.bynarycoder.storyliberty.feature.story.domain

/**
 * A branching interactive story, loaded from a JSON asset.
 *
 * Each [StoryNode] is a page of text with zero or more [StoryChoice]s.
 * A node with no choices is an ending.
 */
data class Story(
    val id: String,
    val title: String,
    val author: String = "StoryLiberty",
    val genre: String = "Fantasy",
    val description: String = "",
    val coverColor: String = "#6D5DF6",
    val startNode: String,
    val nodes: List<StoryNode>,
) {
    fun node(id: String): StoryNode? = nodes.firstOrNull { it.id == id }
}

data class StoryNode(
    val id: String,
    val text: String,
    val choices: List<StoryChoice> = emptyList(),
    /** Optional mood tag used by the adaptive engine (e.g. "tense", "calm"). */
    val mood: String? = null,
)

data class StoryChoice(
    val text: String,
    val next: String,
)
