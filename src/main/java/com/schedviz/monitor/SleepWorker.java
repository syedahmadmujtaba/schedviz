package com.schedviz.monitor;

/** Disposable long-running process spawned by "Create Test Process" — has no OS-level dependency. */
public class SleepWorker {

    public static void main(String[] args) throws InterruptedException {
        Thread.sleep(300_000);
    }
}
