package com.wallet.expensetracker

import com.wallet.expensetracker.core.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun formats_rupees_with_indian_grouping() {
        assertEquals("\u20B9150.75", Money.format(15075))
        assertEquals("\u20B927,159.50", Money.format(2715950))
        assertEquals("\u20B91,23,45,678.00", Money.format(1234567800L))
        assertEquals("\u20B90.00", Money.format(0))
    }

    @Test
    fun formats_negative_balance_with_minus_sign() {
        assertEquals("\u2212\u20B92,840.50", Money.format(-284050))
    }

    @Test
    fun parses_user_input_into_paise() {
        assertEquals(48600L, Money.parseToPaise("486"))
        assertEquals(124075L, Money.parseToPaise("1,240.75"))
        assertEquals(15075L, Money.parseToPaise("\u20B9150.75"))
        assertNull(Money.parseToPaise(""))
        assertNull(Money.parseToPaise("abc"))
        assertNull(Money.parseToPaise("-5"))
    }

    @Test
    fun editable_text_round_trips() {
        assertEquals("1240.75", Money.editableText(124075))
        assertEquals("486", Money.editableText(48600))
        assertEquals(124075L, Money.parseToPaise(Money.editableText(124075)))
    }

    @Test
    fun signed_display_matches_transaction_type() {
        assertEquals("+\u20B945,000.00", Money.formatSigned(4500000, income = true))
        assertEquals("\u2212\u20B9486.00", Money.formatSigned(48600, income = false))
    }
}
