package com.prepdesk.runner;

public enum Verdict {
    ACCEPTED, WRONG_ANSWER, COMPILE_ERROR, RUNTIME_ERROR,
    TIME_LIMIT, MEMORY_LIMIT, THREAD_LIMIT, OUTPUT_LIMIT,
    /** Our fault, not the learner's. Must never count as an attempt. */
    INFRASTRUCTURE_ERROR
}
