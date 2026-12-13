Lab 7 - Social Network (JavaFX GUI, friend requests)

1. What changed compared to lab 6
- The console UI (ui/ConsoleUI, Main) is replaced by a JavaFX GUI. Everything else (domain, validators, repositories,
  paging, services, RepositoryFactory) is kept. The GUI needs repository.type=DATABASE (paging and friend requests).
- New: friend requests (FriendRequest), the table friend_requests, the Observer pattern, the controllers and the
  .fxml windows.

2. Setup
- Run schema.sql (lab 5), then friend_requests.sql in pgAdmin. demo_paging.sql (lab 6) adds 12 demo users.
- config.properties: repository.type=DATABASE, page.size=5 (copy config.example.properties).
- Run: ./gradlew run (main class app.StartApplication, module lab7map), or run StartApplication from IntelliJ.
- JavaFX: plugin org.openjfx.javafxplugin in build.gradle.kts (modules javafx.controls, javafx.fxml);
  src/main/java/module-info.java: requires javafx.controls, javafx.fxml, java.sql, org.postgresql.jdbc; opens controller
  to javafx.fxml (@FXML); opens domain to javafx.base (PropertyValueFactory); exports app to javafx.graphics.
  Because of module-info.java the old Main (default package) was removed; the entry point is app.StartApplication.
- The windows are in src/main/resources/view/*.fxml (main-view, friends-view, requests-view, edit-user-view).

3. Architecture (MVC + Observer)
- util.observer: Observer (update()), Observable (add/remove/notifyObservers), AbstractObservable (the list of observers).
- UserService, FriendshipService and FriendRequestService extend AbstractObservable and call notifyObservers() after
  every successful add / update / remove / send / approve / reject.
- StartApplication builds the repositories (RepositoryFactory) and the three services and gives them to MainController
  through setServices(...). Controllers call only services (no SQL).
- MainController is the Observer of the three services: on update() it reloads the page of users and keeps the selected
  user. The selected user is the current user: MainController gives him to FriendsController and
  FriendRequestsController (included in main-view.fxml with fx:include), which reload their tables.
- PageNavigation holds the current page and the text "Pagina x din y" for both paged tables (users, friends).
- MessageAlert (information / error / confirmation) is the only place that builds Alerts.

4. Friend requests
- FriendRequest(id, from, to, status, date); FriendRequestStatus = PENDING / APPROVED / REJECTED;
  FriendRequestValidator.
- friend_requests(id generated, from_id, to_id -> users(id) ON DELETE CASCADE, status CHECK, date), CHECK from_id <> to_id.
- FriendRequestDbRepository implements Repository<Long, FriendRequest> (JDBC, same style as UserDbRepository;
  update changes only the status). RepositoryFactory.createFriendRequestRepository (DATABASE only).
- Rules in FriendRequestService (ServiceException with a specific message):
  * sendRequest: both users exist; not to himself; not to an existing friend; not when a PENDING request exists between
    the two users in any direction (a REJECTED or APPROVED one does not block a new request);
  * approve / reject: only the recipient answers, only a PENDING request (so only once); approve saves the friendship
    (FriendshipService.addFriendship), then the status becomes APPROVED; reject only changes the status.
  * getReceivedRequests(userId): the requests received, newest first. FriendshipService.areFriends is new.

5. The GUI
- Main window: users table (ID, first name, last name) with Inapoi / Inainte and "Pagina x din y"; Adauga / Modifica /
  Sterge (Modifica and Sterge are disabled without a selection; Sterge asks for confirmation). Adauga / Modifica open
  edit-user-view.fxml in a separate modal window (EditUserController.setService(service, user), user == null for Adauga).
- Right side, for the selected user: his friends (paged) with "Sterge prieten" (asks for confirmation, removes the
  friendship), and the requests he received (id, from, status, date dd.MM.yyyy HH:mm) with Accepta / Respinge (enabled only
  for a PENDING request), and "Trimite cerere catre: [user] [Trimite]" which sends a request from the selected user.
  The invitation is accepted by selecting the invited user and pressing Accepta.

6. Exceptions
- Every controller catches SocialNetworkException (the parent of ValidationException, RepositoryException and
  ServiceException) | IllegalArgumentException and shows e.getMessage() with MessageAlert. No stack trace, no empty catch,
  no catch (Exception e). Startup errors (missing config, DB down, repository.type != DATABASE) are shown the same way.

7. Demo (checklist)
- Select user 1 (has 9 friends from demo_paging.sql); send a request to a user who is not his friend -> it appears at that
  user's requests as PENDING. Select the invited user -> Accepta: the friendship appears at both users (friends tables).
- Send another request and Respinge it: status REJECTED, no friendship.
- Send a request again while one is PENDING (also from the other user) -> error "already a pending friend request".
  Also try: to himself, to an existing friend. Answering a request twice is not possible from the GUI (the buttons are
  disabled for answered requests); answering as a user who is not the recipient is refused in the service.
- Sterge prieten removes a friendship; after that a new request between the two users is allowed again.
- pgAdmin: SELECT * FROM friend_requests ORDER BY id;  (statuses PENDING / APPROVED / REJECTED);
  SELECT * FROM friendships;  deleting a user removes his requests (ON DELETE CASCADE).git add readme.txt