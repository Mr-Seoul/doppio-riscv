package Common.BaseComponents;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import doppio.Sim;

public abstract class Component implements Runnable {
    protected final Sim sim;
    private final AtomicBoolean stop;

    protected Component(Sim sim, AtomicBoolean stop) {
        this.sim = Objects.requireNonNull(sim, "sim");
        this.stop = Objects.requireNonNull(stop, "stop");
    }

    @Override
    public final void run() {
        while (true) {
            observe();
            sim.drive();
            if (stop.get()) {
                return;
            }
            drive();
            sim.step();
        }
    }

    // Reads pins before any agent drives.
    protected abstract void observe();

    // Writes DUT inputs after every agent has observed.
    protected abstract void drive();
}
