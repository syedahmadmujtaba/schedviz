package com.schedviz.simulator.algorithms;

import com.schedviz.simulator.GanttBlock;
import com.schedviz.simulator.Process;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FCFS implements Scheduler {

    @Override
    public List<GanttBlock> schedule(List<Process> processes) {
        List<Process> queue = new ArrayList<>(processes);
        queue.sort(Comparator.comparingInt(Process::getArrivalTime).thenComparingInt(Process::getPid));

        List<GanttBlock> blocks = new ArrayList<>();
        int clock = 0;

        for (Process p : queue) {
            int start = Math.max(clock, p.getArrivalTime());
            int end = start + p.getBurstTime();

            p.setResponseTime(start - p.getArrivalTime());
            p.setCompletionTime(end);
            p.setTurnaroundTime(end - p.getArrivalTime());
            p.setWaitingTime(p.getTurnaroundTime() - p.getBurstTime());

            blocks.add(new GanttBlock(p.getName(), start, end));
            clock = end;
        }

        return blocks;
    }
}
