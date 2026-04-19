package com.fdmgroup.elevator.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class EventTest {

    @Test
    void stringEvent_exposesStringPayload() {
        Event event = new Event(3, 'F', "1:4");

        assertEquals(3, event.getId());
        assertEquals('F', event.getType());
        assertEquals("1:4", event.getMessage());
        assertNull(event.getObject());
        assertTrue(event.matches(3, 'F'));
        assertFalse(event.matches(3, 'X'));
    }

    @Test
    void objectEvent_exposesObjectPayload() {
        Object payload = new Object();
        Event event = new Event(7, 'O', payload);

        assertEquals(7, event.getId());
        assertEquals('O', event.getType());
        assertNull(event.getMessage());
        assertSame(payload, event.getObject());
    }
}
