package controller;

import domain.User;
import exceptions.SocialNetworkException;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import service.UserService;

/**
 * Controller of the window used both to add a user ({@code user == null}) and to edit one.
 */
public class EditUserController {
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;

    private UserService userService;
    private User user;

    /**
     * Gives the controller its service and the user to edit.
     *
     * @param userService the service that saves the user
     * @param user        the user to edit, or null to add a new user
     */
    public void setService(UserService userService, User user) {
        this.userService = userService;
        this.user = user;
        if (user != null) {
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
        }
    }

    @FXML
    private void onSave() {
        try {
            if (user == null) {
                userService.addUser(firstNameField.getText(), lastNameField.getText());
            } else {
                userService.updateUser(user.getId(), firstNameField.getText(), lastNameField.getText());
            }
            close();
        } catch (SocialNetworkException | IllegalArgumentException e) {
            // ValidationException, RepositoryException, ServiceException (all SocialNetworkException)
            // and IllegalArgumentException: the window stays open so the user can fix the data
            MessageAlert.showErrorMessage(firstNameField, e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) firstNameField.getScene().getWindow()).close();
    }
}