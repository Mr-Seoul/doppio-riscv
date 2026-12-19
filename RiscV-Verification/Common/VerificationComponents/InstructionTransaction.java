package Common.VerificationComponents;

import java.util.Locale;
import Common.BaseComponents.Transaction;

//Transaction for processed instructions
public record InstructionTransaction(long cycle, long pc, int instruction, boolean writesRegister, int rd, long value)
        implements Transaction {

    @Override
    public String describe() {
        return String.format(Locale.ROOT, "t=%d pc=0x%08x inst=0x%08x%s", cycle, pc, instruction,
                writesRegister ? String.format(Locale.ROOT, " x%d=0x%016x", rd, value) : "");
    }
}
