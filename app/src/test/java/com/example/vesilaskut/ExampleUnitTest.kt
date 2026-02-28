package com.example.vesilaskut

import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun calculateConsumption_uses_main_meter_minus_others_for_house_a() {
        val previous = MeterReadings(date = "2025-05-31", mainA = 3703.0, b = 2190.0, c = 1053.0, d = 669.0)
        val current = MeterReadings(date = "2025-11-03", mainA = 3884.0, b = 2239.0, c = 1108.0, d = 701.0)

        val result = calculateConsumption(previous, current)

        assertEquals(181.0, result.total, 0.0001)
        assertEquals(45.0, result.a, 0.0001)
        assertEquals(49.0, result.b, 0.0001)
        assertEquals(55.0, result.c, 0.0001)
        assertEquals(32.0, result.d, 0.0001)
    }

    @Test
    fun calculateSettlement_splits_equal_and_consumption_parts_correctly() {
        val previous = MeterReadings(date = "2025-05-31", mainA = 3703.0, b = 2190.0, c = 1053.0, d = 669.0)
        val current = MeterReadings(date = "2025-11-03", mainA = 3884.0, b = 2239.0, c = 1108.0, d = 701.0)

        val result = calculateSettlement(
            previous = previous,
            current = current,
            inputs = SettlementInputs(
                baseWater = 19.88,
                baseWasteWater = 21.54,
                adjustmentWater = 293.03,
                estimatedBilledWater = 239.60,
                adjustmentWasteWater = 699.64,
                estimatedBilledWasteWater = 572.08,
                estimateWater = 106.85,
                estimateWasteWater = 255.12
            )
        )

        assertEquals(181.0, result.consumption.total, 0.0001)
        assertEquals(-408.29, result.equalShareTotal, 0.01)
        assertEquals(-102.0725, result.equalPerHouse, 0.0001)
        assertEquals(992.67, result.consumptionShareTotal, 0.01)
        assertEquals(584.38, result.invoiceTotal, 0.01)
        assertEquals(144.72, result.houseA, 0.01)
        assertEquals(166.66, result.houseB, 0.01)
        assertEquals(199.57, result.houseC, 0.01)
        assertEquals(73.43, result.houseD, 0.01)
    }
}
