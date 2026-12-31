package com.prepdesk.runner;

import java.util.List;

/** @param method name of the method on the learner's {@code Solution} class */
public record RunRequest(String source, String method, int javaLevel, List<TestCase> tests, Limits limits) {
    public RunRequest {
        if (javaLevel != 17 && javaLevel != 21 && javaLevel != 25)
            throw new IllegalArgumentException("Unsupported Java level " + javaLevel);
        if (!method.matches("[a-zA-Z_][a-zA-Z0-9_]*")) throw new IllegalArgumentException("Bad method name");
        if (tests.isEmpty()) throw new IllegalArgumentException("No tests");
        tests = List.copyOf(tests);
    }
}
