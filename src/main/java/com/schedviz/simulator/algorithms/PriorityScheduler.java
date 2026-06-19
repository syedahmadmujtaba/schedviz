package com.schedviz.simulator.algorithms;

import com.schedviz.simulator.GanttBlock;
import com.schedviz.simulator.Process;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Non-preemptive priority scheduling; lower priority value runs first. */
public class PriorityScheduler implements Scheduler {

    @Override
    public List<GanttBlock> schedule(List<Process> processes) {
        List<Process> remaining = new ArrayList<>(processes);
        List<GanttBlock> blocks = new ArrayList<>();
        int clock = 0;

        while (!remaining.isEmpty()) {
            int currentClock = clock;
            List<Process> arrived = remaining.stream()
                    .filter(p -> p.getArrivalTime() <= currentClock)
                    .toList();

            Process next;
            if (arrived.isEmpty()) {
                next = remaining.stream()
                        .min(Comparator.comparingInt(Process::getArrivalTime).thenComparingInt(Process::getPid))
                        .orElseThrow();
                clock = next.getArrivalTime();
            } else {
                next = arrived.stream()
                        .min(Comparator.comparingInt(Process::getPriority).thenComparingInt(Process::getPid))
                        .orElseThrow();
            }

            int start = clock;
            int end = start + next.getBurstTime();

            next.setResponseTime(start - next.getArrivalTime());
            next.setCompletionTime(end);
            next.setTurnaroundTime(end - next.getArrivalTime());
            next.setWaitingTime(next.getTurnaroundTime() - next.getBurstTime());

            blocks.add(new GanttBlock(next.getName(), start, end));
            clock = end;
            remaining.remove(next);
        }

        return blocks;
    }
}
