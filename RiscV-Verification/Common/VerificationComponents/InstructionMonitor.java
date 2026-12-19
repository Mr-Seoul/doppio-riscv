package Common.VerificationComponents;

import java.util.concurrent.atomic.AtomicBoolean;
import Common.BaseComponents.Monitor;
import doppio.OutPort;
import doppio.Sim;

// Publish a transaction when an instruction is written to a register
public final class InstructionMonitor extends Monitor<InstructionTransaction> {
    private final OutPort valid, pc, instruction, writeEnable, rd, writeData;

    public InstructionMonitor(Sim sim, AtomicBoolean stop) {
        super(sim, stop);
        valid = sim.outPort("commit_valid");
        pc = sim.outPort("commit_pc");
        instruction = sim.outPort("commit_inst");
        writeEnable = sim.outPort("commit_wen");
        rd = sim.outPort("commit_rd");
        writeData = sim.outPort("commit_wdata");
    }

    @Override
    protected void observe() {
        if (!valid.isHigh()) {
            return;
        }
        boolean writes = writeEnable.isHigh();
        publish(new InstructionTransaction(sim.time(), pc.asLong(), (int) instruction.asLong(), writes,
                writes ? (int) rd.asLong() : 0, writes ? writeData.asLong() : 0));
    }
}
