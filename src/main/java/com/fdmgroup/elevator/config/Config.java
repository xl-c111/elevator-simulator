package com.fdmgroup.elevator.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Loads runtime configuration for the application.
 */
public class Config {
    private static final String DEFAULT_CONFIG_RESOURCE = "application.properties";

    private static final Logger LOGGER = LogManager.getLogger(Config.class);

    // Building defaults
    private int minFloor = 1;
    private int maxFloor = 10;
    private int numOfElevators = 2;

    // Auto defaults
    private long autoInterval = 2000;
    private Integer autoFixedSource = null;       // null = random
    private Integer autoFixedDestination = null;  // null = random

    /**
     * Loads configuration from the default classpath resource.
     */
    public Config() {
        loadFromClasspath(DEFAULT_CONFIG_RESOURCE);
    }

    /**
     * Loads configuration from a file path.
     *
     * @param propertiesFilePath path to the properties file
     */
    public Config(String propertiesFilePath) {
        loadFromFile(propertiesFilePath);
    }

    private void loadFromClasspath(String resourceName) {
        try (InputStream inputStream = Config.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (inputStream == null) {
                LOGGER.warn("Configuration resource {} not found on classpath. Using defaults.", resourceName);
                return;
            }
            loadProperties(inputStream, "classpath resource " + resourceName);
        } catch (IOException e) {
            LOGGER.error("Error loading configuration from classpath. Using defaults.", e);
        }
    }

    private void loadFromFile(String propertiesFilePath) {
        try (FileInputStream fileInputStream = new FileInputStream(propertiesFilePath)) {
            loadProperties(fileInputStream, propertiesFilePath);
        } catch (IOException e) {
            LOGGER.error("Error loading configuration. Using defaults.", e);
        }
    }

    private void loadProperties(InputStream inputStream, String sourceDescription) throws IOException {
        try {
            Properties props = new Properties();
            props.load(inputStream);

            // Load building configuration
            minFloor = Integer.parseInt(props.getProperty("minFloor", String.valueOf(minFloor)));
            maxFloor = Integer.parseInt(props.getProperty("maxFloor", String.valueOf(maxFloor)));
            numOfElevators = Integer.parseInt(props.getProperty("numOfElevators", String.valueOf(numOfElevators)));

            // Validate building config
            if (minFloor > maxFloor) {
                LOGGER.warn("Invalid floor range in configuration. Using defaults 1-10.");
                minFloor = 1;
                maxFloor = 10;
            }

            if (numOfElevators <= 0) {
                LOGGER.warn("Invalid numOfElevators in configuration. Using default 2.");
                numOfElevators = 2;
            }

            // Load auto configuration
            autoInterval = Long.parseLong(props.getProperty("auto.interval", String.valueOf(autoInterval)));

            String src = props.getProperty("auto.fixedSource");
            if (src != null && !src.isBlank()) {
                autoFixedSource = Integer.parseInt(src);
            }

            String dest = props.getProperty("auto.fixedDestination");
            if (dest != null && !dest.isBlank()) {
                autoFixedDestination = Integer.parseInt(dest);
            }

            validateAutoConfiguration();

            LOGGER.info(
                "Config loaded from {}: minFloor={}, maxFloor={}, numOfElevators={}, autoInterval={}, autoFixedSource={}, autoFixedDestination={}",
                sourceDescription, minFloor, maxFloor, numOfElevators, autoInterval, autoFixedSource,
                autoFixedDestination
            );
        } catch (NumberFormatException e) {
            LOGGER.error("Invalid number format in configuration from {}. Using defaults.", sourceDescription, e);
        }
    }

    /**
     * Validates auto mode configuration so controllers always receive safe values.
     */
    private void validateAutoConfiguration() {

        // Validate source bounds
        if (autoFixedSource != null &&
            (autoFixedSource < minFloor || autoFixedSource > maxFloor)) {

            LOGGER.warn("auto.fixedSource {} is outside building floors. Disabling fixed source.", autoFixedSource);
            autoFixedSource = null;
        }

        // Validate destination bounds
        if (autoFixedDestination != null &&
            (autoFixedDestination < minFloor || autoFixedDestination > maxFloor)) {

            LOGGER.warn("auto.fixedDestination {} is outside building floors. Disabling fixed destination.", autoFixedDestination);
            autoFixedDestination = null;
        }

        // Prevent identical fixed floors
        if (autoFixedSource != null &&
            autoFixedDestination != null &&
            autoFixedSource.equals(autoFixedDestination)) {

            LOGGER.warn("auto.fixedSource and auto.fixedDestination cannot be the same. Disabling both.");
            autoFixedSource = null;
            autoFixedDestination = null;
        }

        // Validate interval
        if (autoInterval <= 0) {
            LOGGER.warn("auto.interval must be positive. Using default 2000ms.");
            autoInterval = 2000;
        }
    }

    /**
     * Gets the minimum floor.
     *
     * @return minimum floor
     */
    public int getMinFloor() {
        return minFloor;
    }

    /**
     * Gets the maximum floor.
     *
     * @return maximum floor
     */
    public int getMaxFloor() {
        return maxFloor;
    }

    /**
     * Gets the configured number of elevators.
     *
     * @return number of elevators
     */
    public int getNumOfElevators() {
        return numOfElevators;
    }

    /**
     * Gets the auto mode interval in milliseconds.
     *
     * @return auto interval
     */
    public long getAutoInterval() {
        return autoInterval;
    }

    /**
     * Gets the fixed auto mode source floor.
     *
     * @return fixed source floor, or {@code null} when random
     */
    public Integer getAutoFixedSource() {
        return autoFixedSource;
    }

    /**
     * Gets the fixed auto mode destination floor.
     *
     * @return fixed destination floor, or {@code null} when random
     */
    public Integer getAutoFixedDestination() {
        return autoFixedDestination;
    }
}
