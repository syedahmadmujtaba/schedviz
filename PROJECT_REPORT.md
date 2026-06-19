# Project Report: SchedViz — CPU Scheduling Simulator & Process Monitor

## 1. Abstract

SchedViz is a JavaFX desktop application built to demonstrate core Operating Systems scheduling concepts interactively. It has two parts: a **Scheduler Simulator** that runs four classic CPU scheduling algorithms (FCFS, SJF, Priority, Round Robin) against user-defined process sets and visualizes the result as a Gantt chart with computed performance metrics, and a **Process Monitor** that displays and manages real, live processes on the host operating system using Java's `ProcessHandle` API. The project was implemented in six phases — skeleton, algorithm logic, simulator UI, process monitor, visual theme, and polish — each independently verified before moving to the next.

## 2. Objectives

1. Implement and visually compare four CPU scheduling algorithms taught in standard OS coursework.
2. Compute and display the standard scheduling performance metrics — waiting time, turnaround time, response time — per process and as averages.
3. Build a real-time view of OS-level process state without relying on external tools (e.g. `ps`, `top`) or native bindings.
4. Provide a safe way to practice "killing" a process without risk to real system processes.
5. Deliver a clean, technical-looking UI deliberately avoiding both default JavaFX styling and generic "AI-generated" visual clichés (gradients, glassmorphism, heavy shadows).

## 3. Scope

**In scope:** non-preemptive FCFS/SJF/Priority, preemptive Round Robin, manual process entry, Gantt visualization, metrics computation, live OS process listing, process termination, disposable test-process creation, a single consistent visual theme.

**Out of scope (explicitly deferred):** persistence/database (simulation runs are session-only by design — see Section 8), preemptive SJF/Priority variants, multi-core/multi-queue scheduling, CPU-percentage-based monitoring (Java's `ProcessHandle` exposes cumulative CPU *time*, not instantaneous percentage, without taking two timed samples and computing a delta), authentication or multi-user support.

## 4. System Requirements

| Requirement | Version used |
|---|---|
| JDK | 17+ (developed/tested on 21) |
| Build tool | Maven 3.8+ |
| UI toolkit | JavaFX 21.0.2 (`javafx-controls`, `javafx-fxml`) |
| Test framework | JUnit 5.10.2 |
| OS | Linux (process monitor relies on `/proc`; core simulator logic is OS-independent) |

## 5. Architecture

```
com.schedviz
├── Main / MainLayout              — app bootstrap, two-tab shell
├── simulator/
│   ├── Process, GanttBlock         — data model
│   ├── algorithms/                 — Scheduler interface + 4 implementations (Strategy pattern)
│   └── SimulatorView               — form, tables, Gantt rendering, validation
└── monitor/
    ├── ProcessInfo                 — row model
    ├── ProcessService               — background polling + OS process interaction
    └── ProcessMonitorView           — live table, kill action, test-process spawning
```

The two feature areas (`simulator`, `monitor`) are fully decoupled — they share no classes and communicate with nothing but the shell `TabPane`. This kept each half independently testable and meant a bug discovered in one (see Section 7) required no changes to the other.

### 5.1 Design patterns used

- **Strategy pattern** — `Scheduler` interface lets `SimulatorView` swap algorithms at runtime via a dropdown without conditional branching scattered through the UI code.
- **Observer pattern (via JavaFX bindings)** — `ObservableList<Process>` backing the process table means adding/removing a process automatically refreshes the UI; no manual table-refresh calls anywhere.
- **Producer/consumer across threads** — `ProcessService` runs on a background thread and hands snapshots to the UI thread through `Platform.runLater()`, respecting JavaFX's single-threaded UI rule.

## 6. Algorithms — Detail and Complexity

| Algorithm | Preemptive? | Selection rule | Worst-case complexity | Known weakness |
|---|---|---|---|---|
| FCFS | No | Arrival order | O(n log n) sort + O(n) run | Convoy effect |
| SJF | No | Shortest remaining burst among arrived | O(n²) (simulator-scale; not optimized) | Starvation of long jobs |
| Priority | No | Lowest priority value among arrived | O(n²) | Starvation of low-priority jobs (no aging) |
| Round Robin | Yes | FIFO queue, fixed time quantum | O(n · ⌈burst/quantum⌉) | Throughput drops with very small quantum |

All four algorithms compute, per process: **waiting time** (`turnaround − burst`), **turnaround time** (`completion − arrival`), **response time** (time of first dispatch − arrival), and **completion time** — the four metrics universally used to compare scheduler fairness and efficiency in OS theory.

## 7. Notable Implementation Challenge

During review, the Process Monitor's "Command" column was found returning blank/dash for nearly every row in early testing. Investigation traced this to two distinct causes:

1. **Linux `ptrace_scope` permission restriction**: `ProcessHandle.Info.command()` internally resolves the `/proc/<pid>/exe` symlink, which the kernel restricts to a process's owner (or processes with `CAP_SYS_PTRACE`). Confirmed by direct experiment: `readlink /proc/1/exe` as a non-root user fails with "Permission denied" even though the process is visible and listed.
2. **Kernel threads have no command line at all**: low PIDs (1–30ish on a typical Linux boot) are largely `kthreadd` and its children — kernel threads with no executable path or argument vector, which is correct OS behavior, not a bug, and matches what `ps`/`top` would also show as empty.

**Resolution:** a three-tier fallback was implemented in `ProcessService.toInfo()` — try `command()`, fall back to `commandLine()` (reads the world-readable `/proc/<pid>/cmdline`), then fall back to reading `/proc/<pid>/comm` directly (readable even for kernel threads, since it's the kernel's own short process name). This is documented in depth in `IMPLEMENTATION.md`.

## 8. Design Decisions

- **No database.** Both features operate on transient, in-memory data (user-entered process sets; live OS process snapshots) with no requirement to persist across sessions. Adding a DB would have introduced schema/connection management overhead with no corresponding use case — this was evaluated and explicitly rejected early in planning.
- **No dark mode, no pure light mode.** The UI uses a dimmed neutral palette (`#E4E4E0` background) with a single muted accent color, flat 1px borders instead of drop shadows, and no gradient fills — chosen specifically to avoid both eye-strain extremes and the visual signature of generic AI-generated UI.
- **Inline validation over modal dialogs** for routine input mistakes (e.g. non-numeric burst time) — a red inline label is far less disruptive than a popup for something the user will likely fix in seconds. Modal confirmation is reserved for the one genuinely irreversible action in the app: killing a real OS process.

## 9. Testing

8 JUnit 5 unit tests cover all four scheduling algorithms' time-metric calculations against hand-verified expected values, including two edge cases for Round Robin (oversized quantum, invalid quantum) and a shared single-process sanity check across all four algorithms. All scheduling logic is pure (no JavaFX dependency), so it runs headlessly under `mvn test` with no display required.

UI behavior (table updates, button wiring, theme rendering) was verified by repeated real launches of the application (`mvn javafx:run`) against an active X display and inspection of runtime/CSS error output, since no GUI automation tooling was available in the development environment.

## 10. Results

- All four algorithms produce metrics matching hand-calculated values for every test case, including the textbook SJF example (arrival/burst pairs (0,7),(2,4),(4,1),(5,4)) where execution order diverges from arrival order.
- The Process Monitor correctly displays real process names for user-owned and other-user processes alike after the `commandLine()`/`comm` fallback fix, and correctly labels kernel threads by their kernel-assigned short name instead of showing blank data.
- Killing a process sends a real `SIGTERM` and is confirmed removed from the table on the next 3-second poll; the disposable test-process feature provides a safe, clearly-labeled target for this without risk to system processes.

## 11. Limitations

- CPU usage is shown as cumulative time, not instantaneous percentage (would require two timed samples and a delta calculation — deferred as out of scope).
- SJF and Priority scheduling are implemented non-preemptively only; preemptive variants (SRTF, preemptive priority) were not requested and are not implemented.
- The simulator does not persist process sets between app restarts (by design — see Section 8).

## 12. Conclusion

SchedViz meets its stated objectives: it provides a working, testable implementation of four canonical CPU scheduling algorithms with accurate metric computation and visual Gantt output, alongside a genuinely functional live process monitor built entirely on standard Java APIs with no native dependencies. The one significant bug encountered (Process Monitor command names) was root-caused to a specific, well-understood Linux kernel permission mechanism rather than an application logic error, and was resolved with a layered fallback that also improved correctness for kernel threads — a case the original naive implementation hadn't accounted for at all.
