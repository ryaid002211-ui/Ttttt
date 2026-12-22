package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountingRulesTest {

    @Test
    fun `verify all lakum and alaykum accounting rules`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)

        val northBase = "يمني قديم"
        val southBase = "يمني جديد"
        val fx = "ريال سعودي"

        StoreRepository.update { st ->
            st.settings.currency = northBase
            st.currencies.clear()
            st.currencies.add(CurrencyItem(northBase, 1.0))
            st.currencies.add(CurrencyItem(fx, 140.0))

            st.cashboxes.clear()
            st.cashboxes.add(Cashbox(1L, "صندوق شمال 1", 0.0, "main"))
            st.cashboxes.add(Cashbox(2L, "صندوق شمال 2", 0.0, "main"))
            st.cashboxes.add(Cashbox(3L, "صندوق جنوب 1", 0.0, "south"))
            st.cash.clear()

            st.customers.clear()
            st.customers.add(Account(10L, "بياع تجربة", "", 0.0, folderId = "1"))
            st.suppliers.clear()
            st.suppliers.add(Account(20L, "مورد تجربة", "", 5000.0, folderId = "1"))
            st.expenseOwners.clear()
            st.expenseOwners.add(Account(30L, "مصروف تجربة", "", 3000.0, folderId = "1"))
            st.rentOwners.clear()
            st.rentOwners.add(Account(40L, "إجار تجربة", "", 2000.0, folderId = "1"))

            st.dayGroups.clear()
            st.dayGroups.add(DayGroup("G1", "مجموعة 1", "2026-01-01", "2026-01-07", mutableListOf("10")))
        }

        // 1a. Seller branch transfer ("تحويل الشراء") -> عليكم (decrease balance)
        StoreRepository.saveSellerTransferInputs(10L, "G1", 0.0, 0.0, 0.0, 0.0, 1500.0)
        val amtCheck = StoreRepository.sellerControlAmount(
            "sales",
            StoreRepository.calcSellerTransfer(StoreRepository.store.value, StoreRepository.store.value.customers.first(), StoreRepository.store.value.dayGroups.first())
        )
        assertEquals(false, amtCheck.isDebit)
        assertEquals("عليكم", amtCheck.note)
        assertNull(StoreRepository.postSellerControl(10L, "sales", "G1"))
        val sellerAfterBranch = StoreRepository.store.value.customers.first { it.id == 10L }
        assertEquals(-1500.0, sellerAfterBranch.balance, 0.001)
        assertEquals(0.0, sellerAfterBranch.transactions.last().debit, 0.001)
        assertEquals(1500.0, sellerAfterBranch.transactions.last().credit, 0.001)

        // 1b. Seller <-> Cashbox remittance (base currency) -> seller لكم (+), cashbox عليكم (-)
        assertNull(
            StoreRepository.saveRemit(
                kind = "customer",
                scope = "main",
                accountId = 10L,
                boxId = 1L,
                date = "2026-01-08",
                sender = "صندوق",
                receiver = "بياع",
                ref = "R1",
                dest = "صنعاء",
                lines = listOf(RemitLineInput(northBase, 1000.0, 1.0))
            )
        )
        val sellerAfterRemit = StoreRepository.store.value.customers.first { it.id == 10L }
        assertEquals(-500.0, sellerAfterRemit.balance, 0.001)
        assertEquals(1000.0, sellerAfterRemit.transactions.last().debit, 0.001)
        assertEquals(0.0, sellerAfterRemit.transactions.last().credit, 0.001)
        assertEquals("sales", sellerAfterRemit.transactions.last().kind)
        assertEquals(-1000.0, StoreRepository.store.value.cash.last().amount, 0.001)

        // 1c. Seller <-> Cashbox remittance (FX overdraft on empty box) -> seller لكم (+), cashbox عليكم (-)
        assertNull(
            StoreRepository.saveRemit(
                kind = "customer",
                scope = "main",
                accountId = 10L,
                boxId = 1L,
                date = "2026-01-09",
                sender = "صندوق",
                receiver = "بياع",
                ref = "R2",
                dest = "صنعاء",
                lines = listOf(RemitLineInput(fx, 10.0, 150.0))
            )
        )
        val sellerAfterFx = StoreRepository.store.value.customers.first { it.id == 10L }
        assertEquals(1000.0, sellerAfterFx.balance, 0.001)
        val lastFxCash = StoreRepository.store.value.cash.last()
        assertEquals(-1500.0, lastFxCash.amount, 0.001)
        assertEquals(-10.0, lastFxCash.units ?: 0.0, 0.001)

        // 2. Supplier remit from cashbox -> supplier عليكم (-), cashbox عليكم (-)
        val cashBeforeSup = StoreRepository.store.value.cash.size
        assertNull(
            StoreRepository.saveRemit("supplier", "main", 20L, 1L, "2026-01-10", "أ", "ب", "R3", "ص", listOf(RemitLineInput(northBase, 1200.0, 1.0)))
        )
        assertEquals(3800.0, StoreRepository.store.value.suppliers.first { it.id == 20L }.balance, 0.001)
        assertEquals(-1200.0, StoreRepository.store.value.cash[cashBeforeSup].amount, 0.001)

        // 3. Expense owner remit from cashbox -> expenseOwner عليكم (-), cashbox عليكم (-)
        val cashBeforeExp = StoreRepository.store.value.cash.size
        assertNull(
            StoreRepository.saveRemit("expense", "main", 30L, 1L, "2026-01-10", "أ", "ب", "R4", "ص", listOf(RemitLineInput(northBase, 700.0, 1.0)))
        )
        assertEquals(2300.0, StoreRepository.store.value.expenseOwners.first { it.id == 30L }.balance, 0.001)
        assertEquals(-700.0, StoreRepository.store.value.cash[cashBeforeExp].amount, 0.001)

        // 4. Rent owner remit from cashbox -> rentOwner عليكم (-), cashbox عليكم (-)
        val cashBeforeRent = StoreRepository.store.value.cash.size
        assertNull(
            StoreRepository.saveRemit("rentOwner", "main", 40L, 1L, "2026-01-10", "أ", "ب", "R5", "ص", listOf(RemitLineInput(northBase, 500.0, 1.0)))
        )
        assertEquals(1500.0, StoreRepository.store.value.rentOwners.first { it.id == 40L }.balance, 0.001)
        assertEquals(-500.0, StoreRepository.store.value.cash[cashBeforeRent].amount, 0.001)

        // 5a. Internal cashbox transfer -> source عليكم (-), destination لكم (+)
        val cashBeforeInternal = StoreRepository.store.value.cash.size
        assertNull(StoreRepository.saveBoxTransfer(1L, 2L, "2026-01-11", listOf(northBase to 400.0)))
        val internalRows = StoreRepository.store.value.cash.drop(cashBeforeInternal)
        assertEquals(-400.0, internalRows.first { it.boxId == 1L }.amount, 0.001)
        assertEquals(400.0, internalRows.first { it.boxId == 2L }.amount, 0.001)

        // 5b. North -> South transfer -> source عليكم (-), destination لكم (+), fee on source عليكم (-)
        val cashBeforeXfer = StoreRepository.store.value.cash.size
        assertNull(
            StoreRepository.saveXfer("ns", 1L, 3L, "2026-01-12", "أ", "ب", "X1", "عدن", 50.0, listOf(RemitLineInput(northBase, 800.0, 2.0)))
        )
        val xferRows = StoreRepository.store.value.cash.drop(cashBeforeXfer)
        assertTrue(xferRows.filter { it.boxId == 1L }.all { it.amount < 0.0 })
        assertEquals(-850.0, xferRows.filter { it.boxId == 1L }.sumOf { it.amount }, 0.001)
        assertEquals(1600.0, xferRows.first { it.boxId == 3L }.amount, 0.001)
    }
}
