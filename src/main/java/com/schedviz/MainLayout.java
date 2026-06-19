package com.schedviz;

import com.schedviz.monitor.ProcessMonitorView;
import com.schedviz.simulator.SimulatorView;
import javafx.scene.Parent;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

public class MainLayout {

    private final TabPane root;

    public MainLayout() {
        Tab simulatorTab = new Tab("Scheduler Simulator", new SimulatorView().getRoot());
        simulatorTab.setClosable(false);

        Tab monitorTab = new Tab("Process Monitor", new ProcessMonitorView().getRoot());
        monitorTab.setClosable(false);

        root = new TabPane(simulatorTab, monitorTab);
    }

    public Parent getRoot() {
        return root;
    }
}
