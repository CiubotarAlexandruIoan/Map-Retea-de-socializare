import domain.Friendship;
import domain.Tuple;
import domain.User;
import domain.validators.FriendshipValidator;
import domain.validators.UserValidator;
import domain.validators.Validator;
import exceptions.SocialNetworkException;
import exceptions.ValidationException;
import repository.Repository;
import repository.RepositoryConfig;
import repository.RepositoryFactory;
import service.FriendshipService;
import service.NetworkService;
import service.UserService;
import ui.ConsoleUI;

/**
 * Application entry point.
 */
public class Main {
    public static void main(String[] args) {
        try {
            RepositoryConfig config = RepositoryConfig.load();
            RepositoryFactory factory = new RepositoryFactory(config);
            //Composing UserValidator with a new lambda validation rule via andThen (Requirement B.1)
            Validator<User> userValidator = new UserValidator().andThen(user -> {
                if (user.getFirstName().length() < 2 || user.getLastName().length() < 2) {
                   throw new ValidationException("Invalid user: first name and last name must have at least 2 characters");
                }
            });

            Repository<Long, User> userRepository = factory.createUserRepository(userValidator);
            Repository<Tuple<Long, Long>, Friendship> friendshipRepository =
                    factory.createFriendshipRepository(new FriendshipValidator());
            UserService userService = new UserService(userRepository, friendshipRepository);
            FriendshipService friendshipService = new FriendshipService(userRepository, friendshipRepository);
            NetworkService networkService = new NetworkService(userRepository, friendshipRepository);
            new ConsoleUI(userService, friendshipService, networkService, config.getPageSize()).run();
        } catch (SocialNetworkException e) {
            System.err.println("Cannot start the application: " + e.getMessage());
        }
    }
}