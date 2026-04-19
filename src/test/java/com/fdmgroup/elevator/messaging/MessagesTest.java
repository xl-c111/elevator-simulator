package com.fdmgroup.elevator.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.enums.QueueType;

class MessagesTest {

    @Test
    void getMessage_returnsAndRemovesFirstMatchingEvent() {
        Messages messages = new Messages();
        messages.postMessage(QueueType.INPUT, 1, 'F', "1:3");
        messages.postMessage(QueueType.INPUT, 1, 'F', "2:4");

        assertEquals("1:3", messages.getMessage(QueueType.INPUT, 1, 'F', true));
        assertEquals("2:4", messages.getMessage(QueueType.INPUT, 1, 'F', true));
        assertNull(messages.getMessage(QueueType.INPUT, 1, 'F', true));
    }

    @Test
    void getAllMessages_collectsMatchingMessagesInOrder() {
        Messages messages = new Messages();
        messages.postMessage(QueueType.INPUT, 0, 'F', "1:3");
        messages.postMessage(QueueType.INPUT, 2, 'F', "skip");
        messages.postMessage(QueueType.INPUT, 0, 'F', "2:4");

        List<String> values = messages.getAllMessages(QueueType.INPUT, 0, 'F', true);

        assertEquals(List.of("1:3", "2:4"), values);
        assertEquals(1, messages.getEventSize(QueueType.INPUT));
    }

    @Test
    void getMessageObject_returnsStoredObjectPayload() {
        Messages messages = new Messages();
        Object payload = new Object();
        messages.postMessage(QueueType.OUTPUT, 7, 'O', payload);

        assertEquals(payload, messages.getMessageObject(QueueType.OUTPUT, 7, 'O', true));
        assertNull(messages.getMessageObject(QueueType.OUTPUT, 7, 'O', true));
    }
}
