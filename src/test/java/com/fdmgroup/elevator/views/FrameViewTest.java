package com.fdmgroup.elevator.views;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.fdmgroup.elevator.messaging.Messages;

class FrameViewTest {

    private String previousHeadless;

    @AfterEach
    void tearDown() {
        if (previousHeadless == null) {
            System.clearProperty("java.awt.headless");
        } else {
            System.setProperty("java.awt.headless", previousHeadless);
        }
    }

    @Test
    void run_inHeadlessMode_returnsWithoutCreatingUi() {
        previousHeadless = System.getProperty("java.awt.headless");
        System.setProperty("java.awt.headless", "true");

        FrameView frameView = new FrameView("Test", 1, 10, 2, new Messages());
        frameView.run();
    }
}
