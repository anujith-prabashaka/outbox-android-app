package com.anujith.outbox.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One shared background thread pool for hashing, image work and (later) uploads. */
public final class AppExecutors {

    public static final ExecutorService IO = Executors.newFixedThreadPool(2);

    private AppExecutors() {
    }
}
