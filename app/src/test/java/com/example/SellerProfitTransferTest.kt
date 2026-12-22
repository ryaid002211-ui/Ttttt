package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SellerProfitTransferTest {

    @Test
    fun paySellerProfitToSales_recordsSalesCreditAndP2DebitWithZeroNet() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoreRepository.init(context)
        StoreRepository.update { st ->
            st.customers.clear()
            st.customers.add(Account(id = 9001L, name = "بياع تجريبي", phone = "", balance = 5000.0, folderId = "f1"))
        }

        val err = StoreRepository.paySellerProfitToSales(
            customerId = 9001L,
            amount = 1500.0,
            note = "دفعة أرباح",
            date = "2026-12-22"
        )
        assertNull(err)

        val updated = StoreRepository.store.value.customers.first { it.id == 9001L }
        assertEquals(5000.0, updated.balance, 0.001)

        val salesTxn = updated.transactions.first { it.kind == "sales" }
        assertEquals(1500.0, salesTxn.debit, 0.001)
        assertEquals(0.0, salesTxn.credit, 0.001)

        val p2Txn = updated.transactions.first { it.kind == "p2" }
        assertEquals(0.0, p2Txn.debit, 0.001)
        assertEquals(1500.0, p2Txn.credit, 0.001)
    }
}
