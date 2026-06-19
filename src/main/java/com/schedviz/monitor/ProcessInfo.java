package com.schedviz.monitor;

public class ProcessInfo {

    private final long pid;
    private final String command;
    private final String user;
    private final String startTime;
    private final String cpuTime;

    public ProcessInfo(long pid, String command, String user, String startTime, String cpuTime) {
        this.pid = pid;
        this.command = command;
        this.user = user;
        this.startTime = startTime;
        this.cpuTime = cpuTime;
    }

    public long getPid() {
        return pid;
    }

    public String getCommand() {
        return command;
    }

    public String getUser() {
        return user;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getCpuTime() {
        return cpuTime;
    }
}
