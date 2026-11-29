package com.tschanz.aigeny.e2e;

import io.cucumber.java.After;
import io.cucumber.java.Before;

public class Hooks {

    private final ChatWorld world;

    public Hooks(ChatWorld world) {
        this.world = world;
    }

    @Before
    public void startScenario() {
        world.start();
    }

    @After
    public void endScenario() {
        world.stop();
    }
}
