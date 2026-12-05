package johnseagull.jif;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

public class ErrorController {

    @FXML
    public TextArea stack;
    @FXML
    public Label info;

    public void fin(MouseEvent mouseEvent) {
        Platform.exit();
    }
    public void retry(MouseEvent mouseEvent) {


    }
}