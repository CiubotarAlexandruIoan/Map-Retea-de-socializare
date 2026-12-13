package controller;

import domain.User;
import exceptions.SocialNetworkException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import service.FriendshipService;
import util.paging.Page;

import java.util.List;
import java.util.Objects;

/**
 * Controller of the paged table with the friends of the current user (the user selected in the main window).
 */
public class FriendsController {
    @FXML
    private Label titleLabel;
    @FXML
    private TableView<User> friendsTable;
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
    private Button removeButton;
    @FXML
    private Label pageLabel;

    private final ObservableList<User> friends = FXCollections.observableArrayList();
    private final PageNavigation navigation = new PageNavigation();
    private FriendshipService friendshipService;
    private int pageSize;
    private User currentUser;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        friendsTable.setItems(friends);
        removeButton.disableProperty().bind(friendsTable.getSelectionModel().selectedItemProperty().isNull());
        refreshControls();
    }

    /**
     * Gives the controller its service.
     *
     * @param friendshipService the service that returns the pages of friends
     * @param pageSize          the number of friends on a page
     */
    public void setService(FriendshipService friendshipService, int pageSize) {
        this.friendshipService = friendshipService;
        this.pageSize = pageSize;
    }

    /**
     * Sets the current user and reloads the table. The page is kept if it is the same user as before.
     *
     * @param user the current user, or null if no user is selected
     */
    public void setUser(User user) {
        if (!Objects.equals(currentUser, user)) {
            navigation.reset();
        }
        currentUser = user;
        load();
    }

    @FXML
    private void onPrevious() {
        navigation.previous();
        load();
    }

    @FXML
    private void onNext() {
        navigation.next();
        load();
    }
    @FXML
    private void onRemove() {
        User friend = friendsTable.getSelectionModel().getSelectedItem();
        String question = "Stergeti prietenia dintre " + currentUser.getFirstName() + " " + currentUser.getLastName()
                + " si " + friend.getFirstName() + " " + friend.getLastName() + "?";
        if (!MessageAlert.confirm(friendsTable, question)) {
            return;
        }
        try {
            friendshipService.removeFriendship(currentUser.getId(), friend.getId());
        } catch (SocialNetworkException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(friendsTable, e.getMessage());
        }
    }

    private void load() {
        if (currentUser == null) {
            friends.clear();
            navigation.update(new Page<User>(List.of(), 0), pageSize);
        } else {
            try {
                Page<User> page = fetchPage();
                if (navigation.update(page, pageSize)) {
                    page = fetchPage();
                }
                friends.setAll(page.getElementsOnPage());
            } catch (SocialNetworkException | IllegalArgumentException e) {
                MessageAlert.showErrorMessage(friendsTable, e.getMessage());
            }
        }
        refreshControls();
    }

    private Page<User> fetchPage() {
        return friendshipService.getFriendsPage(currentUser.getId(), navigation.getPageNumber(), pageSize);
    }

    private void refreshControls() {
        titleLabel.setText(currentUser == null
                ? "Prietenii (selectati un utilizator)"
                : "Prietenii lui " + currentUser.getFirstName() + " " + currentUser.getLastName());
        pageLabel.setText(navigation.label());
        previousButton.setDisable(!navigation.hasPrevious());
        nextButton.setDisable(!navigation.hasNext());
    }
}