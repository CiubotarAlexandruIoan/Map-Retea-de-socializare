package app;

import controller.MainController;
import controller.MessageAlert;
import domain.FriendRequest;
import domain.Friendship;
import domain.Tuple;
import domain.User;
import domain.validators.FriendRequestValidator;
import domain.validators.FriendshipValidator;
import domain.validators.UserValidator;
import domain.validators.Validator;
import exceptions.SocialNetworkException;
import exceptions.ValidationException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.Repository;
import repository.RepositoryConfig;
import repository.RepositoryFactory;
import service.FriendRequestService;
import service.FriendshipService;
import service.UserService;

import java.io.IOException;

/**
 * Entry point of the JavaFX application. It builds the repositories (through the factory) and the services,
 * loads the main window and gives the services to its controller.
 */
public class StartApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        try {
            RepositoryConfig config = RepositoryConfig.load();
            RepositoryFactory factory = new RepositoryFactory(config);
            // UserValidator composed with a lambda rule via andThen (same rule as in the console version)
            Validator<User> userValidator = new UserValidator().andThen(user -> {
                if (user.getFirstName().length() < 2 || user.getLastName().length() < 2) {
                    throw new ValidationException("Invalid user: first name and last name must have at least 2 characters");
                }
            });
            Repository<Long, User> userRepository = factory.createUserRepository(userValidator);
            Repository<Tuple<Long, Long>, Friendship> friendshipRepository =
                    factory.createFriendshipRepository(new FriendshipValidator());
            Repository<Long, FriendRequest> requestRepository =
                    factory.createFriendRequestRepository(new FriendRequestValidator());

            UserService userService = new UserService(userRepository, friendshipRepository);
            FriendshipService friendshipService = new FriendshipService(userRepository, friendshipRepository);
            FriendRequestService requestService =
                    new FriendRequestService(requestRepository, userService, friendshipService);

            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("/view/main-view.fxml"));
            Scene scene = new Scene(loader.load());
            MainController controller = loader.getController();
            controller.setServices(userService, friendshipService, requestService, config.getPageSize());
            stage.setTitle("Retea de socializare");
            stage.setScene(scene);
            stage.show();
        } catch (SocialNetworkException e) {
            MessageAlert.showErrorMessage(null, "Aplicatia nu poate porni: " + e.getMessage());
            Platform.exit();
        }
    }

    /**
     * Starts the JavaFX application.
     *
     * @param args the command line arguments (not used)
     */
    public static void main(String[] args) {
        launch(args);
    }
}