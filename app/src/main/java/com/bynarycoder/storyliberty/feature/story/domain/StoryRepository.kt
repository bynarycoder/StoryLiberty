package com.bynarycoder.storyliberty.feature.story.domain

/** Source of stories; implementations can use assets or another storage mechanism. */
interface StoryRepository {
    fun loadStory(id: String): Story?
    fun loadAll(): List<Story>
}
