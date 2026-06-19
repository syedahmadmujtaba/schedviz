package com.schedviz.simulator.algorithms;

import com.schedviz.simulator.Process;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FCFSTest {

    @Test
    void computesWaitingAndTurnaroundTimes() {
        Process p1 = new Process(1, "P1", 0, 5, 0);
        Process p2 = new Process(2, "P2", 1, 3, 0);
        Process p3 = new Process(3, "P3", 2, 8, 0);

        new FCFS().schedule(List.of(p1, p2, p3));

        assertEquals(0, p1.getWaitingTime());
        assertEquals(4, p2.getWaitingTime());
        assertEquals(6, p3.getWaitingTime());

        assertEquals(5, p1.getTurnaroundTime());
        assertEquals(7, p2.getTurnaroundTime());
        assertEquals(14, p3.getTurnaroundTime());
    }
}
