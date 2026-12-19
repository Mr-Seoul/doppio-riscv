package Common.RiscVTools;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

// tools for path/ command handling
public final class CommandTools {
    public static final boolean WINDOWS = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
    private static final long TIMEOUT_SECONDS = 120;

    private CommandTools() {
    }

    //Converts paths to platform specific absolute paths
    public static String path(Path file) {
        if (!WINDOWS) {
            return file.toString();
        }
        String absolute = file.toAbsolutePath().normalize().toString().replace('\\', '/');
        if (absolute.length() > 1 && absolute.charAt(1) == ':') {
            return "/mnt/" + Character.toLowerCase(absolute.charAt(0)) + absolute.substring(2);
        }
        return absolute;
    }

    // Either returns the absolute path (windows) or leaves it unchanged when it is not a path
    public static String tool(String nameOrPath) {
        return nameOrPath.contains("/") && !nameOrPath.startsWith("/") ? path(Path.of(nameOrPath)) : nameOrPath;
    }

    // runs commands, windows commands are done via wsl
    public static List<String> run(List<String> command) {
        List<String> full = new ArrayList<>();
        if (WINDOWS) {
            full.add("wsl.exe");
            full.add("-e");
        }
        full.addAll(command);
        try {
            Path output = Files.createTempFile("tool", ".log");
            try {
                Process process = new ProcessBuilder(full)
                        .redirectErrorStream(true)
                        .redirectOutput(output.toFile())
                        .start();
                if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                    throw new IllegalStateException("did not finish within " + TIMEOUT_SECONDS + " s: " + full);
                }
                List<String> log = Files.readAllLines(output, StandardCharsets.UTF_8);
                if (process.exitValue() != 0) { // Catch incorrect error codes
                    throw new IllegalStateException("failed (exit " + process.exitValue() + "): "
                            + String.join(" ", full) + "\n" + String.join("\n", log));
                }
                return log;
            } finally {
                Files.deleteIfExists(output);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("cannot run " + full, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while running " + full, e);
        }
    }
}
