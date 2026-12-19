package Common.RiscVTools;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

//Builds a test program using the riscV binutils and adds the testbench specific code
//(the store to tohost for spike)
public final class ProgramBuilder {


    //Stores the program, the memory before the test (so the program itself in memory)
    // and the adress of the final instruction (tohost)
    public record Program(Path elf, List<Integer> words, long tohostStorePc) {
    }

    //End sequence holds testbench specific assembly so we don't need to append it to tests manually
    private static final String MARCH = "rv64ima_zicsr_zifencei";
    private static final String TOHOST_STORE = "__testbench_tohost_store";
    private static final String END_SEQUENCE = String.join("\n",
            "  .text",
            "  li t0, 1",
            "  la t1, tohost",
            TOHOST_STORE + ":",
            "  sd t0, 0(t1)",
            "1:",
            "  j 1b",
            "",
            "  .section .tohost, \"aw\", @progbits",
            "  .balign 64",
            "  .globl tohost",
            "tohost: .dword 0",
            "  .balign 64",
            "  .globl fromhost",
            "fromhost: .dword 0",
            "");

    private ProgramBuilder() {
    }

    public static Program build(Path source, long base, Path outDir) {
        String prefix = System.getenv().getOrDefault("RISCV_PREFIX", "riscv64-unknown-elf-");
        Path end = outDir.resolve("end.s");
        Path object = outDir.resolve("program.o");
        Path elf = outDir.resolve("program.elf");
        Path bin = outDir.resolve("program.bin");
        try {
            Files.createDirectories(outDir);
            Files.writeString(end, END_SEQUENCE);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot write " + end, e);
        }

        // as concatenates its inputs: the program, then the end sequence.
        CommandTools.run(List.of(prefix + "as", "-march=" + MARCH, "-mabi=lp64", "-o", CommandTools.path(object),
                CommandTools.path(source), CommandTools.path(end)));
        // -N: one load segment that starts at base (by default it would start a page lower,
        // with the ELF headers, outside Spike's memory).
        CommandTools.run(List.of(prefix + "ld", "-N", "--no-warn-rwx-segments",
                "-Ttext=0x" + Long.toHexString(base), "-e", "0x" + Long.toHexString(base),
                "-o", CommandTools.path(elf), CommandTools.path(object)));
        CommandTools.run(List.of(prefix + "objcopy", "-O", "binary", CommandTools.path(elf), CommandTools.path(bin)));
        long tohostStorePc = symbol(prefix, elf, TOHOST_STORE);

        byte[] image;
        try {
            image = Files.readAllBytes(bin);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + bin, e);
        }
        ByteBuffer buffer = ByteBuffer.wrap(image).order(ByteOrder.LITTLE_ENDIAN);
        List<Integer> words = new ArrayList<>();
        while (buffer.remaining() >= 4) {
            words.add(buffer.getInt());
        }
        if (buffer.hasRemaining()) {
            byte[] tail = new byte[4];
            buffer.get(tail, 0, buffer.remaining());
            words.add(ByteBuffer.wrap(tail).order(ByteOrder.LITTLE_ENDIAN).getInt());
        }
        return new Program(elf, words, tohostStorePc);
    }

    // Find the address of a symbol (text in the assembly), fx to find the address of the tohost label
    private static long symbol(String prefix, Path elf, String name) {
        for (String line : CommandTools.run(List.of(prefix + "nm", CommandTools.path(elf)))) {
            String[] fields = line.trim().split("\\s+");
            if (fields.length == 3 && fields[2].equals(name)) {
                return Long.parseUnsignedLong(fields[0], 16);
            }
        }
        throw new IllegalStateException("symbol " + name + " not found in " + elf);
    }
}
