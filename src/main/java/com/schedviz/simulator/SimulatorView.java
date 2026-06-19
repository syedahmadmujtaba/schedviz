package com.schedviz.simulator;

import com.schedviz.simulator.algorithms.FCFS;
import com.schedviz.simulator.algorithms.PriorityScheduler;
import com.schedviz.simulator.algorithms.RoundRobin;
import com.schedviz.simulator.algorithms.Scheduler;
import com.schedviz.simulator.algorithms.SJF;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SimulatorView {

    private static final Color[] PALETTE = {
            Color.web("#5C7CFA"), Color.web("#94D82D"), Color.web("#FF922B"),
            Color.web("#E64980"), Color.web("#22B8CF"), Color.web("#BE4BDB")
    };
    private static final double PIXELS_PER_UNIT = 28;

    private final VBox root;
    private final ObservableList<Process> processes = FXCollections.observableArrayList();
    private int nextPid = 1;

    private final TextField nameField = new TextField();
    private final TextField arrivalField = new TextField();
    private final TextField burstField = new TextField();
    private final TextField priorityField = new TextField();
    private final ComboBox<String> algorithmCombo = new ComboBox<>(
            FXCollections.observableArrayList("FCFS", "SJF", "Priority", "Round Robin"));
    private final TextField quantumField = new TextField();

    private final TableView<Process> processTable = new TableView<>();
    private final TableView<Process> metricsTable = new TableView<>();
    private final HBox ganttBox = new HBox(2);
    private final Label avgLabel = new Label();
    private final Label formError = new Label();

    public SimulatorView() {
        root = new VBox(16);
        root.setPadding(new Insets(16));

        formError.setStyle("-fx-text-fill: #C92A2A;");
        formError.setManaged(false);
        formError.setVisible(false);

        root.getChildren().addAll(buildForm(), formError, buildProcessTable(), buildGanttSection(), buildMetricsSection());
    }

    private VBox buildForm() {
        nameField.setPromptText("Name");
        nameField.setPrefWidth(90);
        arrivalField.setPromptText("Arrival");
        arrivalField.setPrefWidth(70);
        burstField.setPromptText("Burst");
        burstField.setPrefWidth(70);
        priorityField.setPromptText("Priority");
        priorityField.setPrefWidth(70);

        Button addButton = new Button("Add Process");
        addButton.setDefaultButton(true);
        addButton.setOnAction(e -> onAddProcess());

        HBox inputRow = new HBox(8, nameField, arrivalField, burstField, priorityField, addButton);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        algorithmCombo.getSelectionModel().selectFirst();
        algorithmCombo.valueProperty().addListener((obs, old, val) ->
                quantumField.setDisable(!"Round Robin".equals(val)));

        quantumField.setPromptText("Quantum");
        quantumField.setPrefWidth(70);
        quantumField.setDisable(true);

        Button runButton = new Button("Run");
        runButton.setOnAction(e -> onRun());

        Button clearButton = new Button("Clear");
        clearButton.setOnAction(e -> onClear());

        HBox controlRow = new HBox(8, new Label("Algorithm:"), algorithmCombo, quantumField, runButton, clearButton);
        controlRow.setAlignment(Pos.CENTER_LEFT);

        VBox form = new VBox(8, inputRow, controlRow);
        return form;
    }

    private TableView<Process> buildProcessTable() {
        TableColumn<Process, Number> pidCol = new TableColumn<>("PID");
        pidCol.setCellValueFactory(new PropertyValueFactory<>("pid"));

        TableColumn<Process, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<Process, Number> arrivalCol = new TableColumn<>("Arrival");
        arrivalCol.setCellValueFactory(new PropertyValueFactory<>("arrivalTime"));

        TableColumn<Process, Number> burstCol = new TableColumn<>("Burst");
        burstCol.setCellValueFactory(new PropertyValueFactory<>("burstTime"));

        TableColumn<Process, Number> priorityCol = new TableColumn<>("Priority");
        priorityCol.setCellValueFactory(new PropertyValueFactory<>("priority"));

        TableColumn<Process, Void> removeCol = new TableColumn<>("");
        removeCol.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            private final Button removeButton = new Button("Remove");
            {
                removeButton.setOnAction(e -> processes.remove(getTableView().getItems().get(getIndex())));
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : removeButton);
            }
        });

        processTable.getColumns().setAll(List.of(pidCol, nameCol, arrivalCol, burstCol, priorityCol, removeCol));
        processTable.setItems(processes);
        processTable.setPrefHeight(160);
        return processTable;
    }

    private VBox buildGanttSection() {
        ganttBox.setAlignment(Pos.CENTER_LEFT);
        ganttBox.setPadding(new Insets(8));
        ScrollPane scrollPane = new ScrollPane(ganttBox);
        scrollPane.setFitToHeight(true);
        scrollPane.setPrefHeight(80);
        return new VBox(4, new Label("Gantt Chart"), scrollPane);
    }

    private VBox buildMetricsSection() {
        TableColumn<Process, Number> pidCol = new TableColumn<>("PID");
        pidCol.setCellValueFactory(new PropertyValueFactory<>("pid"));

        TableColumn<Process, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<Process, Number> waitCol = new TableColumn<>("Waiting Time");
        waitCol.setCellValueFactory(new PropertyValueFactory<>("waitingTime"));

        TableColumn<Process, Number> turnaroundCol = new TableColumn<>("Turnaround Time");
        turnaroundCol.setCellValueFactory(new PropertyValueFactory<>("turnaroundTime"));

        TableColumn<Process, Number> responseCol = new TableColumn<>("Response Time");
        responseCol.setCellValueFactory(new PropertyValueFactory<>("responseTime"));

        metricsTable.getColumns().setAll(List.of(pidCol, nameCol, waitCol, turnaroundCol, responseCol));
        metricsTable.setPrefHeight(160);

        avgLabel.setFont(Font.font("monospace", 13));
        return new VBox(4, new Label("Metrics"), metricsTable, avgLabel);
    }

    private void onAddProcess() {
        String name = nameField.getText().isBlank() ? "P" + nextPid : nameField.getText().trim();
        Integer arrival = parsePositiveOrZero(arrivalField.getText());
        Integer burst = parsePositive(burstField.getText());
        Integer priority = parsePositiveOrZero(priorityField.getText());

        if (arrival == null || burst == null || priority == null) {
            showError("Arrival/Priority must be whole numbers >= 0 and Burst must be a whole number > 0.");
            return;
        }

        clearError();
        processes.add(new Process(nextPid++, name, arrival, burst, priority));
        nameField.clear();
        arrivalField.clear();
        burstField.clear();
        priorityField.clear();
    }

    private void onRun() {
        if (processes.isEmpty()) {
            showError("Add at least one process before running.");
            return;
        }

        Scheduler scheduler = buildScheduler();
        if (scheduler == null) {
            return;
        }

        clearError();

        List<GanttBlock> blocks = scheduler.schedule(processes);
        renderGantt(blocks);
        metricsTable.setItems(processes);
        renderAverages();
    }

    private void onClear() {
        processes.clear();
        nextPid = 1;
        ganttBox.getChildren().clear();
        metricsTable.setItems(FXCollections.observableArrayList());
        avgLabel.setText("");
        nameField.clear();
        arrivalField.clear();
        burstField.clear();
        priorityField.clear();
        quantumField.clear();
        algorithmCombo.getSelectionModel().selectFirst();
        clearError();
    }

    private Scheduler buildScheduler() {
        String algorithm = algorithmCombo.getValue();
        if ("Round Robin".equals(algorithm)) {
            Integer quantum = parsePositive(quantumField.getText());
            if (quantum == null) {
                showError("Quantum must be a whole number > 0 for Round Robin.");
                return null;
            }
            return new RoundRobin(quantum);
        }
        return switch (algorithm) {
            case "FCFS" -> new FCFS();
            case "SJF" -> new SJF();
            case "Priority" -> new PriorityScheduler();
            default -> new FCFS();
        };
    }

    private void renderGantt(List<GanttBlock> blocks) {
        ganttBox.getChildren().clear();
        Map<String, Color> colorByName = new LinkedHashMap<>();

        for (GanttBlock block : blocks) {
            Color color = colorByName.computeIfAbsent(block.getProcessName(),
                    n -> PALETTE[colorByName.size() % PALETTE.length]);

            double width = Math.max(block.getDuration() * PIXELS_PER_UNIT, 30);
            Rectangle rect = new Rectangle(width, 44, color);
            rect.setArcWidth(2);
            rect.setArcHeight(2);

            Label label = new Label(block.getProcessName() + "\n" + block.getStart() + "-" + block.getEnd());
            label.setFont(Font.font("monospace", 11));
            label.setTextFill(Color.WHITE);

            StackPane cell = new StackPane(rect, label);
            ganttBox.getChildren().add(cell);
        }
    }

    private void renderAverages() {
        double avgWait = processes.stream().mapToInt(Process::getWaitingTime).average().orElse(0);
        double avgTurnaround = processes.stream().mapToInt(Process::getTurnaroundTime).average().orElse(0);
        double avgResponse = processes.stream().mapToInt(Process::getResponseTime).average().orElse(0);

        avgLabel.setText(String.format("Averages — Waiting: %.2f  Turnaround: %.2f  Response: %.2f",
                avgWait, avgTurnaround, avgResponse));
    }

    private Integer parsePositive(String text) {
        try {
            int value = Integer.parseInt(text.trim());
            return value > 0 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parsePositiveOrZero(String text) {
        if (text.isBlank()) {
            return 0;
        }
        try {
            int value = Integer.parseInt(text.trim());
            return value >= 0 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void showError(String message) {
        formError.setText(message);
        formError.setManaged(true);
        formError.setVisible(true);
    }

    private void clearError() {
        formError.setManaged(false);
        formError.setVisible(false);
    }

    public Parent getRoot() {
        return root;
    }
}
