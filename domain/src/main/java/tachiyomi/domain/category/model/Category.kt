package tachiyomi.domain.category.model

import java.io.Serializable

data class Category(
    val id: Long,
    val name: String,
    val order: Long,
    val flags: Long,
) : Serializable {

    val isSystemCategory: Boolean = id == UNCATEGORIZED_ID

    /** The single group holding the whole library while the category filter is on. */
    val isUngrouped: Boolean = id == UNGROUPED_ID

    companion object {
        const val UNCATEGORIZED_ID = 0L
        const val UNGROUPED_ID = -1L
    }
}
