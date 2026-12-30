package com.isaacthevibecoder.focusdiscipline

import com.isaacthevibecoder.focusdiscipline.ui.screens.greetingFor
import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingTest {
    @Test
    fun greetingChangesAtTheRightHours() {
        assertEquals(R.string.greeting_evening, greetingFor(4))
        assertEquals(R.string.greeting_morning, greetingFor(5))
        assertEquals(R.string.greeting_morning, greetingFor(11))
        assertEquals(R.string.greeting_afternoon, greetingFor(12))
        assertEquals(R.string.greeting_afternoon, greetingFor(16))
        assertEquals(R.string.greeting_evening, greetingFor(17))
    }
}
