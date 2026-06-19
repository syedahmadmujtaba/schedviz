# SchedViz — Implementation Notes

This document explains what was built, file by file, and the OS/CS concepts and algorithms behind each piece.

## 1. Application shell

### `Main.java`
JavaFX entry point. Extends `Application`, builds the `Scene` from `MainLayout`, attaches `theme.css`, and shows the `Stage`. Standard JavaFX lifecycle: `main()` calls `launch()`, which calls `start(Stage)` on the JavaFX Application Thread.

### `MainLayout.java`
Root layout: a `TabPane` with two non-closable tabs — **Scheduler Simulator** and **Process Monitor**. Each tab's content is built by its respective view class. This keeps the two features fully decoupled — `SimulatorView` and `ProcessMonitorView` know nothing about each other.

### `theme.css`
A flat, neutral UI theme — deliberately *not* dark mode and *not* stark white, to avoid both eye strain and the generic "AI-generated" look (gradients, glassmorphism, drop shadows):

- Background `#E4E4E0` (soft off-white), text `#2B2D31` (slate), single accent `#5C7CFA` (muted blue) used only for the selected tab underline and the primary button.
- 1px flat borders instead of shadows; 2px corner radius instead of fully rounded controls.
- `.table-view` uses a monospace font stack (`JetBrains Mono` → `Consolas` → `Courier New` → generic `monospace`) since both tables in the app are dominated by PIDs and numeric timing data, where fixed-width alignment matters.

---

## 2. Scheduler Simulator (`simulator` package)

This is a teaching tool for the four classic CPU scheduling algorithms taught in an Operating Systems course.

### Data model

**`Process.java`** — a process descriptor with the four scheduling inputs (`pid`, `name`, `arrivalTime`, `burstTime`, `priority`) and four computed outputs that every algorithm fills in after running:

| Field | Meaning |
|---|---|
| `waitingTime` | Time spent ready but not running = `turnaroundTime - burstTime` |
| `turnaroundTime` | Total time from arrival to completion = `completionTime - arrivalTime` |
| `responseTime` | Time from arrival to the process's *first* time on the CPU |
| `completionTime` | Clock time the process finished |

**`GanttBlock.java`** — one rendered segment of CPU execution: `processName`, `start`, `end`. A single process can produce multiple `GanttBlock`s (e.g. under Round Robin, where it's preempted and re-queued).

**`algorithms/Scheduler.java`** — the strategy interface every algorithm implements:
```java
List<GanttBlock> schedule(List<Process> processes);
```
This is the **Strategy design pattern**: `SimulatorView` holds a `Scheduler` reference chosen at runtime from the algorithm dropdown, and calls `schedule()` polymorphically without caring which concrete algorithm it is.

### Algorithms implemented

#### `FCFS.java` — First-Come, First-Served
Sorts processes by arrival time (ties broken by PID) and runs them strictly in that order, with no preemption. Simplest possible scheduler — `O(n log n)` for the sort, `O(n)` to run.
- **Pro:** simple, fair in arrival order.
- **Con:** suffers the *convoy effect* — one long process at the front delays every short process behind it.

#### `SJF.java` — Shortest Job First (non-preemptive)
At each scheduling decision point, picks the **shortest burst time** among processes that have already arrived (ties broken by PID). If nothing has arrived yet, the clock jumps forward to the next arrival. Implemented as a greedy loop over a mutable "remaining" list — `O(n²)` in the worst case (re-filtering arrived processes every iteration), acceptable for a simulator with small n.
- **Pro:** provably minimizes average waiting time among non-preemptive schedulers.
- **Con:** can starve long processes indefinitely if short ones keep arriving (no aging).

#### `PriorityScheduler.java` — Priority Scheduling (non-preemptive)
Same loop structure as SJF, but picks the **lowest priority value** among arrived processes (convention: lower number = higher priority, matching Linux `nice` semantics) instead of shortest burst.
- **Con:** classic *starvation* risk for low-priority processes; this implementation has no aging/priority-boost mechanism, by design (kept simple for teaching).

#### `RoundRobin.java` — Round Robin (preemptive)
The one preemptive algorithm. Takes a `quantum` in its constructor. Uses a `Deque<Process>` as the ready queue and a `Map<Process, Integer>` tracking each process's remaining burst time:

1. Add every process that has arrived by `clock` to the back of the queue.
2. Pop the front process, run it for `min(quantum, remaining)`.
3. Record `responseTime` the *first* time a process is dispatched (tracked via a `Set<Process> started`).
4. Add any processes that arrived *during* that slice to the queue, **then** re-queue the current process at the back if it still has remaining time — this ordering matters: newly-arrived processes get queued before the just-run process is re-added, matching standard RR semantics.
5. Repeat until all processes are marked complete.

Verified edge case: a quantum larger than every burst time degenerates RR into FCFS-like behavior (proven via `quantumLargerThanAnyBurstBehavesLikeFcfs` test).

- **Pro:** fair, bounded response time, no starvation.
- **Con:** higher average turnaround time than SJF; performance is sensitive to quantum size (too small → high context-switch overhead in a real OS; too large → degrades toward FCFS).

### `SimulatorView.java` — the UI

- **Form**: text fields for name/arrival/burst/priority, an "Add Process" button, an algorithm `ComboBox`, a quantum field that's only enabled when "Round Robin" is selected, and Run/Clear buttons.
- **Process table**: an editable `TableView<Process>` bound directly to an `ObservableList<Process>` — adding to the list auto-updates the table (JavaFX's observable collection pattern). Each row has a per-row "Remove" button via a custom `TableCell` cell factory.
- **Gantt chart**: built fresh on every Run from the `List<GanttBlock>` returned by the scheduler. Each block becomes a `StackPane` (colored `Rectangle` + `Label`), width proportional to duration (`duration * 28px`, minimum 30px so 1-unit bursts stay readable). Colors are assigned **per process name** (not per block) via a `LinkedHashMap<String, Color>`, cycling through a fixed 6-color palette — so a process that appears in multiple Gantt segments (Round Robin) keeps a consistent color.
- **Metrics table + averages**: after scheduling, the same `Process` objects (now mutated with computed WT/TAT/RT) are shown in a second table, plus a computed-average summary line.
- **Validation**: inline, non-modal. A red `Label` under the form shows/hides validation errors (empty burst, non-numeric input, missing quantum, empty process list on Run) — deliberately avoiding modal `Alert` popups for routine input mistakes, per UX direction during development.
- **Clear button**: resets the process list, PID counter, Gantt chart, metrics table, averages, and all form fields back to a blank slate.

---

## 3. Process Monitor (`monitor` package)

A live view of real OS processes using Java's `ProcessHandle` API (`java.lang.ProcessHandle`, added in Java 9) — no native code or external tools required.

### `ProcessService.java`
- Runs a single-thread `ScheduledExecutorService` (daemon thread) that polls `ProcessHandle.allProcesses()` every 3 seconds.
- Each poll builds a `List<ProcessInfo>` snapshot, then hands it back to the JavaFX UI thread via `Platform.runLater()` — this is the standard pattern for updating JavaFX UI from a background thread (JavaFX, like Swing, is not thread-safe for direct UI mutation off its own Application Thread).
- **Command-name resolution fallback chain** (this was the most interesting bug found during review):
  1. `ProcessHandle.Info.command()` — resolves the `/proc/<pid>/exe` symlink. This **requires the same Linux `ptrace_scope`/DAC permission as `readlink`** — it silently returns empty for any process you don't own (confirmed experimentally: `readlink /proc/1/exe` as a non-root user fails with "Permission denied").
  2. `ProcessHandle.Info.commandLine()` — reads `/proc/<pid>/cmdline` instead, which is world-readable. Falls back to this and extracts the first whitespace-delimited token (the executable path).
  3. `/proc/<pid>/comm` — read directly via `Files.readString`. This is the kernel's short process name and is readable even for **kernel threads** (e.g. `kthreadd`, `kworker/0:1`), which have no `exe` symlink or `cmdline` at all since they're not real userspace executables.
  4. If all three fail (rare — usually a race where the process exited mid-poll), display `"-"`.
- `kill(pid)` calls `ProcessHandle.of(pid).destroy()`, which sends `SIGTERM` on POSIX systems — the same effect as running `kill <pid>` in a shell.
- Defensive `try/catch (RuntimeException)` around each process's info lookup — processes can exit between being listed and being inspected (a classic TOCTOU race in process enumeration), and a vanished process should be silently skipped, not crash the poll.

### `ProcessInfo.java`
Plain immutable row model (PID, command, user, start time, CPU time) — needed as a JavaBean-style class rather than a `record` specifically so `PropertyValueFactory` (which relies on reflection over `getXxx()` methods) can bind it to `TableColumn`s.

### `ProcessMonitorView.java`
- Live `TableView<ProcessInfo>` with a per-row **Kill** button (custom `TableCell` factory, same pattern as the Simulator's Remove button).
- Killing asks for confirmation via a modal `Alert` first — this *is* an appropriate place for a blocking dialog, since destroying a real OS process is irreversible and high-blast-radius, unlike routine form validation.
- **Create Test Process feature**: a name field + button that spawns a real, disposable `sleep 300` subprocess via `ProcessBuilder`. Rather than trying to rewrite the OS-level process name (which would require argv0 tricks that don't survive `/proc/pid/comm` lookups anyway), the app keeps a local `Map<Long, String> testProcessLabels` (PID → user-given label) and substitutes the displayed "Command" value for any row whose PID is a known test process, showing `"<label> (test)"`. This gives the user a safe, identifiable target to practice killing without touching real system processes.
- Labels are pruned each poll cycle (`retainAll` against the live PID set) so the map doesn't grow unbounded as test processes are created and killed over a session.
- On window close, the `ProcessService` poll loop is stopped and any still-alive spawned test processes are destroyed, so the app doesn't leak orphaned `sleep` processes after exit.

---

## 4. Testing

8 JUnit 5 tests under `src/test/java`, all pure-logic (no JavaFX, no UI) — verifying the four scheduling algorithms against hand-calculated waiting/turnaround/response times:

- `FCFSTest` — 3 processes, straightforward arrival-order check.
- `SJFTest` — 4 processes, the textbook example where shortest-job selection changes execution order vs. arrival order.
- `PrioritySchedulerTest` — 3 processes with distinct priorities, confirming lower-value-wins selection.
- `RoundRobinTest` — quantum=2 rotation check, plus two edge cases: quantum larger than any burst (degenerates to FCFS-like order) and rejecting a non-positive quantum (`IllegalArgumentException`).
- `SingleProcessTest` — confirms all four algorithms handle the trivial one-process case identically (WT=0, RT=0).

## 5. Manual verification

No GUI automation tool was available in this environment, so UI behavior was verified by:
- Compiling clean (`mvn compile`) after every change.
- Launching the real app (`mvn javafx:run`) against the actual desktop and checking logs for JavaFX/CSS runtime errors across multiple sessions.
- Writing small standalone Java snippets to empirically confirm `ProcessHandle` behavior (e.g. the `command()` vs `commandLine()` permission difference) directly against the real `/proc` filesystem before fixing `ProcessService`.
