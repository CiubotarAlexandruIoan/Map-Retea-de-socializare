package controller;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/**
 * Small helper that shows the message boxes of the application, so that the controllers do not build
 * {@link Alert}s themselves.
 */
public final class MessageAlert {
    private MessageAlert() {
    }

    /**
     * Shows an information message and waits until it is closed.
     *
     * @param owner the node of the window that owns the message, or null if there is no window yet
     * @param title the title of the message box
     * @param text  the message
     */
    public static void showMessage(Node owner, String title, String text) {
        show(owner, Alert.AlertType.INFORMATION, title, text).showAndWait();
    }

    /**
     * Shows an error message and waits until it is closed.
     *
     * @param owner the node of the window that owns the message, or null if there is no window yet
     * @param text  the message (the message of the exception, without stack trace)
     */
    public static void showErrorMessage(Node owner, String text) {
        show(owner, Alert.AlertType.ERROR, "Eroare", text).showAndWait();
    }

    /**
     * Asks the user to confirm an action.
     *
     * @param owner the node of the window that owns the question
     * @param text  the question
     * @return true if the user pressed Yes
     */
    public static boolean confirm(Node owner, String text) {
        Alert alert = show(owner, Alert.AlertType.CONFIRMATION, "Confirmare", text);
        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private static Alert show(Node owner, Alert.AlertType type, String title, String text) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(text);
        Window window = owner == null || owner.getScene() == null ? null : owner.getScene().getWindow();
        if (window != null) {
            alert.initOwner(window);
        }
        return alert;
    }
}