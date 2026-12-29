package com.mcad.mcadauto

import org.junit.Assert.*
import org.junit.Test

class VoiceCommandsTest {
    @Test fun `grammar is valid JSON with known phrases`() {
        val grammar = VoiceCommands.voskGrammar()
        assertTrue(grammar.startsWith("[") && grammar.endsWith("]"))
        assertTrue(grammar.contains("\"abre navegación\""))
        assertTrue(VoiceCommands.PHRASES.size >= 30)
    }

    @Test fun `normalize strips punctuation and accents preserved`() {
        assertEquals("abre navegacion zlink", VoiceCommands.normalize("¡Abre navegación, ZLink!"))
    }

    @Test fun `isKnownCommand recognizes phrases and rejects noise`() {
        assertTrue(VoiceCommands.isKnownCommand("Abre ZLink por favor"))
        assertTrue(VoiceCommands.isKnownCommand("tema tesla"))
        assertFalse(VoiceCommands.isKnownCommand("el tiempo es agradable hoy"))
        assertFalse(VoiceCommands.isKnownCommand("   "))
    }
}
