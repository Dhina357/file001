package com.dhina.smartfile.desktop;

import com.dhina.smartfile.service.FileOrganizerService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

@Component
public class DesktopLauncher {
    private final FileOrganizerService organizer;
    private final TableView<FileOrganizerService.FileSuggestion> table = new TableView<>();
    private final Label folderLabel = new Label("No folder selected");
    private Path selectedFolder;

    public DesktopLauncher(FileOrganizerService organizer) { this.organizer = organizer; }

    public void show() {
        Stage stage = new Stage();
        stage.setTitle("SmartFile — File Organizer");
        Button choose = new Button("Choose Folder");
        Button scan = new Button("Scan Files");
        Button approve = new Button("Approve Selected Move");
        Button undo = new Button("Undo Latest Move");
        scan.setDisable(true);
        choose.setOnAction(e -> chooseFolder(stage, scan));
        scan.setOnAction(e -> scanFolder());
        approve.setOnAction(e -> approveSelected());
        undo.setOnAction(e -> undoLatest());
        TableColumn<FileOrganizerService.FileSuggestion, String> name = new TableColumn<>("File");
        name.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().fileName()));
        name.setPrefWidth(230);
        TableColumn<FileOrganizerService.FileSuggestion, String> category = new TableColumn<>("Suggested category");
        category.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().category()));
        category.setPrefWidth(150);
        TableColumn<FileOrganizerService.FileSuggestion, String> destination = new TableColumn<>("Destination");
        destination.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().destination()));
        destination.setPrefWidth(360);
        table.getColumns().addAll(name, category, destination);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        HBox actions = new HBox(10, choose, scan, approve, undo);
        VBox root = new VBox(12, new Label("Review suggestions before any file is moved."), actions, folderLabel, table);
        root.setPadding(new Insets(18));
        VBox.setVgrow(table, Priority.ALWAYS);
        stage.setScene(new Scene(root, 850, 560));
        stage.show();
    }

    private void chooseFolder(Stage stage, Button scan) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose a folder to organize");
        File selected = chooser.showDialog(stage);
        if (selected != null) {
            selectedFolder = selected.toPath().toAbsolutePath().normalize();
            folderLabel.setText(selectedFolder.toString());
            scan.setDisable(false);
            table.getItems().clear();
        }
    }

    private void scanFolder() {
        if (selectedFolder == null) return;
        try {
            List<FileOrganizerService.FileSuggestion> suggestions = organizer.scan(selectedFolder);
            table.getItems().setAll(suggestions);
        } catch (Exception ex) { showError("Could not scan folder", ex); }
    }

    private void approveSelected() {
        FileOrganizerService.FileSuggestion item = table.getSelectionModel().getSelectedItem();
        if (item == null) { info("Select a file first."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Move " + item.fileName() + " to " + item.destination() + "?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Confirm file move");
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        try {
            organizer.approve(item);
            scanFolder();
            info("File moved and recorded. You can undo the move.");
        } catch (Exception ex) { showError("Move was not completed", ex); }
    }

    private void undoLatest() {
        try { organizer.undoLatest(); scanFolder(); info("Latest move was undone."); }
        catch (Exception ex) { showError("Undo failed", ex); }
    }

    private void info(String message) { new Alert(Alert.AlertType.INFORMATION, message).showAndWait(); }
    private void showError(String title, Exception ex) {
        new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK).showAndWait();
    }
}
