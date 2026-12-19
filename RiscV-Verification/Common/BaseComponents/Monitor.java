package Common.BaseComponents;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import doppio.Sim;

public abstract class Monitor<T extends Transaction> extends Component {
    private final List<Consumer<? super T>> subscribers = new CopyOnWriteArrayList<>();

    protected Monitor(Sim sim, AtomicBoolean stop) {
        super(sim, stop);
    }

    // Registers a receiver (driver, sequence, coverage reporter, scoreboard, etc)
    public final void subscribe(Consumer<? super T> subscriber) {
        subscribers.add(subscriber);
    }

    // Hands a transaction to every subscriber
    protected final void publish(T transaction) {
        for (Consumer<? super T> subscriber : subscribers) {
            subscriber.accept(transaction);
        }
    }

    //Don't allow the monitor to overwrite drive
    @Override
    protected final void drive() {
    }
}
