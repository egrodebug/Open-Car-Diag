package com.opencardiag.data

import kotlinx.coroutines.flow.Flow

/**
 * The user's dashboard: tile order and hidden tiles, by PID key.
 *
 * [order] may be partial or contain keys this car doesn't support; [arrange] fills in the rest in default order.
 */
data class DashboardLayout(
    val order: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
) {
    /** Every key in [available], in the user's order, with keys the user never moved in their default order. */
    fun arrange(available: List<String>): List<String> =
        order.filter { it in available }.distinct() + available.filterNot { it in order }

    fun visible(available: List<String>): List<String> = arrange(available).filterNot { it in hidden }

    fun toggle(key: String): DashboardLayout = copy(hidden = if (key in hidden) hidden - key else hidden + key)

    /** Moves [key] one place towards the start ([up]) or end of the arranged [available] list. */
    fun move(
        key: String,
        up: Boolean,
        available: List<String>,
    ): DashboardLayout {
        val arranged = arrange(available).toMutableList()
        val from = arranged.indexOf(key)
        val to = if (up) from - 1 else from + 1
        if (from < 0 || to !in arranged.indices) return this
        arranged.add(to, arranged.removeAt(from))
        // Keep the remembered position of keys this car doesn't support, for the next car.
        return copy(order = arranged + order.filterNot { it in available })
    }
}

/** Persists the [DashboardLayout]. */
interface DashboardSettings {
    val layout: Flow<DashboardLayout>

    suspend fun save(layout: DashboardLayout)
}
