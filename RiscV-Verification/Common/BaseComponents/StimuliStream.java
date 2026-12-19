package Common.BaseComponents;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public abstract class StimuliStream<T extends Transaction> {
    protected final Random random;
    private final long seed;

    protected StimuliStream(long seed) {
        this.seed = seed;
        this.random = new Random(seed);
    }

    public final long seed() {
        return seed;
    }

    // Creates the next stimulus
    public abstract T next();

    //  Generate the next n stimulus transactions.
    public final List<T> take(int n) {
        List<T> items = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            items.add(next());
        }
        return items;
    }
}
