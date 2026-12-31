package com.prepdesk.runner;

/** For a hidden test, input, expected, actual, message and printed are null, so they cannot reach a response or a log. */
public record TestOutcome(String group, boolean hidden, Verdict verdict, String input, String expected,
                          String actual, String message, String printed) {}
