package Common.BaseComponents;

import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import doppio.InPort;
import doppio.Sim;

public abstract class Driver<T extends Transaction> extends Component {
    private final Queue<T> items = new ConcurrentLinkedQueue<>();
    private final Map<String, Long> lastDriven = new HashMap<>();

    protected Driver(Sim sim, AtomicBoolean stop) {
        super(sim, stop);
    }

    // Queues a transaction for this driver
    public final void submit(T item) {
        items.add(item);
    }

    // Return next transaction
    protected final T nextItem() {
        return items.poll();
    }

    //Only update the port if the port is different (otherwise the communication with the simulator is not necessary)
    protected final void set(InPort port, long value) {
        Long previous = lastDriven.put(port.path(), value);
        if (previous == null || previous != value) {
            port.set(value);
        }
    }
}
