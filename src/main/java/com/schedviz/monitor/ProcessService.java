package com.schedviz.monitor;

import javafx.application.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class ProcessService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "process-monitor-poll");
        t.setDaemon(true);
        return t;
    });

    private ScheduledFuture<?> pollTask;

    public void start(Consumer<List<ProcessInfo>> onUpdate) {
        pollTask = executor.scheduleAtFixedRate(() -> {
            List<ProcessInfo> snapshot = ProcessHandle.allProcesses()
                    .map(ProcessService::toInfo)
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparingLong(ProcessInfo::getPid))
                    .toList();
            Platform.runLater(() -> onUpdate.accept(snapshot));
        }, 0, 3, TimeUnit.SECONDS);
    }

    public void stop() {
        if (pollTask != null) {
            pollTask.cancel(true);
        }
        executor.shutdownNow();
    }

    public boolean kill(long pid) {
        return ProcessHandle.of(pid).map(ProcessHandle::destroy).orElse(false);
    }

    private static final boolean IS_LINUX = System.getProperty("os.name", "").equalsIgnoreCase("Linux");

    private static ProcessInfo toInfo(ProcessHandle handle) {
        try {
            ProcessHandle.Info info = handle.info();
            String command = info.command()
                    .or(() -> info.commandLine().map(ProcessService::firstToken))
                    .map(ProcessService::shortName)
                    .or(() -> IS_LINUX ? readProcComm(handle.pid()) : Optional.empty())
                    .orElse("-");
            String user = info.user().orElse("-");
            String startTime = info.startInstant().map(TIME_FORMAT::format).orElse("-");
            String cpuTime = info.totalCpuDuration().map(ProcessService::formatDuration).orElse("-");
            return new ProcessInfo(handle.pid(), command, user, startTime, cpuTime);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Optional<String> readProcComm(long pid) {
        try {
            return Optional.of(Files.readString(Path.of("/proc/" + pid + "/comm")).strip());
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static String firstToken(String commandLine) {
        int space = commandLine.indexOf(' ');
        return space >= 0 ? commandLine.substring(0, space) : commandLine;
    }

    private static String shortName(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return slash >= 0 ? path.substring(slash + 1) : path;
    }

    private static String formatDuration(Duration duration) {
        long totalSeconds = duration.getSeconds();
        return String.format("%02d:%02d:%02d", totalSeconds / 3600, (totalSeconds % 3600) / 60, totalSeconds % 60);
    }
}
