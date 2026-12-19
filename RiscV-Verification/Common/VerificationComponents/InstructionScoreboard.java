package Common.VerificationComponents;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import Common.BaseComponents.Scoreboard;

// Scoreboard to compare the DUT's instructions to the reference.
// Right now, the scoreboard assumes that the DUT processes all instructions in order,
// which is not true, as some longer instructions (fx. memory accesses) can write back after other
// shorter instructions are done.
public final class InstructionScoreboard extends Scoreboard<InstructionTransaction> {
    private final List<SpikeReference.Commit> expected;
    private final long entry;
    private final long tohostStorePc;
    private int next;
    private boolean started;

    // compares all instructions AFTER the entry point (the DUT runs some non program instructions which we want to ignore)
    public InstructionScoreboard(List<SpikeReference.Commit> expected, long entry, long tohostStorePc,
                                 AtomicBoolean stop) {
        super(stop);
        this.expected = List.copyOf(expected);
        this.entry = entry;
        this.tohostStorePc = tohostStorePc;
    }

    @Override
    protected void check(InstructionTransaction commit) {
        if (!started) {
            if (commit.pc() != entry) {
                return; // still booting
            }
            started = true;
        }
        if (next == expected.size()) {
            error("Spike's trace ended before " + commit.describe());
            finish();
            return;
        }
        SpikeReference.Commit spike = expected.get(next++);
        if (commit.pc() != spike.pc()) {
            error(String.format(Locale.ROOT, "expected pc=0x%08x, got %s", spike.pc(), commit.describe()));
            finish();
            return;
        }
        boolean dutWrites = commit.writesRegister() && commit.rd() != 0;
        boolean ok = commit.instruction() == spike.instruction()
                && dutWrites == spike.writesRegister()
                && (!dutWrites || commit.rd() == spike.rd() && commit.value() == spike.value());
        if (!ok) {
            error("expected " + spike.describe() + ", got " + commit.describe());
        }
        if (commit.pc() == tohostStorePc) {
            finish();
        }
    }

    // report instructions Spike retired that the DUT never did
    @Override
    protected List<String> endOfTestFailures() {
        if (next != expected.size()) {
            return List.of("checked " + next + " of the " + expected.size() + " instructions Spike retired");
        }
        return List.of();
    }

    public synchronized int checked() {
        return next;
    }
}
