package com.schedviz.simulator.algorithms;

import com.schedviz.simulator.Process;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SJFTest {

    @Test
    void picksShortestArrivedJobNonPreemptively() {
        Process p1 = new Process(1, "P1", 0, 7, 0);
        Process p2 = new Process(2, "P2", 2, 4, 0);
        Process p3 = new Process(3, "P3", 4, 1, 0);
        Process p4 = new Process(4, "P4", 5, 4, 0);

        new SJF().schedule(List.of(p1, p2, p3, p4));

        assertEquals(0, p1.getWaitingTime());
        assertEquals(6, p2.getWaitingTime());
        assertEquals(3, p3.getWaitingTime());
        assertEquals(7, p4.getWaitingTime());

        assertEquals(7, p1.getTurnaroundTime());
        assertEquals(10, p2.getTurnaroundTime());
        assertEquals(4, p3.getTurnaroundTime());
        assertEquals(11, p4.getTurnaroundTime());
    }
}
