package controller;

import domain.User;
import exceptions.SocialNetworkException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import service.FriendRequestService;
import service.FriendshipService;
import service.UserService;
import util.observer.Observer;
import util.paging.Page;

import java.io.IOException;

/**
 * Controller of the main window: the paged table of users (add, edit, delete). The selected user is the
 * current user: his friends and his friend requests are shown by the two included controllers.
 * It is the {@link Observer} of the three services and reloads everything when one of them changes.
 */
public class MainController implements Observer {
    @FXML
    private TableView<User> usersTable;
    @FXML
    private TableColumn<User, Long> idColumn;
    @FXML
    private TableColumn<User, String> firstNameColumn;
    @FXML
    private TableColumn<User, String> lastNameColumn;
    @FXML
    private Button previousButton;
    @FXML
    private Button nextButton;
    @FXML
    private Label pageLabel;
    @FXML
    private Button editButton;
    @FXML
    private Button deleteButton;
    // injected by <fx:include fx:id="friends"> and <fx:include fx:id="requests"> (fx:id + "Controller")
    @FXML
    private FriendsController friendsController;
    @FXML
    private FriendRequestsController requestsController;

    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final PageNavigation navigation = new PageNavigation();
    private UserService userService;
    private int pageSize;
    // true while the table is being refilled: the selection is cleared and restored, and that must not reload the details
    private boolean reloading = false;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        usersTable.setItems(users);

        var noSelection = usersTable.getSelectionModel().selectedItemProperty().isNull();
        editButton.disableProperty().bind(noSelection);
        deleteButton.disableProperty().bind(noSelection);
        usersTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldUser, newUser) -> {
                    if (!reloading) {
                        showDetailsOf(newUser);
                    }
                });
    }

    /**
     * Gives the controllers their services, registers this controller as observer of the services and
     * loads the first page of users.
     *
     * @param userService       the service for users
     * @param friendshipService the service for friendships
     * @param requestService    the service for friend requests
     * @param pageSize          the number of elements on a page
     */
    public void setServices(UserService userService, FriendshipService friendshipService,
                            FriendRequestService requestService, int pageSize) {
        this.userService = userService;
        this.pageSize = pageSize;
        friendsController.setService(friendshipService, pageSize);
        requestsController.setServices(requestService, userService);
        userService.addObserver(this);
        friendshipService.addObserver(this);
        requestService.addObserver(this);
        loadUsers();
    }

    /**
     * Reloads the page of users (keeping the selected user, if he still exists) and the details of the
     * selected user. Called by the services after every change.
     */
    @Override
    public void update() {
        loadUsers();
    }

    @FXML
    private void onPrevious() {
        navigation.previous();
        loadUsers();
    }

    @FXML
    private void onNext() {
        navigation.next();
        loadUsers();
    }

    @FXML
    private void onAdd() {
        openEditWindow(null, "Adaugare utilizator");
    }

    @FXML
    private void onEdit() {
        openEditWindow(usersTable.getSelectionModel().getSelectedItem(), "Modificare utilizator");
    }

    @FXML
    private void onDelete() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        String question = "Stergeti utilizatorul " + selected.getId() + " - " + selected.getFirstName()
                + " " + selected.getLastName() + " (si prieteniile / cererile lui)?";
        if (!MessageAlert.confirm(usersTable, question)) {
            return;
        }
        try {
            userService.removeUser(selected.getId());
        } catch (SocialNetworkException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(usersTable, e.getMessage());
        }
    }

    private void openEditWindow(User user, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/edit-user-view.fxml"));
            Stage dialog = new Stage();
            dialog.setScene(new Scene(loader.load()));
            dialog.setTitle(title);
            dialog.initOwner(usersTable.getScene().getWindow());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setResizable(false);
            EditUserController controller = loader.getController();
            controller.setService(userService, user);
            dialog.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(usersTable, "Fereastra nu poate fi deschisa: " + e.getMessage());
        }
    }

    private void loadUsers() {
        reloading = true;
        try {
            User selected = usersTable.getSelectionModel().getSelectedItem();
            Page<User> page = userService.getUsersPage(navigation.getPageNumber(), pageSize);
            if (navigation.update(page, pageSize)) {
                page = userService.getUsersPage(navigation.getPageNumber(), pageSize);
            }
            users.setAll(page.getElementsOnPage());
            users.stream()
                    .filter(user -> user.equals(selected))
                    .findFirst()
                    .ifPresent(usersTable.getSelectionModel()::select);
        } catch (SocialNetworkException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(usersTable, e.getMessage());
        } finally {
            reloading = false;
        }
        pageLabel.setText(navigation.label());
        previousButton.setDisable(!navigation.hasPrevious());
        nextButton.setDisable(!navigation.hasNext());
        showDetailsOf(usersTable.getSelectionModel().getSelectedItem());
    }

    private void showDetailsOf(User user) {
        friendsController.setUser(user);
        requestsController.setUser(user);
    }
}