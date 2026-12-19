package Common.BaseComponents;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

public abstract class CoverageReporter<T extends Transaction> implements Consumer<T> {
    private final String name;
    private final List<CoverPoint<T>> coverPoints = new ArrayList<>();
    private long sampled;

    protected CoverageReporter(String name) {
        this.name = name;
    }

    protected final void coverPoint(String pointName, Function<? super T, String> binOf, String... bins) {
        coverPoints.add(new CoverPoint<>(pointName, binOf, bins));
    }

    @Override
    public final synchronized void accept(T transaction) {
        sampled++;
        for (CoverPoint<T> point : coverPoints) {
            point.sample(transaction);
        }
    }

    // Compute Percentage of hit bins
    public final synchronized double percent() {
        int bins = 0;
        int hit = 0;
        for (CoverPoint<T> point : coverPoints) {
            bins += point.hits.size();
            hit += point.hitBins();
        }
        return bins == 0 ? 100.0 : 100.0 * hit / bins;
    }

    // All uncovered bins
    public final synchronized List<String> holes() {
        List<String> holes = new ArrayList<>();
        for (CoverPoint<T> point : coverPoints) {
            for (Map.Entry<String, Long> bin : point.hits.entrySet()) {
                if (bin.getValue() == 0) {
                    holes.add(point.name + "." + bin.getKey());
                }
            }
        }
        return holes;
    }

    // Report of all bins (including those not hit)
    public final synchronized String report() {
        StringBuilder out = new StringBuilder();
        out.append(String.format(Locale.ROOT, "Coverage %s: %.1f%% (%d transactions)%n", name, percent(), sampled));
        for (CoverPoint<T> point : coverPoints) {
            out.append(String.format(Locale.ROOT, "  %-14s %3d/%d bins%n", point.name, point.hitBins(), point.hits.size()));
            for (Map.Entry<String, Long> bin : point.hits.entrySet()) {
                out.append(String.format(Locale.ROOT, "    %-14s %8d%s%n",
                        bin.getKey(), bin.getValue(), bin.getValue() == 0 ? "  <- hole" : ""));
            }
            if (point.other > 0) {
                out.append(String.format(Locale.ROOT, "    %-14s %8d%n", "(other)", point.other));
            }
        }
        return out.toString();
    }

    private static final class CoverPoint<T> {
        private final String name;
        private final Function<? super T, String> binOf;
        private final Map<String, Long> hits = new LinkedHashMap<>();
        private long other;

        private CoverPoint(String name, Function<? super T, String> binOf, String[] bins) {
            this.name = name;
            this.binOf = binOf;
            for (String bin : bins) {
                hits.put(bin, 0L);
            }
        }

        private void sample(T transaction) {
            String bin = binOf.apply(transaction);
            if (bin == null) {
                return;
            }
            if (hits.containsKey(bin)) {
                hits.merge(bin, 1L, Long::sum);
            } else {
                other++;
            }
        }

        private int hitBins() {
            int count = 0;
            for (long hit : hits.values()) {
                if (hit > 0) {
                    count++;
                }
            }
            return count;
        }
    }
}
