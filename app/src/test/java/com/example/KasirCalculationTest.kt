package com.example

import com.example.data.model.CartItem
import com.example.data.model.CustomerSelection
import com.example.data.model.PaymentMethod
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceUnit
import com.example.ui.viewmodel.CartState
import com.example.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KasirCalculationTest {

    @Test
    fun unifiedCart_kiloanAndSatuan_computesExactSubtotalAndDpBalance() {
        val items = listOf(
            CartItem(
                cartKey = "1",
                serviceId = "srv_cuci_setrika",
                serviceName = "Cuci Setrika",
                category = ServiceCategory.KILOAN,
                unit = ServiceUnit.KG,
                unitPrice = 7000L,
                quantity = 3.5
            ),
            CartItem(
                cartKey = "2",
                serviceId = "srv_setrika_saja",
                serviceName = "Setrika Saja",
                category = ServiceCategory.KILOAN,
                unit = ServiceUnit.KG,
                unitPrice = 5000L,
                quantity = 2.0
            ),
            CartItem(
                cartKey = "3",
                serviceId = "srv_satuan_kemeja",
                serviceName = "Kemeja",
                category = ServiceCategory.SATUAN,
                unit = ServiceUnit.PCS,
                unitPrice = 8000L,
                quantity = 2.0
            ),
            CartItem(
                cartKey = "4",
                serviceId = "srv_satuan_bedcover",
                serviceName = "Bed Cover",
                category = ServiceCategory.SATUAN,
                unit = ServiceUnit.PCS,
                unitPrice = 25000L,
                quantity = 1.0
            )
        )

        assertEquals(24_500L, items[0].subtotal)
        assertEquals(10_000L, items[1].subtotal)
        assertEquals(16_000L, items[2].subtotal)
        assertEquals(25_000L, items[3].subtotal)

        val cart = CartState(
            items = items,
            customer = CustomerSelection(name = "Ahmad", member = false),
            paymentMethod = PaymentMethod.TUNAI,
            dpMode = true,
            paidAmountInput = 40_000L,
            paidEditedManually = true
        )

        assertEquals(75_500L, cart.subtotal)
        assertEquals(75_500L, cart.totalAmount)
        assertEquals(35_500L, cart.remainingAmount)
        assertEquals(0L, cart.changeAmount)
        assertTrue(cart.canSubmit)
    }

    @Test
    fun memberDiscountAndCashChange_computesCorrectly() {
        val items = listOf(
            CartItem(
                cartKey = "1",
                serviceId = "srv_cuci_setrika",
                serviceName = "Cuci Setrika",
                category = ServiceCategory.KILOAN,
                unit = ServiceUnit.KG,
                unitPrice = 7000L,
                quantity = 10.0
            )
        )
        val cart = CartState(
            items = items,
            customer = CustomerSelection(name = "Siti", member = true, memberDiscountPercent = 10L),
            extraFee = 3000L,
            paymentMethod = PaymentMethod.TUNAI,
            dpMode = false,
            paidAmountInput = 70_000L,
            paidEditedManually = true
        )

        assertEquals(70_000L, cart.subtotal)
        assertEquals(7_000L, cart.memberDiscountAmount)
        assertEquals(66_000L, cart.totalAmount)
        assertEquals(4_000L, cart.changeAmount)
        assertTrue(cart.canSubmit)
    }

    @Test
    fun weightParsingAndFormatting_handlesCommaAndDecimal() {
        assertEquals(3.5, FormatUtils.parseWeightInput("3,5") ?: 0.0, 0.001)
        assertEquals("3,5 kg", FormatUtils.formatQuantity(3.5, ServiceUnit.KG))
        assertEquals("2 pcs", FormatUtils.formatQuantity(2.0, ServiceUnit.PCS))
    }
}
