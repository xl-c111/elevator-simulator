package com.fdmgroup.elevator.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void constructor_whenFileExists_loadsConfiguredValues() throws Exception {
        Path configFile = tempDir.resolve("config.properties");
        Files.writeString(configFile, String.join(System.lineSeparator(),
                "minFloor=2",
                "maxFloor=15",
                "numOfElevators=4",
                "auto.interval=1500",
                "auto.fixedSource=3",
                "auto.fixedDestination=12"));

        Config config = new Config(configFile.toString());

        assertEquals(2, config.getMinFloor());
        assertEquals(15, config.getMaxFloor());
        assertEquals(4, config.getNumOfElevators());
        assertEquals(1500L, config.getAutoInterval());
        assertEquals(3, config.getAutoFixedSource());
        assertEquals(12, config.getAutoFixedDestination());
    }

    @Test
    void constructor_whenBuildingValuesAreInvalid_fallsBackToSafeDefaults() throws Exception {
        Path configFile = tempDir.resolve("invalid-building.properties");
        Files.writeString(configFile, String.join(System.lineSeparator(),
                "minFloor=20",
                "maxFloor=10",
                "numOfElevators=0"));

        Config config = new Config(configFile.toString());

        assertEquals(1, config.getMinFloor());
        assertEquals(10, config.getMaxFloor());
        assertEquals(2, config.getNumOfElevators());
    }

    @Test
    void constructor_whenAutoValuesAreInvalid_disablesUnsafeAutoConfiguration() throws Exception {
        Path configFile = tempDir.resolve("invalid-auto.properties");
        Files.writeString(configFile, String.join(System.lineSeparator(),
                "minFloor=1",
                "maxFloor=10",
                "auto.interval=-5",
                "auto.fixedSource=1",
                "auto.fixedDestination=1"));

        Config config = new Config(configFile.toString());

        assertEquals(2000L, config.getAutoInterval());
        assertNull(config.getAutoFixedSource());
        assertNull(config.getAutoFixedDestination());
    }

    @Test
    void constructor_whenFileDoesNotExist_keepsDefaultValues() {
        Config config = new Config(tempDir.resolve("missing.properties").toString());

        assertEquals(1, config.getMinFloor());
        assertEquals(10, config.getMaxFloor());
        assertEquals(2, config.getNumOfElevators());
        assertEquals(2000L, config.getAutoInterval());
        assertNull(config.getAutoFixedSource());
        assertNull(config.getAutoFixedDestination());
    }
}
