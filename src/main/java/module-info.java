module lab7map {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    // StartApplication is created by JavaFX
    exports app to javafx.graphics;
    // @FXML fields and methods of the controllers are set by the FXMLLoader
    opens controller to javafx.fxml;
    // PropertyValueFactory reads the getters of the entities shown in the tables
    opens domain to javafx.base;
}