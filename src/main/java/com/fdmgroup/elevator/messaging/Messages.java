package com.fdmgroup.elevator.messaging;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.fdmgroup.elevator.enums.QueueType;

/**
 * In-memory message bus used by controllers and views.
 *
 * The public API is kept stable for the existing codebase, but the underlying
 * storage now uses typed queues instead of raw array lists.
 */
public class Messages {
    private final Map<QueueType, Deque<Event>> queues = new EnumMap<>(QueueType.class);

    /**
     * Creates the in-memory message bus.
     */
    public Messages() {
        queues.put(QueueType.INPUT, new ArrayDeque<>());
        queues.put(QueueType.OUTPUT, new ArrayDeque<>());
    }

    /**
     * Posts an integer message.
     *
     * @param queueType target queue
     * @param id event owner id
     * @param eventType event type code
     * @param message integer payload
     */
    public synchronized void postMessage(QueueType queueType, int id, char eventType, int message) {
        postMessage(queueType, id, eventType, String.valueOf(message));
    }

    /**
     * Posts a string message.
     *
     * @param queueType target queue
     * @param id event owner id
     * @param eventType event type code
     * @param message string payload
     */
    public synchronized void postMessage(QueueType queueType, int id, char eventType, String message) {
        queueFor(queueType).addLast(new Event(id, eventType, message));
    }

    /**
     * Posts an object message.
     *
     * @param queueType target queue
     * @param id event owner id
     * @param eventType event type code
     * @param object object payload
     */
    public synchronized void postMessage(QueueType queueType, int id, char eventType, Object object) {
        queueFor(queueType).addLast(new Event(id, eventType, object));
    }

    /**
     * Gets the first matching string message.
     *
     * @param queueType source queue
     * @param id event owner id
     * @param eventType event type code
     * @param remove whether to remove the message after reading
     * @return matching message, or {@code null} when none exists
     */
    public synchronized String getMessage(QueueType queueType, int id, char eventType, boolean remove) {
        Event event = findFirst(queueFor(queueType), id, eventType, remove);
        return event == null ? null : event.getMessage();
    }

    /**
     * Gets the first matching object message.
     *
     * @param queueType source queue
     * @param id event owner id
     * @param eventType event type code
     * @param remove whether to remove the message after reading
     * @return matching object, or {@code null} when none exists
     */
    public synchronized Object getMessageObject(QueueType queueType, int id, char eventType, boolean remove) {
        Event event = findFirst(queueFor(queueType), id, eventType, remove);
        return event == null ? null : event.getObject();
    }

    /**
     * Gets all matching string messages.
     *
     * @param queueType source queue
     * @param id event owner id
     * @param eventType event type code
     * @param remove whether to remove the messages after reading
     * @return matching messages
     */
    public synchronized ArrayList<String> getAllMessages(QueueType queueType, int id, char eventType, boolean remove) {
        return collectMessages(queueFor(queueType), id, eventType, remove);
    }

    /**
     * Gets a snapshot of the requested queue.
     *
     * @param queueType queue to inspect
     * @return queue snapshot
     */
    public synchronized ArrayList<Event> getEventQueue(QueueType queueType) {
        return new ArrayList<>(queueFor(queueType));
    }

    /**
     * Gets the current size of a queue.
     *
     * @param queueType queue to inspect
     * @return queue size
     */
    public synchronized int getEventSize(QueueType queueType) {
        return queueFor(queueType).size();
    }

    /**
     * Clears one queue.
     *
     * @param type queue to clear
     */
    public synchronized void clear(QueueType type) {
        queueFor(type).clear();
    }

    /**
     * Clears all queues.
     */
    public synchronized void clearAll() {
        for (QueueType queueType : QueueType.values()) {
            clear(queueType);
        }
    }

    private Deque<Event> queueFor(QueueType queueType) {
        return queues.get(queueType);
    }

    private Event findFirst(Deque<Event> events, int id, char eventType, boolean remove) {
        Iterator<Event> iterator = events.iterator();
        while (iterator.hasNext()) {
            Event event = iterator.next();
            if (event.matches(id, eventType)) {
                if (remove) {
                    iterator.remove();
                }
                return event;
            }
        }
        return null;
    }

    private ArrayList<String> collectMessages(Deque<Event> events, int id, char eventType, boolean remove) {
        ArrayList<String> messages = new ArrayList<>();
        Iterator<Event> iterator = events.iterator();
        while (iterator.hasNext()) {
            Event event = iterator.next();
            if (!event.matches(id, eventType)) {
                continue;
            }
            if (event.getMessage() != null) {
                messages.add(event.getMessage());
            }
            if (remove) {
                iterator.remove();
            }
        }
        return messages;
    }
}
