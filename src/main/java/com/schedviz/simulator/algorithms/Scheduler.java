package com.schedviz.simulator.algorithms;

import com.schedviz.simulator.GanttBlock;
import com.schedviz.simulator.Process;

import java.util.List;

public interface Scheduler {

    List<GanttBlock> schedule(List<Process> processes);
}
