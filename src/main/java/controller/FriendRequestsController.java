package controller;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import exceptions.SocialNetworkException;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.TableCell;
import java.time.format.DateTimeFormatter;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import service.FriendRequestService;
import service.UserService;


import java.time.LocalDateTime;

/**
 * Controller of the friend requests of the current user (the user selected in the main window): the requests
 * received (with Approve / Reject) and the sending of a new request to another user.
 */
public class FriendRequestsController {
    @FXML
    private Label titleLabel;
    @FXML
    private TableView<FriendRequest> requestsTable;
    @FXML
    private TableColumn<FriendRequest, Long> idColumn;
    @FXML
    private TableColumn<FriendRequest, Long> fromColumn;
    @FXML
    private TableColumn<FriendRequest, FriendRequestStatus> statusColumn;
    @FXML
    private TableColumn<FriendRequest, LocalDateTime> dateColumn;
    @FXML
    private Button approveButton;
    @FXML
    private Button rejectButton;
    @FXML
    private ComboBox<User> recipientBox;
    @FXML
    private Button sendButton;

    private final ObservableList<FriendRequest> requests = FXCollections.observableArrayList();
    private FriendRequestService requestService;
    private UserService userService;
    private final ObjectProperty<User> currentUser = new SimpleObjectProperty<>();
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        fromColumn.setCellValueFactory(new PropertyValueFactory<>("from"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        dateColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : DATE_FORMAT.format(date));
            }
        });
        requestsTable.setItems(requests);

        // only a PENDING request can be answered
        var notAnswerable = Bindings.createBooleanBinding(() -> {
            FriendRequest selected = requestsTable.getSelectionModel().getSelectedItem();
            return selected == null || selected.getStatus() != FriendRequestStatus.PENDING;
        }, requestsTable.getSelectionModel().selectedItemProperty());
        approveButton.disableProperty().bind(notAnswerable);
        rejectButton.disableProperty().bind(notAnswerable);

        recipientBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(User user) {
                return user == null ? "" : user.getId() + " - " + user.getFirstName() + " " + user.getLastName();
            }

            @Override
            public User fromString(String text) {
                return null; // the box is not editable
            }
        });
        sendButton.disableProperty().bind(Bindings.createBooleanBinding(
                () -> currentUser.get() == null || recipientBox.getValue() == null,
                currentUser, recipientBox.valueProperty()));
    }

    /**
     * Gives the controller its services.
     *
     * @param requestService the service for friend requests
     * @param userService    the service that returns the users the request can be sent to
     */
    public void setServices(FriendRequestService requestService, UserService userService) {
        this.requestService = requestService;
        this.userService = userService;
    }

    /**
     * Sets the current user and reloads the received requests and the list of possible recipients.
     *
     * @param user the current user, or null if no user is selected
     */
    public void setUser(User user) {
        currentUser.set(user);
        reload();
    }

    /** Reloads the requests of the current user (called by the main controller when something changed). */
    public void reload() {
        User user = currentUser.get();
        titleLabel.setText(user == null
                ? "Cereri primite (selectati un utilizator)"
                : "Cereri primite de " + user.getFirstName() + " " + user.getLastName());
        if (user == null) {
            requests.clear();
            recipientBox.getItems().clear();
            return;
        }
        try {
            requests.setAll(requestService.getReceivedRequests(user.getId()));
            User chosen = recipientBox.getValue();
            recipientBox.getItems().setAll(userService.getAllUsers());
            recipientBox.getItems().stream()
                    .filter(candidate -> candidate.equals(chosen))
                    .findFirst()
                    .ifPresent(recipientBox::setValue);
        } catch (SocialNetworkException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(requestsTable, e.getMessage());
        }
    }

    @FXML
    private void onSend() {
        try {
            requestService.sendRequest(currentUser.get().getId(), recipientBox.getValue().getId());
            MessageAlert.showMessage(requestsTable, "Cerere trimisa",
                    "Cererea a fost trimisa; utilizatorul invitat trebuie sa o accepte.");
        } catch (SocialNetworkException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(requestsTable, e.getMessage());
        }
    }

    @FXML
    private void onApprove() {
        answer(true);
    }

    @FXML
    private void onReject() {
        answer(false);
    }

    private void answer(boolean approve) {
        FriendRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        try {
            if (approve) {
                requestService.approve(selected.getId(), currentUser.get().getId());
            } else {
                requestService.reject(selected.getId(), currentUser.get().getId());
            }
        } catch (SocialNetworkException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(requestsTable, e.getMessage());
        }
    }
}