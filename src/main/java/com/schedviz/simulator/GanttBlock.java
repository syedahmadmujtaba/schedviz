package com.schedviz.simulator;

public class GanttBlock {

    private final String processName;
    private final int start;
    private final int end;

    public GanttBlock(String processName, int start, int end) {
        this.processName = processName;
        this.start = start;
        this.end = end;
    }

    public String getProcessName() {
        return processName;
    }

    public int getStart() {
        return start;
    }

    public int getEnd() {
        return end;
    }

    public int getDuration() {
        return end - start;
    }
}
