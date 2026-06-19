package com.schedviz.simulator.algorithms;

import com.schedviz.simulator.GanttBlock;
import com.schedviz.simulator.Process;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RoundRobin implements Scheduler {

    private final int quantum;

    public RoundRobin(int quantum) {
        if (quantum <= 0) {
            throw new IllegalArgumentException("quantum must be positive");
        }
        this.quantum = quantum;
    }

    @Override
    public List<GanttBlock> schedule(List<Process> processes) {
        List<Process> byArrival = new ArrayList<>(processes);
        byArrival.sort(Comparator.comparingInt(Process::getArrivalTime).thenComparingInt(Process::getPid));

        Map<Process, Integer> remaining = new HashMap<>();
        for (Process p : byArrival) {
            remaining.put(p, p.getBurstTime());
        }

        Set<Process> started = new HashSet<>();
        Deque<Process> queue = new ArrayDeque<>();
        List<GanttBlock> blocks = new ArrayList<>();

        int clock = 0;
        int arrivalIndex = 0;
        int total = byArrival.size();
        int completedCount = 0;

        while (completedCount < total) {
            while (arrivalIndex < total && byArrival.get(arrivalIndex).getArrivalTime() <= clock) {
                queue.addLast(byArrival.get(arrivalIndex));
                arrivalIndex++;
            }

            if (queue.isEmpty()) {
                clock = byArrival.get(arrivalIndex).getArrivalTime();
                continue;
            }

            Process current = queue.pollFirst();
            if (started.add(current)) {
                current.setResponseTime(clock - current.getArrivalTime());
            }

            int execTime = Math.min(quantum, remaining.get(current));
            int start = clock;
            int end = start + execTime;
            blocks.add(new GanttBlock(current.getName(), start, end));

            clock = end;
            remaining.put(current, remaining.get(current) - execTime);

            while (arrivalIndex < total && byArrival.get(arrivalIndex).getArrivalTime() <= clock) {
                queue.addLast(byArrival.get(arrivalIndex));
                arrivalIndex++;
            }

            if (remaining.get(current) > 0) {
                queue.addLast(current);
            } else {
                current.setCompletionTime(clock);
                current.setTurnaroundTime(clock - current.getArrivalTime());
                current.setWaitingTime(current.getTurnaroundTime() - current.getBurstTime());
                completedCount++;
            }
        }

        return blocks;
    }
}
