package johnseagull.jif;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.converter.IntegerStringConverter;
import johnseagull.figManager.FigManager;
import johnseagull.figManager.LogProvider;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

public class JifApplication extends Application {

    public Figs figs;
    public FigManager figManager;
    public LogProvider LOGGER = new LogProvider("JIF") {
        @Override
        public void info(String message) {
            System.out.println("\u001b[38;2;200;200;200m"+message+"\u001b[0m");
        }
        @Override
        public void warn(String message) {
            System.out.println("\u001b[38;2;200;200;150m"+message+"\u001b[0m]");
        }
        @Override
        public void error(String message) {
            System.out.println("\u001b[38;2;200;150;150m"+message+"\u001b[0m]");
        }
        @Override
        public void debug(String message) {
            System.out.println("\u001b[38;2;150;150;150m"+message+"\u001b[0m");
        }
    };


    public static Stage s;
    public List<List<Byte>> valueBuffer = new ArrayList<List<Byte>>();
    public List<List<Byte>> satBuffer = new ArrayList<>();
    public List<List<Byte>> hueBuffer = new ArrayList<List<Byte>>();

    public static StackPane root = new StackPane();

    public Canvas canvas;
    public Pane viewport;
    public Image image;

    public VBox controlsBackground;
    public GridPane controls;

    public ProgressBar progress;

    public static TextArea label;

    public GridPane settings;
    public TextField quality;
    public TextField cee;
    public TextField maxrle;

    public CheckBox aCEE;
    public CheckBox aSS;

    public Button encode;
    public Button decode;
    public Button export;
    public Button load;

    public TextField path;

    public static Label tooltip;


    private final AtomicBoolean redrawPending = new AtomicBoolean(false);


    public CheckBox ceeColor;

    private double lastMouseX;
    private double lastMouseY;

    private double scal_min = 0.1;
    private double scal_max = 10.0;
    private double zom = 1.1;

    private static String l;

    private final Scale canvasZom = new Scale(1, 1, 0, 0);

    private static void setTooltip(Node node, String t) {
        node.setOnMouseEntered(event -> {
            l = label.getText();
            label.setText(t);
        });
        node.setOnMouseExited(event -> {
            label.setText(l);
        });
    }



    @Override
    public void stop() throws Exception {
        figs.subsamplingFactor.value = Integer.parseInt(quality.getText());
        figs.closeEnoughEncodingFactor.value = Integer.parseInt(cee.getText());
        figs.maxRunLength.value = Integer.parseInt(maxrle.getText());
        figs.averagedSubsampling.value = aSS.isSelected();
        figs.averagedCloseEnoughEncoding.value = aCEE.isSelected();

        figManager.save("jif");


        super.stop();
    }

    @Override
    public void start(Stage stage) throws IOException {


        s = stage;
        root = new StackPane();
        Scene scene = new Scene(root, 1000, 600);
        stage.setMinWidth(1000);
        stage.setMinHeight(600);
        stage.setTitle("JIF encoder / decoder");


        boolean p = Boolean.getBoolean("app.portable");
        Path configDir;
        if (p) {
            configDir = Paths.get(System.getProperty("app.rootDir"));
        } else {
            configDir = Path.of(System.getenv("APPDATA"), "JIF");
        }
        Files.createDirectories(configDir);
        figManager = new FigManager();
        figs = new Figs();
        figManager.setLogger(LOGGER);
        figManager.setPath(configDir +"/");
        figManager.init("jif","5",figs);

        figs = (Figs) FigManager.FIGS;



        viewport = new Pane();
        viewport.setBackground(new Background(new BackgroundFill(Color.rgb(40,40,40), null, null)));

        canvas = new Canvas(2000, 2000);
        viewport.getChildren().add(canvas);
        root.getChildren().add(viewport);

        controlsBackground = new VBox(5);
        controlsBackground.setPrefHeight(150);
        controlsBackground.setMaxHeight(150);
        controlsBackground.setPadding(new Insets(5));
        controlsBackground.setBackground(new Background(new BackgroundFill(
                new LinearGradient(0, 1, 0, 0, true, CycleMethod.NO_CYCLE,
                        new Stop(0.8, Color.rgb(0,0,0,0.8)),
                        new Stop(1, Color.TRANSPARENT)),
                null, null)));

        progress = new ProgressBar();
        progress.setPrefHeight(20);
        progress.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        progress.setVisible(false);
        controlsBackground.getChildren().add(progress);

        controls = new GridPane();
        controls.setHgap(5);
        VBox.setVgrow(controls, Priority.ALWAYS);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(35);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        ColumnConstraints c3 = new ColumnConstraints();
        c3.setPercentWidth(15);
        RowConstraints row1 = new RowConstraints();
        row1.setPercentHeight(100);
        controls.getRowConstraints().add(row1);
        controls.getColumnConstraints().addAll(c1, c2, c3);

        label = new TextArea();
        label.setWrapText(true);
        label.setEditable(false);
        label.setFocusTraversable(false);
        label.setPrefSize(0, 0);
        label.setStyle("-fx-border-radius: 20; -fx-background-color: rgb(0,0,0,0.4); -fx-control-inner-background: rgb(0,0,0,0); -fx-background: transparent;");
        label.setText("JIF codec v5\nJavaFX interface v2\nFigManager v3\nReady");


        settings = new GridPane();
        settings.setHgap(10);
        settings.setVgap(5);
        settings.setPadding(new Insets( 5));
        settings.setBackground(new Background(new BackgroundFill(Color.rgb(0,0,0,0.4), null, null)));
        VBox.setVgrow(controls, Priority.ALWAYS);
        ColumnConstraints s1 = new ColumnConstraints();
        s1.setPercentWidth(15);
        ColumnConstraints s2 = new ColumnConstraints();
        s2.setPercentWidth(35);
        ColumnConstraints s3 = new ColumnConstraints();
        s3.setPercentWidth(5);
        ColumnConstraints s4 = new ColumnConstraints();
        s4.setPercentWidth(45);
        RowConstraints r1 = new RowConstraints();
        r1.setPercentHeight(33);

        settings.getRowConstraints().addAll(r1, r1, r1);
        settings.getColumnConstraints().addAll(s1, s2, s3, s4);

        quality = new TextField();
        quality.setPromptText("Subsampling");
        quality.setTextFormatter(new TextFormatter<>(new IntegerStringConverter()));
        quality.setText(String.valueOf(figs.subsamplingFactor.value));
        quality.setFocusTraversable(false);
        quality.setStyle("-fx-prompt-text-fill: rgb(200,200,200); -fx-background-color: rgb(0,0,0,0.4); -fx-control-inner-background: rgb(0,0,0,0); -fx-background: transparent;");

        Label qualityLabel = new Label("Subsampling Factor");
        setTooltip(qualityLabel, "Subsampling factor\n\nDivides the width and height of the chroma planes by [x]. Higher values will make color look blocky.");
        qualityLabel.setStyle("-fx-text-fill: rgb(200,200,200)");

        cee = new TextField();
        cee.setPromptText("Close Enough Encoding");
        cee.setText(String.valueOf(figs.closeEnoughEncodingFactor.value));
        cee.setFocusTraversable(false);
        cee.setStyle("-fx-prompt-text-fill: rgb(200,200,200); -fx-background-color: rgb(0,0,0,0.4); -fx-control-inner-background: rgb(0,0,0,0); -fx-background: transparent;");

        Label ceeLabel = new Label("Close Enough Encoding");
        setTooltip(ceeLabel, "Close Enough Encoding\n\nMerges pixels that are within close enough in color. Uses [x] as a threshold. Higher values start to smear the image.");
        ceeLabel.setStyle("-fx-text-fill: rgb(200,200,200)");

        maxrle = new TextField();
        maxrle.setPromptText("Max RLE");
        maxrle.setText(String.valueOf(figs.maxRunLength.value));
        maxrle.setFocusTraversable(false);
        maxrle.setStyle("-fx-prompt-text-fill: rgb(200,200,200); -fx-background-color: rgb(0,0,0,0.4); -fx-control-inner-background: rgb(0,0,0,0); -fx-background: transparent;");

        Label maxrleLabel = new Label("Max RLE length");
        setTooltip(maxrleLabel,"Max RLE Length\n\nSets the maximum length of RLE runs. Smaller values result in less blocking but use more space.");
        maxrleLabel.setStyle("-fx-text-fill: rgb(200,200,200)");

        aSS = new CheckBox();
        aSS.setSelected(figs.averagedSubsampling.value);
        Label aSSLabel = new Label("Averaged Subsampling");
        setTooltip(aSSLabel,"Averaged Subsampling\n\nUses the average value of a color block instead of the upper left value.");
        aSSLabel.setStyle("-fx-text-fill: rgb(200,200,200)");

        aCEE = new CheckBox();
        aCEE.setSelected(figs.averagedCloseEnoughEncoding.value);
        Label aCEELabel = new Label("Averaged CEE");
        setTooltip(aCEELabel,"Averaged Close Enough Encoding\n\nUses the average value of a run instead of the leading byte.");
        aCEELabel.setStyle("-fx-text-fill: rgb(200,200,200)");


        settings.add(quality,0,0);
        settings.add(qualityLabel,1,0);

        settings.add(cee,0,1);
        settings.add(ceeLabel,1,1);

        settings.add(maxrle,0,2);
        settings.add(maxrleLabel,1,2);

        settings.add(aSS,2,0);
        settings.add(aSSLabel,3,0);

        settings.add(aCEE,2,1);
        settings.add(aCEELabel,3,1);

        VBox buttons = new VBox(5);
        encode = new Button("Encode");
        encode.setStyle("-fx-background-color: rgb(0,0,0,0.4); -fx-text-fill: white");
        encode.setPrefWidth(Double.MAX_VALUE);
        encode.setPrefHeight(40);
        encode.setOnMouseClicked(this::onEncodeClick);

        export = new Button("Export .BMP");
        export.setStyle("-fx-background-color: rgb(0,0,0,0.4); -fx-text-fill: white");
        export.setPrefWidth(Double.MAX_VALUE);
        export.setOnMouseClicked(this::onExport);

        load = new Button("Load");
        load.setStyle("-fx-background-color: rgb(0,0,0,0.4); -fx-text-fill: white");
        load.setPrefWidth(Double.MAX_VALUE);
        load.setOnMouseClicked(event -> {
            onLoadClick();
        });




        buttons.getChildren().addAll(encode,export,load);

        controls.add(buttons,2,0);
        controls.add(label, 0, 0);
        controls.add(settings, 1,0);

        controlsBackground.getChildren().add(controls);

        path =  new TextField();
        path.setPromptText("Paste file path or double click for file picker.");
        path.setFocusTraversable(false);
        path.setStyle("-fx-prompt-text-fill: rgb(200,200,200); -fx-background-color: rgb(0,0,0,0.4); -fx-control-inner-background: rgb(0,0,0,0); -fx-background: transparent;");
        path.setOnMouseClicked(mouseEvent -> {
            if(mouseEvent.getButton().equals(MouseButton.PRIMARY)){
                if(mouseEvent.getClickCount() == 2){
                    FileChooser fileChooser = new FileChooser();
                    fileChooser.setTitle("Open Resource File");
                    fileChooser.getExtensionFilters().addAll(
                            new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.webp","*.jpeg","*.bmp","*.jif")
                    );
                    if (!figs.lastPath.value.isBlank()) {
                        fileChooser.setInitialDirectory(new File(figs.lastPath.value));
                    }
                    File selectedFile = fileChooser.showOpenDialog(stage);
                    if (selectedFile != null) {
                        figs.lastPath.value = selectedFile.getParentFile().toString();
                        figManager.save("jif");
                        path.setText(selectedFile.getAbsolutePath());
                        onLoadClick();
                    }
                }
            }
        });

        controlsBackground.getChildren().add(path);

        StackPane.setAlignment(controlsBackground, Pos.BOTTOM_CENTER);
        root.getChildren().add(controlsBackground);

        tooltip = new Label();
        tooltip.setMouseTransparent(true);
        tooltip.setTextFill(Color.rgb(200,200,200));
        tooltip.setBackground(new Background(new BackgroundFill(Color.rgb(0,0,0,0.5), null, null)));
        tooltip.setPadding(new Insets(5));
        tooltip.setManaged(false);
        root.getChildren().add(tooltip);

        Pane firstTime = new Pane();
        firstTime.setBackground(new Background(new BackgroundFill(Color.rgb(0,0,0,0.5), null, null)));

        Label firstTimeLabel = new Label("Welcome to JIF!\n\nJIF (JohnSeagull Image Format) is an experimental image codec that supports various levels of compression. Things are still being worked out so expect some stuff to not work or work in an odd way.\n\nThat's all! Click anywhere to exit this prompt.");
        firstTimeLabel.setStyle("-fx-text-fill: white; -fx-background-color: rgb(0,0,0,0.5);");
        firstTimeLabel.setPadding(new Insets(25));
        firstTimeLabel.setWrapText(true);
        firstTimeLabel.setPrefSize(scene.getWidth()-400,scene.getHeight()-400);
        firstTimeLabel.relocate(200,200);
        firstTimeLabel.setMouseTransparent(true);
        firstTime.setVisible(figs.firstTime.value);
        firstTime.setOnMouseClicked(event -> {
            figs.firstTime.value = !figs.firstTime.value;
            firstTime.setVisible(figs.firstTime.value);
        });

        firstTime.getChildren().add(firstTimeLabel);


        root.getChildren().add(firstTime);
        root.setAlignment(Pos.CENTER);

        stage.setScene(scene);
        stage.show();
        initialize();


    }



    public void initialize() {
        setupZoom();
        setupPanning();
        canvas.getTransforms().add(canvasZom);
    }
    private void setupPanning() {
        Rectangle clipRect = new Rectangle();
        clipRect.widthProperty().bind(viewport.widthProperty());
        clipRect.heightProperty().bind(viewport.heightProperty());
        viewport.setClip(clipRect);

        viewport.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.isPrimaryButtonDown()) {
                lastMouseX = event.getSceneX();
                lastMouseY = event.getSceneY();
            }
        });

        viewport.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {
            if (event.isPrimaryButtonDown()) {
                canvas.setTranslateX(canvas.getTranslateX() + event.getSceneX() - lastMouseX);
                canvas.setTranslateY(canvas.getTranslateY() + event.getSceneY() - lastMouseY);
                lastMouseX = event.getSceneX();
                lastMouseY = event.getSceneY();
                event.consume();
            }
        });
    }

    private void setupZoom() {
        viewport.addEventFilter(ScrollEvent.SCROLL, event -> {
            if (event.getDeltaY() == 0) return;
            Point2D c = canvas.sceneToLocal(event.getSceneX(), event.getSceneY());

            double factor = Math.pow(1.0015, event.getDeltaY());
            zom = Math.clamp(zom * factor, scal_min, scal_max);
            canvasZom.setX(zom);
            canvasZom.setY(zom);

            Point2D after = canvas.localToScene(c);
            canvas.setTranslateX(canvas.getTranslateX() + event.getSceneX() - after.getX());
            canvas.setTranslateY(canvas.getTranslateY() + event.getSceneY() - after.getY());

            event.consume();


        });
    }


    @FXML
    protected void onLoadClick() {
        canvas.getGraphicsContext2D().clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        GraphicsContext gc = canvas.getGraphicsContext2D();

        if (path.getText().replace("\"", "").endsWith(".jif")) {
            onDecodeClick(path.getText().replace("\"", ""));
            return;
        }
        image = new Image("file:" + path.getText().replace("\"", ""));
        System.out.println("load image: " + path.getText().replace("\"", ""));
        draw(image);
        if (image.getWidth() == 0 || image.getHeight() == 0) {
            throwError(new Exception("Invalid Format"),"Occurred while loading file");
        }
    }

    public void onEncodeClick(MouseEvent mouseEvent) {

        if (image == null) return;
        int q;
        try {
            q = Integer.parseInt(quality.getText());
        } catch (NumberFormatException e) {
            System.out.println("Invalid quality");
            return;
        }
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        int c = 0;
        try {
            c = Integer.parseInt(cee.getText());
        } catch (NumberFormatException e) {
            e.printStackTrace();
        }
        canvas.getGraphicsContext2D().clearRect(0, 0, canvas.getWidth(), canvas.getHeight());
        int finalC = c;
        File source = new File(path.getText().replace("\"", ""));
        File out = new File(source.getParentFile(), source.getName().replaceFirst("\\.[^.]+$", "") + ".jif");;

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save JIF file");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("JIF", "*.jif")
        );

        fileChooser.setInitialDirectory(out.getParentFile());
        fileChooser.setInitialFileName(out.getName());
        File selectedFile = fileChooser.showSaveDialog(s);
        if (selectedFile != null) {
            out = new File(selectedFile.getParentFile(), selectedFile.getName());

            File finalOut = out;
            Task<Boolean> encode = new Task<>() {
                @Override
                protected Boolean call() throws Exception {
                    try (FileOutputStream fos = new FileOutputStream(finalOut)) {
                        fos.write(Jif.encode(SwingFXUtils.fromFXImage(image, null), w, h, q, aSS.isSelected(), finalC, aCEE.isSelected(), Integer.parseInt(maxrle.getText()), new Jif.CodecInterface() {
                            @Override
                            public void progressNumbers(int p, int pmax) {
                                updateProgress(p, pmax);
                            }
                            @Override
                            public void progressText(String m) {
                                updateMessage(m);
                            }
                            @Override
                            public void working(boolean w) {
                                updateValue(w);
                            }
                            @Override
                            public void canvasUpdate(BufferedImage img) {
                                requestDraw(SwingFXUtils.toFXImage(img, null));
                            }
                            @Override
                            public void error(Exception err, String extra) {
                                throwError(err, extra);
                            }
                            @Override
                            public void finish() {

                            }
                        }));
                    } catch (Exception ex) {
                        System.err.println("smth done messed up");
                        System.err.println(Arrays.toString(ex.getStackTrace()));
                        throwError(ex,"");
                    }
                    return null;
                }
            };
            label.textProperty().unbind();
            label.textProperty().bind(encode.messageProperty());
            progress.progressProperty().unbind();
            progress.progressProperty().bind(encode.progressProperty());
            progress.visibleProperty().unbind();
            progress.visibleProperty().bind(encode.valueProperty());
            new Thread(encode).start();
            encode.setOnSucceeded(event -> {
                String l = label.textProperty().get();
                label.textProperty().unbind();
                label.setText(l);
                progress.progressProperty().unbind();
                progress.visibleProperty().unbind();
                onDecodeClick(finalOut.getPath());
            });
        }



    }
    private void requestDraw(WritableImage temp) {
        if (redrawPending.compareAndSet(false, true)) {
            Platform.runLater(() -> {
                draw(temp);
                redrawPending.set(false);
            });
        }
    }

    private void draw(Image img) {
        if (img.getWidth() <= 0 || img.getHeight() <= 0) return;
        double scale = Math.min(1.0, Math.min(2000 / img.getWidth(), 2000 / img.getHeight()));
        double w = img.getWidth() * scale;
        double h = img.getHeight() * scale;

        canvas.setWidth(w);
        canvas.setHeight(h);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setImageSmoothing(false);
        gc.clearRect(0, 0, w, h);
        gc.drawImage(img, 0, 0, w, h);
    }

    public void e(KeyEvent keyEvent) {
        if (keyEvent.getCode() == KeyCode.F3) {
            throwError(new Exception("intentional crash"),"");
        }
    }

    public void throwError(Exception e, String extra) {
        List<String> titles = List.of(
                "Why did you do that",
                "Smth done messed up",
                "Fatal error.. or is it?",
                "Who dod that??",
                ":(",
                "Error i think",
                "To crash or not to crash",
                "spaghet ti-84+",
                "Well well well, deep subject",
                "Houston we have a problem",
                "Fatal error imo",
                "HAHAHAHAHHAHAAHAHAHAHAHA",
                "Funky error :]",
                "Oh come on",
                "But the code refused to work.",
                "These title texts are random",
                "*cue dramatic crash sound*",
                "A cat ate the code",
                "You encountered the Exception",
                " ",
                "the program did not program",
                "That's generally not very good...",
                "spaghetti mmm....."
        );
        valueBuffer.clear();
        hueBuffer.clear();
        satBuffer.clear();
        Platform.runLater(() -> {
            Stage stage = JifApplication.s;
            FXMLLoader fxmlLoader = new FXMLLoader(JifApplication.class.getResource("error.fxml"));
            try {

                Scene scene = new Scene(fxmlLoader.load(), 600, 500);
                stage.setMaxHeight(440);
                stage.setMaxWidth(520);
                stage.setMinHeight(440);
                stage.setMinWidth(520);
                ErrorController controller = fxmlLoader.getController();
                stage.setTitle(titles.get(ThreadLocalRandom.current().nextInt(0, titles.size() - 1)));
                stage.setScene(scene);
                stage.show();
                stage.setResizable(false);
                controller.stack.setText(e.getMessage() + "\n" + Arrays.toString(e.getStackTrace()));
                if (e instanceof IOException) {
                    controller.info.setText("I/O Error: Usually an error with missing or conflicting files");
                }
                if (e instanceof ArrayIndexOutOfBoundsException) {
                    controller.info.setText("Index out of bounds: Usually means a corrupt file or bad settings");
                }
                if (e.getMessage().equals("intentional crash")) {
                    controller.info.setText("Intentional crash: congrats you found a hidden debug thing");
                }
                if (e.getMessage().equals("Invalid Format")) {
                    controller.info.setText("Invalid Format: the file is not a valid JIF or other image file");
                }
                controller.info.setText(controller.info.getText() + "\n" + extra);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        });
    }

    public void onDecodeClick(String p) {

        valueBuffer.clear();
        hueBuffer.clear();
        satBuffer.clear();

        Task<Boolean> decode = new Task<>() {
            @Override
            protected Boolean call() throws IOException {
                try (FileInputStream fis = new FileInputStream(p)) {
                    byte[] rawFile = fis.readAllBytes();
                    System.out.println(Arrays.toString(rawFile));
                    BufferedImage decoded = Jif.decode(rawFile, new Jif.CodecInterface() {
                        @Override
                        public void progressNumbers(int p, int pmax) {
                            updateProgress(p, pmax);
                        }

                        @Override
                        public void progressText(String m) {
                            updateMessage(m);
                        }

                        @Override
                        public void working(boolean w) {
                            updateValue(w);
                        }

                        @Override
                        public void error(Exception err, String extra) {
                            throwError(err, extra);
                        }
                    });

                    Image newImage = SwingFXUtils.toFXImage(decoded, null);
                    Platform.runLater(() -> {
                        image = newImage;
                        draw(newImage);
                    });
                    updateValue(false);
                    return null;
                }
            }
        };
        label.textProperty().unbind();
        label.textProperty().bind(decode.messageProperty());
        progress.progressProperty().unbind();
        progress.progressProperty().bind(decode.progressProperty());
        progress.visibleProperty().unbind();
        progress.visibleProperty().bind(decode.valueProperty());
        new Thread(decode).start();
        decode.setOnSucceeded(event -> {
            String l = label.textProperty().get();
            label.textProperty().unbind();
            label.setText(l);
            progress.progressProperty().unbind();
            progress.visibleProperty().unbind();
        });
        valueBuffer.clear();
        hueBuffer.clear();
        satBuffer.clear();

    }

    public void onExport(MouseEvent mouseEvent) {
        try {
            int w = (int) image.getWidth();
            int h = (int) image.getHeight();
            BufferedImage bImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            PixelReader pr = image.getPixelReader();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    Color c = pr.getColor(x, y);

                    int rgb = ((int) Math.round(c.getRed() * 255) << 16)
                            | ((int) Math.round(c.getGreen() * 255) << 8)
                            | ((int) Math.round(c.getBlue() * 255));
                    bImage.setRGB(x, y, rgb);
                }
            }
            File source = new File(path.getText().replace("\"", ""));
            File out = new File(source.getParentFile(), source.getName().replaceFirst("\\.[^.]+$", "") + "_decoded.bmp");
            ImageIO.write(bImage, "bmp", out);
            System.out.println("Exported BMP to output.bmp");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
