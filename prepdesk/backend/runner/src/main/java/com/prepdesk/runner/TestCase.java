package com.prepdesk.runner;

/** Arguments are written as Java-like literals separated by " ; ", for example {@code [1, 2] ; 3}. */
public record TestCase(String group, String input, String expected, boolean hidden) {}
