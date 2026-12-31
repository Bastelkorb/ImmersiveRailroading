package cam72cam.mod.gui;

import cam72cam.mod.ModCore;

/** Loading progress. Fabric has no API for the loading screen, so this is written to the log */
public class Progress {
    /** Add a new bar to the stack */
    public static Bar push(String name, int steps) {
        return new Bar(name, steps);
    }

    /** Remove a particular bar from the stack */
    public static void pop(Bar bar) {
    }

    /** Remove the current bar from the stack */
    public static void pop() {
    }

    /** Get from push() and step() to increment progress */
    public static class Bar {
        private final String name;
        private final int steps;
        private int at;

        public Bar(String name, int steps) {
            this.name = name;
            this.steps = steps;
            this.at = 0;
        }

        public void step(String name) {
            at += 1;
            ModCore.info(this.name + " " + (at * 100 / steps) + "%% : " + name);
        }
    }
}
