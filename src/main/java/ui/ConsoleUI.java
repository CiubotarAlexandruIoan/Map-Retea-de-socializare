package ui;

import domain.Community;
import domain.Friendship;
import domain.User;
import domain.UserCriteria;
import exceptions.ServiceException;
import exceptions.SocialNetworkException;
import service.FriendshipService;
import service.NetworkService;
import service.UserService;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Console-based user interface: the menu options from Lab 3 (1-8), refactored to Java 8 Streams and
 * Method References, plus option 9 (update user) and option 10 (search users with {@link UserCriteria}).
 */
public class ConsoleUI {

    private final UserService userService;
    private final FriendshipService friendshipService;
    private final NetworkService networkService;
    private final Scanner scanner = new Scanner(System.in);
    private final Map<String, Runnable> actions = new LinkedHashMap<>();
    private final Map<String, Supplier<Predicate<User>>> searchCriteria = new LinkedHashMap<>();

    public ConsoleUI(UserService userService, FriendshipService friendshipService, NetworkService networkService) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.networkService = networkService;
        initActions();
        initSearchCriteria();
    }
    private void initActions() {
        actions.put("1", this::addUser);
        actions.put("2", this::removeUser);
        actions.put("3", this::addFriend);
        actions.put("4", this::removeFriend);
        actions.put("5", this::printNumberOfCommunities);
        actions.put("6", this::printMostSociableCommunity);
        actions.put("7", this::printUsers);
        actions.put("8", this::printFriendships);
        actions.put("9", this::updateUser);
        actions.put("10", this::searchUsers);
    }
    /**
     * The criteria of option 10. Each entry builds a {@link Predicate} (asking the console for the text it
     * needs); a new criterion is one more lambda here, the repository and the service stay unchanged.
     */
    private void initSearchCriteria() {
        searchCriteria.put("1", () -> UserCriteria.firstNameStartingWith(readLine("First name starts with: ").trim()));
        searchCriteria.put("2", () -> UserCriteria.lastNameStartingWith(readLine("Last name starts with: ").trim()));
        searchCriteria.put("3", () -> {
            String prefix = readLine("First or last name starts with: ").trim();
            return UserCriteria.firstNameStartingWith(prefix).or(UserCriteria.lastNameStartingWith(prefix));
        });
        searchCriteria.put("4", () -> UserCriteria.firstNameStartingWith(readLine("First name does NOT start with: ").trim()).negate());
        searchCriteria.put("5", () -> UserCriteria::hasShortLastName);
    }
    /**
     * Runs the interactive console loop using {@link Stream#generate} without classic loops.
     */
    public void run() {
        Stream.generate(() -> {
                    printMenu();
                    System.out.print("Option: ");
                    return scanner.hasNextLine() ? scanner.nextLine().trim() : "0";
                })
                .anyMatch(this::handleOption);
        System.out.println("Bye!");
    }
    private boolean handleOption(String option) {
        if ("0".equals(option)) {
            return true;
        }
        try {
            Optional.ofNullable(actions.get(option))
                    .ifPresentOrElse(
                            Runnable::run,
                            () -> System.out.println("Unknown option.")
                    );
        } catch (SocialNetworkException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Error: the id must be a number.");
        }
        return false;
    }
    private void printMenu() {
        System.out.println();
        System.out.println("1. Add user");
        System.out.println("2. Remove user");
        System.out.println("3. Add friend");
        System.out.println("4. Remove friend");
        System.out.println("5. Number of communities");
        System.out.println("6. Most sociable community");
        System.out.println("7. List users");
        System.out.println("8. List friendships");
        System.out.println("9. Update user");
        System.out.println("10. Search users");
        System.out.println("0. Exit");
    }
    private void addUser() {
        String firstName = readLine("First name: ");
        String lastName = readLine("Last name: ");
        User user = userService.addUser(firstName, lastName);
        System.out.println("Added user with id " + user.getId() + " (generated by the storage): "
                + user.getFirstName() + " " + user.getLastName());
    }
    private void updateUser() {
        Long id = readId("Id of the user to update: ");
        String firstName = readLine("New first name: ");
        String lastName = readLine("New last name: ");
        System.out.println("Updated " + describe(userService.updateUser(id, firstName, lastName)));
    }
    private void removeUser() {
        User user = userService.removeUser(readId("Id of the user to remove: "));
        System.out.println("Removed " + describe(user));
    }
    private void addFriend() {
        Long first = readId("Id of the first user: ");
        Long second = readId("Id of the second user: ");
        friendshipService.addFriendship(first, second);
        System.out.println("Users " + first + " and " + second + " are now friends.");
    }
    private void removeFriend() {
        Long first = readId("Id of the first user: ");
        Long second = readId("Id of the second user: ");
        friendshipService.removeFriendship(first, second);
        System.out.println("Users " + first + " and " + second + " are no longer friends.");
    }
    private void printNumberOfCommunities() {
        System.out.println("Number of communities: " + networkService.numberOfCommunities());
    }
    private void printMostSociableCommunity() {
        List<Community> communities = networkService.mostSociableCommunities();
        if (communities.isEmpty()) {
            System.out.println("The network has no users.");
            return;
        }
        if (communities.size() > 1) {
            System.out.println(communities.size() + " communities share the longest path:");
        }
        communities.forEach(community -> {
            System.out.println("Most sociable community (longest path: " + community.getLongestPath()
                    + " friendships, " + community.size() + " users):");
            community.getMembers().stream()
                    .map(userService::getUser)
                    .map(u -> "  " + describe(u))
                    .forEach(System.out::println);
        });
    }
    private void printUsers() {
        Collection<User> users = userService.getAllUsers();
        if (users.isEmpty()) {
            System.out.println("There are no users.");
            return;
        }
        users.stream()
                .map(this::describe)
                .forEach(System.out::println);
    }
    private void printFriendships() {
        Collection<Friendship> friendships = friendshipService.getAllFriendships();
        if (friendships.isEmpty()) {
            System.out.println("There are no friendships.");
            return;
        }
        friendships.stream()
                .map(friendship -> describe(userService.getUser(friendship.getFirstUserId()))
                        + "  <->  " + describe(userService.getUser(friendship.getSecondUserId())))
                .forEach(System.out::println);
    }
    private void searchUsers() {
        System.out.println("Search users by:");
        System.out.println("  1. First name starts with");
        System.out.println("  2. Last name starts with");
        System.out.println("  3. First or last name starts with");
        System.out.println("  4. First name does not start with");
        System.out.println("  5. Short last name (at most 4 characters)");
        String choice = readLine("Criterion: ").trim();
        Predicate<User> criterion = Optional.ofNullable(searchCriteria.get(choice))
                .map(Supplier::get)
                .orElseThrow(() -> new ServiceException("Unknown criterion " + choice));
        List<User> found = userService.findUsers(criterion);
        if (found.isEmpty()) {
            System.out.println("No users found.");
            return;
        }
        found.stream()
                .map(this::describe)
                .forEach(System.out::println);
    }
    private String describe(User user) {
        return user.getId() + " - " + user.getFirstName() + " " + user.getLastName();
    }
    private Long readId(String prompt) {
        return Long.parseLong(readLine(prompt).trim());
    }
    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine() : "";
    }
}