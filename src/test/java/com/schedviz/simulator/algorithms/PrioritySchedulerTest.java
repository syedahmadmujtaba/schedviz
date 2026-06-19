package com.schedviz.simulator.algorithms;

import com.schedviz.simulator.Process;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PrioritySchedulerTest {

    @Test
    void lowerPriorityValueRunsFirstAmongArrivedJobs() {
        Process p1 = new Process(1, "P1", 0, 4, 2);
        Process p2 = new Process(2, "P2", 1, 3, 1);
        Process p3 = new Process(3, "P3", 2, 2, 3);

        new PriorityScheduler().schedule(List.of(p1, p2, p3));

        assertEquals(0, p1.getWaitingTime());
        assertEquals(3, p2.getWaitingTime());
        assertEquals(5, p3.getWaitingTime());

        assertEquals(4, p1.getTurnaroundTime());
        assertEquals(6, p2.getTurnaroundTime());
        assertEquals(7, p3.getTurnaroundTime());
    }
}
