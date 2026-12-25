package com.nomoney.android.notifications

import com.nomoney.android.share.SharedReceiptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BankNotificationParserTest {
    @Test
    fun `market price alerts do not create transaction suggestions`() {
        listOf(
            "BTC precio actual 44.000 usd",
            "Binance alerta de precio: BTC alcanzó 44.000 USD",
            "Cotización BTC: 44.000 USD",
            "BTC price alert: current price 44,000 USD",
            "ETH market price 3,000 USD",
            "BTC price has reached 44,000 USD",
        ).forEach { assertNull(it, BankNotificationParser.parse(it)) }
    }

    @Test
    fun `transaction notifications remain eligible`() {
        listOf(
            "Binance recibiste 25 USDT",
            "Mercantil transferencia Bs 125,50",
            "Binance payment received USD 25.00",
            "Binance USD 25.00",
        ).forEach {
            assertNotNull(it, BankNotificationParser.parse(it))
            assertEquals(SharedReceiptParser.parse(it), BankNotificationParser.parse(it))
        }
    }

    @Test
    fun `mixed alerts with ambiguous amounts do not suggest the market price`() {
        listOf(
            "Binance BTC precio actual 44.000 usd; recibiste 25 USDT",
            "Binance pagaste USD 25; BTC precio actual 44.000 usd",
            "BTC current price USD 44,000 and payment received USD 25",
        ).forEach { assertNull(it, BankNotificationParser.parse(it)) }
    }

    @Test
    fun `only the exchange package resolves as OKX`() {
        val resolve = BankNotificationListenerService::resolveSupportedBank
        assertEquals("OKX", resolve("com.okinc.okex.gp", "Binance USDT"))
        listOf("com.okx.wallet", "com.okinc.okex.gp.fake", "com.fake.okx").forEach {
            assertNull(resolve(it, "OKX received 25 USDT"))
        }
        assertEquals("Binance", resolve("com.binance.dev", "received 25 USDT"))
    }

    @Test
    fun `synthetic completed OKX notifications retain source amount currency and direction`() {
        listOf(
            Triple("OKX: received 25 USDT", "INCOME", "25"),
            Triple("sent 12.50 USD", "EXPENSE", "12.50"),
            Triple("OKX: recibiste 3,25 EUR", "INCOME", "3.25"),
            Triple("enviaste 8 VES", "EXPENSE", "8"),
        ).forEach { (text, mode, amount) ->
            val result = BankNotificationParser.parse(text, "OKX")!!
            assertEquals(mode, result.mode)
            assertEquals(amount, result.amount)
            assertEquals(text.substringAfterLast(' '), result.currency)
            assertEquals("OKX", result.bankHint)
            assertEquals("OKX", result.note)
        }
    }

    @Test
    fun `synthetic OKX market pending and ambiguous notifications are rejected`() {
        listOf(
            "BTC precio actual 44.000 USD", "received 25 USDT; BTC current price 44000 USD",
            "pending received 25 USDT", "received 25 USDT pending", "received 25 USDT sent 10 USD",
            "received 25", "25 USDT", "received 0 USDT", "received 1.000 USDT",
            "received 25 USDT from Binance", "received 25 USDT and 10 USD",
        ).forEach { assertNull(it, BankNotificationParser.parse(it, "OKX")) }
    }

    @Test
    fun `Binance source retains shared receipt behavior`() {
        val text = "Binance recibiste 25 USDT"
        assertEquals(SharedReceiptParser.parse(text), BankNotificationParser.parse(text, "Binance"))
    }

    @Test
    fun `receipt parser remains available for market-like shared text`() {
        assertNotNull(SharedReceiptParser.parse("BTC precio actual 44.000 usd"))
    }
}
