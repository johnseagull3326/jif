module johnseagull.jif {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires javafx.swing;
    requires figmanager;
    requires java.logging;

    opens johnseagull.jif to javafx.fxml;
    exports johnseagull.jif;
}