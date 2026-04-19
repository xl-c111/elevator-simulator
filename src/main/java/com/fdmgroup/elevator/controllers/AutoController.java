package com.fdmgroup.elevator.controllers;

import java.util.concurrent.ThreadLocalRandom;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fdmgroup.elevator.config.Config;
import com.fdmgroup.elevator.messaging.Messages;
import com.fdmgroup.elevator.enums.QueueType;

/**
 * Generates automatic elevator requests for demo mode.
 */
public class AutoController implements Runnable {

    private static final Logger LOGGER = LogManager.getLogger(AutoController.class);

    private Messages messages;
    private int minFloor;
    private int maxFloor;

    private volatile boolean running = false;
    private Thread thread;

    private long interval;
    private Integer fixedSource;
    private Integer fixedDestination;

    /**
     * Creates an auto controller.
     *
     * @param messages shared message bus
     * @param config runtime configuration
     */
    public AutoController(Messages messages, Config config) {
        this.messages = messages;
        this.minFloor = config.getMinFloor();
        this.maxFloor = config.getMaxFloor();
        this.interval = config.getAutoInterval();
        this.fixedSource = config.getAutoFixedSource();
        this.fixedDestination = config.getAutoFixedDestination();
    }

    /**
     * Starts automatic request generation.
     *
     * @param src fixed source floor, or {@code null} for random
     * @param dest fixed destination floor, or {@code null} for random
     * @param newInterval request interval in milliseconds, or {@code null} to keep the current value
     */
    public void start(Integer src, Integer dest, Long newInterval) {

        if (!validateStartParameters(src, dest)) {
            return;
        }

        configure(src, dest, newInterval);

        if (thread == null || !thread.isAlive()) {
            running = true;
            thread = new Thread(this, "AutoController");
            thread.start();

            LOGGER.info("AutoController started with interval={}ms, fixedSource={}, fixedDestination={}",
                    interval, fixedSource, fixedDestination);
            System.out.printf("Mode: AUTO (interval=%dms, source=%s, destination=%s)%n",
                    interval,
                    fixedSource == null ? "random" : fixedSource,
                    fixedDestination == null ? "random" : fixedDestination);
        }
    }

    /**
     * Stops automatic request generation.
     */
    public void stop() {
        running = false;

        if (thread != null) {
            thread.interrupt();
        }

        LOGGER.info("AutoController stopped.");
        System.out.println("Mode: MANUAL");
    }

    /**
     * Runs the automatic request loop.
     */
    @Override
    public void run() {

        while (running && !Thread.currentThread().isInterrupted()) {

            try {

                String request = generateRequest();

                postRequest(request);

                LOGGER.debug("Auto request generated: {}", request);

                Thread.sleep(interval);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private boolean validateStartParameters(Integer src, Integer dest) {

        if (src != null && !validateFloor(src)) {
            LOGGER.warn("Invalid fixed source floor: {}", src);
            return false;
        }

        if (dest != null && !validateFloor(dest)) {
            LOGGER.warn("Invalid fixed destination floor: {}", dest);
            return false;
        }

        if (src != null && dest != null && src.equals(dest)) {
            LOGGER.warn("Source and destination cannot be the same.");
            return false;
        }

        return true;
    }

    private void configure(Integer src, Integer dest, Long newInterval) {

        if (src != null) {
            fixedSource = src;
        }

        if (dest != null) {
            fixedDestination = dest;
        }

        if (newInterval != null) {
            interval = newInterval;
        }
    }

    private String generateRequest() {

        int source = chooseSource();
        int destination = chooseDestination(source);
        int passengerCount = choosePassengerCount();

        return source + ":" + destination + ":" + passengerCount;
    }

    private int chooseSource() {

        if (fixedSource != null) {
            return fixedSource;
        }

        int source;

        do {
            source = randomFloor();
        } while (fixedDestination != null && source == fixedDestination);

        return source;
    }

    private int chooseDestination(int source) {

        if (fixedDestination != null) {

            if (fixedDestination == source) {
                return generateDifferentFloor(source);
            }

            return fixedDestination;
        }

        int destination;

        do {
            destination = randomFloor();
        } while (destination == source);

        return destination;
    }

    private void postRequest(String request) {

        messages.postMessage(QueueType.INPUT, 0, 'F', request);
    }

    private boolean validateFloor(int floor) {
        return floor >= minFloor && floor <= maxFloor;
    }

    private int randomFloor() {
        return ThreadLocalRandom.current().nextInt(minFloor, maxFloor + 1);
    }

    private int choosePassengerCount() {
        return ThreadLocalRandom.current().nextInt(1, 6);
    }

    private int generateDifferentFloor(int floor) {

        int result;

        do {
            result = randomFloor();
        } while (result == floor);

        return result;
    }
}
