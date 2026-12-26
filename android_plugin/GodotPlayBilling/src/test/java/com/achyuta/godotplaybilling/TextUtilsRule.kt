package com.achyuta.godotplaybilling

import android.text.TextUtils
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.rules.ExternalResource

/**
 * Makes [TextUtils.isEmpty] work in unit tests, where it is a stub that always returns false. Play
 * Billing uses it to validate purchases and to detect a missing order ID.
 */
class TextUtilsRule : ExternalResource() {

    override fun before() {
        mockkStatic(TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
    }

    override fun after() = unmockkStatic(TextUtils::class)
}
