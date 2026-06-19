package com.schedviz;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        MainLayout layout = new MainLayout();
        Scene scene = new Scene(layout.getRoot(), 1100, 720);
        scene.getStylesheets().add(getClass().getResource("/com/schedviz/styles/theme.css").toExternalForm());

        stage.setTitle("SchedViz");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
