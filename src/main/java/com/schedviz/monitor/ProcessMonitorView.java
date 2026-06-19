package com.schedviz.monitor;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class ProcessMonitorView {

    private final VBox root;
    private final ObservableList<ProcessInfo> rows = FXCollections.observableArrayList();
    private final ProcessService processService = new ProcessService();
    private final Label statusLabel = new Label("Watching processes (refreshes every 3s)");
    private final Label testProcessError = new Label();

    private final Map<Long, String> testProcessLabels = new ConcurrentHashMap<>();
    private final List<java.lang.Process> spawnedProcesses = new CopyOnWriteArrayList<>();

    public ProcessMonitorView() {
        TableView<ProcessInfo> table = new TableView<>(rows);

        TableColumn<ProcessInfo, Number> pidCol = new TableColumn<>("PID");
        pidCol.setCellValueFactory(new PropertyValueFactory<>("pid"));

        TableColumn<ProcessInfo, String> commandCol = new TableColumn<>("Command");
        commandCol.setCellValueFactory(new PropertyValueFactory<>("command"));
        commandCol.setPrefWidth(220);

        TableColumn<ProcessInfo, String> userCol = new TableColumn<>("User");
        userCol.setCellValueFactory(new PropertyValueFactory<>("user"));

        TableColumn<ProcessInfo, String> startCol = new TableColumn<>("Started");
        startCol.setCellValueFactory(new PropertyValueFactory<>("startTime"));

        TableColumn<ProcessInfo, String> cpuCol = new TableColumn<>("CPU Time");
        cpuCol.setCellValueFactory(new PropertyValueFactory<>("cpuTime"));

        TableColumn<ProcessInfo, Void> killCol = new TableColumn<>("");
        killCol.setCellFactory(col -> new TableCell<>() {
            private final Button killButton = new Button("Kill");
            {
                killButton.setOnAction(e -> onKill(getTableView().getItems().get(getIndex())));
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : killButton);
            }
        });

        table.getColumns().setAll(List.of(pidCol, commandCol, userCol, startCol, cpuCol, killCol));
        table.setPrefHeight(520);

        TextField testNameField = new TextField();
        testNameField.setPromptText("Process name");
        testNameField.setPrefWidth(160);

        Button createButton = new Button("Create Test Process");
        createButton.setOnAction(e -> onCreateTestProcess(testNameField));

        HBox createRow = new HBox(8, testNameField, createButton);
        createRow.setAlignment(Pos.CENTER_LEFT);

        testProcessError.setStyle("-fx-text-fill: #C92A2A;");
        testProcessError.setManaged(false);
        testProcessError.setVisible(false);

        root = new VBox(8, statusLabel, createRow, testProcessError, table);
        root.setPadding(new Insets(16));

        processService.start(snapshot -> {
            testProcessLabels.keySet().retainAll(
                    snapshot.stream().map(ProcessInfo::getPid).collect(java.util.stream.Collectors.toSet()));

            List<ProcessInfo> displayed = snapshot.stream().map(this::applyTestLabel).toList();
            rows.setAll(displayed);
            statusLabel.setText("Watching " + displayed.size() + " processes (refreshes every 3s)");
        });

        root.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.windowProperty().addListener((o, oldWindow, newWindow) -> {
                    if (newWindow != null) {
                        newWindow.setOnHidden(e -> {
                            processService.stop();
                            spawnedProcesses.forEach(java.lang.Process::destroy);
                        });
                    }
                });
            }
        });
    }

    private ProcessInfo applyTestLabel(ProcessInfo info) {
        String label = testProcessLabels.get(info.getPid());
        if (label == null) {
            return info;
        }
        return new ProcessInfo(info.getPid(), label + " (test)", info.getUser(), info.getStartTime(), info.getCpuTime());
    }

    private void onCreateTestProcess(TextField nameField) {
        String label = nameField.getText().isBlank() ? "test-process" : nameField.getText().trim();
        try {
            String javaBin = System.getProperty("java.home") + File.separator + "bin" + File.separator
                    + (System.getProperty("os.name", "").toLowerCase().contains("win") ? "javaw.exe" : "java");
            java.lang.Process process = new ProcessBuilder(
                    javaBin, "-cp", System.getProperty("java.class.path"), SleepWorker.class.getName())
                    .start();
            testProcessLabels.put(process.pid(), label);
            spawnedProcesses.add(process);
            nameField.clear();
            testProcessError.setManaged(false);
            testProcessError.setVisible(false);
        } catch (IOException e) {
            testProcessError.setText("Could not create test process: " + e.getMessage());
            testProcessError.setManaged(true);
            testProcessError.setVisible(true);
        }
    }

    private void onKill(ProcessInfo info) {
        Alert confirm = new Alert(AlertType.CONFIRMATION,
                "Kill process \"" + info.getCommand() + "\" (PID " + info.getPid() + ")?");
        confirm.setHeaderText(null);
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            boolean killed = processService.kill(info.getPid());
            if (!killed) {
                Alert error = new Alert(AlertType.WARNING, "Could not kill PID " + info.getPid() + ".");
                error.setHeaderText(null);
                error.showAndWait();
            }
        }
    }

    public Parent getRoot() {
        return root;
    }
}
