package com.bynarycoder.storyliberty.feature.story.domain

import com.bynarycoder.storyliberty.feature.story.domain.Story
import com.bynarycoder.storyliberty.feature.story.domain.StoryNode

/**
 * Walks a branching [Story] one node at a time, keeping a history so the
 * reader can go back. Pure logic — no Android dependencies.
 */
class StoryEngine(private val story: Story) {

    private val _history = ArrayDeque<String>()
    val history: List<String> get() = _history.toList()

    var currentNodeId: String = story.startNode
        private set

    val currentNode: StoryNode? get() = story.node(currentNodeId)

    val isAtEnd: Boolean get() = currentNode?.choices?.isEmpty() == true

    fun choose(nextNodeId: String) {
        if (story.node(nextNodeId) == null) return
        _history.addLast(currentNodeId)
        currentNodeId = nextNodeId
    }

    fun goBack(): Boolean {
        val previous = _history.removeLastOrNull() ?: return false
        currentNodeId = previous
        return true
    }

    fun restart() {
        _history.clear()
        currentNodeId = story.startNode
    }
}
