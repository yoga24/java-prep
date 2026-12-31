package com.prepdesk.runner;

import java.util.List;

/** @param tests outcomes up to and including the first test that ended the program */
public record RunResult(Verdict verdict, String message, List<TestOutcome> tests, int total,
                        long compileMs, long runMs, int peakMb) {
    public long passed() {
        return tests.stream().filter(t -> t.verdict() == Verdict.ACCEPTED).count();
    }
}
