package com.prepdesk.runner;

import java.time.Duration;

public record Limits(Duration compile, Duration run, int heapMb, int processMb, int threads, int outputBytes) {
    public static final Limits DEFAULT =
            new Limits(Duration.ofSeconds(15), Duration.ofSeconds(4), 128, 400, 256, 64 * 1024);
}
