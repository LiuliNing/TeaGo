package com.teago

import com.teago.domain.TeaCostCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TeaCostCalculatorTest {

    @Test
    fun `calculates price per gram and price per 5g brew`() {
        val res = TeaCostCalculator.calculate(165.0, 100.0)
        assertNotNull(res)
        assertEquals(1.65, res!!.pricePerGram, 0.0001)
        assertEquals(8.25, res.pricePerBrew, 0.0001)
    }

    @Test
    fun `returns null safely for zero negative or null weights`() {
        assertNull(TeaCostCalculator.calculate(165.0, 0.0))
        assertNull(TeaCostCalculator.calculate(165.0, -10.0))
        assertNull(TeaCostCalculator.calculate(null, 100.0))
        assertNull(TeaCostCalculator.calculate(-5.0, 100.0))
    }
}
