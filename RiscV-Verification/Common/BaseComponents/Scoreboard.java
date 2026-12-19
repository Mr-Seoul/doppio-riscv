package Common.BaseComponents;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public abstract class Scoreboard<T extends Transaction> implements Consumer<T> {
    private final AtomicBoolean stop;
    private final List<String> errors = new ArrayList<>();
    private boolean finished;

    // set when the scoreboard ends the test (see finish)
    protected Scoreboard(AtomicBoolean stop) {
        this.stop = stop;
    }

    // Receives a transaction from a monitor, ignored once the scoreboard has finished
    @Override
    public final synchronized void accept(T transaction) {
        if (!finished) {
            check(transaction);
        }
    }

    // Compares one transaction against the expected behaviour
    protected abstract void check(T transaction);

    // Records a mismatch
    protected final void error(String message) {
        errors.add(message);
    }

    // Ends the test ( later transactions are ignored )
    protected final void finish() {
        finished = true;
        stop.set(true);
    }

    public final synchronized boolean finished() {
        return finished;
    }

    // All recorded mismatches (also end-of-test failures)
    public final synchronized List<String> failures() {
        List<String> failures = new ArrayList<>(errors);
        failures.addAll(endOfTestFailures());
        return failures;
    }

    // Problems only visible at the end of the test (fx. expected transactions that never came)
    protected List<String> endOfTestFailures() {
        return List.of();
    }
}
