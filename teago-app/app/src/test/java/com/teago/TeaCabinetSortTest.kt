package com.teago

import com.teago.domain.RepurchaseIntent
import com.teago.domain.TeaCategory
import com.teago.domain.TeaItem
import com.teago.domain.TeaStatus
import com.teago.ui.cabinet.TeaCabinetSort
import com.teago.ui.cabinet.TeaCabinetViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class TeaCabinetSortTest {

    private fun tea(
        id: String,
        category: TeaCategory,
        status: TeaStatus,
        intent: RepurchaseIntent = RepurchaseIntent.UNDECIDED,
        gbScore: Double? = null,
        updatedAt: String = "2027-01-01T10:00:00Z",
    ) = TeaItem(
        teaId = id,
        name = id,
        category = category,
        status = status,
        repurchaseIntent = intent,
        latestGbScore = gbScore,
        createdAt = updatedAt,
        updatedAt = updatedAt,
    )

    @Test
    fun `smart sort puts drinking first then aging then wishlist then finished`() {
        val input = listOf(
            tea("finished_newer", TeaCategory.GREEN, TeaStatus.FINISHED, updatedAt = "2027-01-01T15:00:00Z"),
            tea("wishlist", TeaCategory.WHITE, TeaStatus.WISHLIST, updatedAt = "2027-01-01T14:00:00Z"),
            tea("aging", TeaCategory.PUERH, TeaStatus.AGING, updatedAt = "2027-01-01T13:00:00Z"),
            tea("drinking_older", TeaCategory.OOLONG, TeaStatus.DRINKING, updatedAt = "2027-01-01T11:00:00Z"),
            tea("drinking_newer", TeaCategory.BLACK, TeaStatus.DRINKING, updatedAt = "2027-01-01T12:00:00Z"),
        )
        val sorted = TeaCabinetViewModel.sortTeas(input, TeaCabinetSort.SMART)
        assertEquals(
            listOf("drinking_newer", "drinking_older", "aging", "wishlist", "finished_newer"),
            sorted.map { it.teaId },
        )
    }

    @Test
    fun `category sort groups by category enum order then preference then gb score`() {
        val input = listOf(
            tea("puerh_daily", TeaCategory.PUERH, TeaStatus.AGING, RepurchaseIntent.DAILY, 88.0),
            tea("green_avoid", TeaCategory.GREEN, TeaStatus.FINISHED, RepurchaseIntent.AVOID, 75.0),
            tea("green_must", TeaCategory.GREEN, TeaStatus.DRINKING, RepurchaseIntent.MUST_BUY, 90.0),
            tea("oolong_neutral", TeaCategory.OOLONG, TeaStatus.DRINKING, RepurchaseIntent.NEUTRAL, 86.0),
            tea("puerh_must", TeaCategory.PUERH, TeaStatus.DRINKING, RepurchaseIntent.MUST_BUY, 91.0),
        )
        val sorted = TeaCabinetViewModel.sortTeas(input, TeaCabinetSort.CATEGORY)
        assertEquals(
            listOf("green_must", "green_avoid", "oolong_neutral", "puerh_must", "puerh_daily"),
            sorted.map { it.teaId },
        )
    }
}
