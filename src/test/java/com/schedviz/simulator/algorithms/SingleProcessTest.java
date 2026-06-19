package com.schedviz.simulator.algorithms;

import com.schedviz.simulator.Process;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SingleProcessTest {

    @Test
    void everyAlgorithmHandlesASingleProcess() {
        for (Scheduler scheduler : List.of(new FCFS(), new SJF(), new PriorityScheduler(), new RoundRobin(2))) {
            Process p = new Process(1, "Solo", 0, 5, 0);
            scheduler.schedule(List.of(p));

            assertEquals(0, p.getWaitingTime());
            assertEquals(5, p.getTurnaroundTime());
            assertEquals(0, p.getResponseTime());
            assertEquals(5, p.getCompletionTime());
        }
    }
}
