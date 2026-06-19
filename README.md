# SchedViz

A JavaFX desktop app with two tabs:

- **Scheduler Simulator** — enter processes (name, arrival, burst, priority), pick an algorithm (FCFS, SJF, Priority, Round Robin), and see the Gantt chart plus per-process waiting/turnaround/response time metrics.
- **Process Monitor** — live table of real OS processes (PID, command, user, start time, CPU time), refreshed every 3 seconds, with a kill button per row.

## Requirements

- JDK 17+ (developed against JDK 21)
- Maven 3.8+

## Run

```
mvn javafx:run
```

## Test

```
mvn test
```

Runs the scheduling algorithm unit tests under `src/test/java`.

## Project layout

```
src/main/java/com/schedviz/
├── Main.java                    # JavaFX entry point
├── MainLayout.java               # TabPane root layout
├── monitor/
│   ├── ProcessMonitorView.java   # Live process table + kill button
│   ├── ProcessService.java       # Polls ProcessHandle.allProcesses() every 3s
│   └── ProcessInfo.java          # Row model for the monitor table
└── simulator/
    ├── SimulatorView.java        # Form, process table, Gantt chart, metrics
    ├── Process.java              # Process model (PID, burst, arrival, priority + computed metrics)
    ├── GanttBlock.java           # One rendered Gantt segment
    └── algorithms/
        ├── Scheduler.java        # Common interface
        ├── FCFS.java
        ├── SJF.java              # Non-preemptive shortest job first
        ├── PriorityScheduler.java # Non-preemptive, lower value = higher priority
        └── RoundRobin.java       # Preemptive, fixed quantum
```
