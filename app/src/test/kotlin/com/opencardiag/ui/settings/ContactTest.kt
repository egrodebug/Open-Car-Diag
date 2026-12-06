package com.opencardiag.ui.settings

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ContactTest {
    @Test
    fun `the address is a plain single-line email address`() {
        assertThat(Contact.EMAIL).matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    }

    @Test
    fun `device info carries versions and phone model but nothing about the car`() {
        val info = Contact.deviceInfo("0.1.0")
        assertThat(info).contains("App: 0.1.0")
        assertThat(info).contains("Android:")
        assertThat(info).contains("Phone:")
        assertThat(info.lowercase()).doesNotContain("vin")
    }
}
