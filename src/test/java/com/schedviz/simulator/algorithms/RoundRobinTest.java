package com.schedviz.simulator.algorithms;

import com.schedviz.simulator.Process;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoundRobinTest {

    @Test
    void rotatesProcessesByQuantum() {
        Process p1 = new Process(1, "P1", 0, 5, 0);
        Process p2 = new Process(2, "P2", 1, 3, 0);
        Process p3 = new Process(3, "P3", 2, 1, 0);

        new RoundRobin(2).schedule(List.of(p1, p2, p3));

        assertEquals(4, p1.getWaitingTime());
        assertEquals(4, p2.getWaitingTime());
        assertEquals(2, p3.getWaitingTime());

        assertEquals(9, p1.getTurnaroundTime());
        assertEquals(7, p2.getTurnaroundTime());
        assertEquals(3, p3.getTurnaroundTime());

        assertEquals(0, p1.getResponseTime());
        assertEquals(1, p2.getResponseTime());
        assertEquals(2, p3.getResponseTime());
    }

    @Test
    void quantumLargerThanAnyBurstBehavesLikeFcfs() {
        Process p1 = new Process(1, "P1", 0, 5, 0);
        Process p2 = new Process(2, "P2", 1, 3, 0);
        Process p3 = new Process(3, "P3", 2, 1, 0);

        new RoundRobin(100).schedule(List.of(p1, p2, p3));

        assertEquals(0, p1.getWaitingTime());
        assertEquals(4, p2.getWaitingTime());
        assertEquals(6, p3.getWaitingTime());
    }

    @Test
    void rejectsNonPositiveQuantum() {
        assertThrows(IllegalArgumentException.class, () -> new RoundRobin(0));
    }
}
