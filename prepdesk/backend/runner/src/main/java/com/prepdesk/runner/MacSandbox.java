package com.prepdesk.runner;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Starts a JDK tool inside macOS sandbox-exec. Everything is denied unless listed here:
 * no network, no other programs, no writing (except the compiler's own folder) and no personal files.
 * Suitable only for the owner's own code. See prepdesk-docs/reference/java-sandbox-test.md.
 */
final class MacSandbox {
    private static final Path TOOL = Path.of("/usr/bin/sandbox-exec");
    private static final String PROFILE = """
            (version 1)
            (deny default)
            (import "system.sb")
            (allow process-exec (literal (param "TOOL")))
            (allow file-read* (subpath (param "JDK")) (subpath (param "WORK")))
            (allow file-read-metadata)
            (allow sysctl-read)
            """;

    private final Path jdk;

    MacSandbox(Path jdk) {
        if (!Files.isExecutable(TOOL)) throw new IllegalStateException("macOS sandbox-exec is not available");
        this.jdk = jdk;
    }

    Process start(String tool, Path work, boolean mayWrite, List<String> args) throws java.io.IOException {
        Path binary = jdk.resolve("bin").resolve(tool);
        var command = new ArrayList<>(List.of(TOOL.toString(),
                "-D", "TOOL=" + binary, "-D", "JDK=" + jdk, "-D", "WORK=" + work,
                "-p", mayWrite ? PROFILE + "(allow file-write* (subpath (param \"WORK\")))\n" : PROFILE,
                binary.toString()));
        command.addAll(args);
        var builder = new ProcessBuilder(command).directory(work.toFile()).redirectErrorStream(true);
        builder.environment().clear();
        builder.environment().put("LANG", "en_US.UTF-8");
        return builder.start();
    }
}
