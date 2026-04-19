package com.fdmgroup.elevator.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RunnerTest {

    @AfterEach
    void tearDown() {
        System.clearProperty("elevator.state.file");
    }

    @Test
    void parseStateFileArgument_supportsSeparateOptionValuePair() throws Exception {
        String parsed = invokeParseStateFileArgument(new String[] { "--state-file", "./tmp/state.json" });

        assertEquals("./tmp/state.json", parsed);
    }

    @Test
    void parseStateFileArgument_supportsInlineOptionSyntax() throws Exception {
        String parsed = invokeParseStateFileArgument(new String[] { "--state-file=./tmp/state.json" });

        assertEquals("./tmp/state.json", parsed);
    }

    @Test
    void parseStateFileArgument_returnsNullWhenOptionMissing() throws Exception {
        String parsed = invokeParseStateFileArgument(new String[] { "help" });

        assertNull(parsed);
    }

    @Test
    void resolveStatePath_prefersSystemPropertyOverArguments() throws Exception {
        System.setProperty("elevator.state.file", "./property-state.json");

        Path resolved = invokeResolveStatePath(new String[] { "--state-file", "./arg-state.json" });

        assertTrue(resolved.endsWith("property-state.json"));
    }

    private String invokeParseStateFileArgument(String[] args) throws Exception {
        Method method = Runner.class.getDeclaredMethod("parseStateFileArgument", String[].class);
        method.setAccessible(true);
        return (String) method.invoke(null, (Object) args);
    }

    private Path invokeResolveStatePath(String[] args) throws Exception {
        Method method = Runner.class.getDeclaredMethod("resolveStatePath", String[].class);
        method.setAccessible(true);
        return (Path) method.invoke(null, (Object) args);
    }
}
