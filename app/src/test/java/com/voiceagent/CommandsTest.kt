package com.voiceagent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandsTest {
    @Test fun wakeWord() {
        assertEquals("answer", Commands.extract("sam answer", armed = false))
        assertEquals("open maps", Commands.extract("hey sam open maps", armed = false))
        assertEquals("", Commands.extract("sam", armed = false))
        assertNull(Commands.extract("answer the door", armed = false))
        assertEquals("hang up", Commands.extract("hang up", armed = true))
    }

    @Test fun appMatching() {
        val apps = listOf("WhatsApp", "YouTube", "Maps", "Spotify", "Camera")
        assertEquals("WhatsApp", Commands.bestApp("whats up", apps))
        assertEquals("YouTube", Commands.bestApp("you tube", apps))
        assertEquals("Maps", Commands.bestApp("maps", apps))
        assertNull(Commands.bestApp("calculator", apps))
    }
}
