Lab 6 - Social Network (paging)

1. Functional requirement
- The list of users (option 7) and the list of the friends of a user (new option 10) are shown page by page,
  with "page x of y" (in the console: "Users - page 1 of 3 (7 in total)") and the commands n (next), p (previous),
  q (quit).
- The page size comes from config.properties, key page.size (missing key = 5; a value <= 0 or one that is not a
  number gives a clear message at startup). config.example.properties contains the key.
- For MEMORY and FILE option 7 shows the whole list, as before; option 10 says that paging requires DATABASE.
- Kept from lab 5: option 9 (update user) and the search of users with UserCriteria, which is now option 11
  (option 10 is taken by the paged list of friends). Option 11 offers five criteria: first name starts with, last
  name starts with, first or last name starts with, first name does not start with, short last name (at most
  4 characters). Each criterion is a lambda that builds a Predicate<User>; the criteria are combined with or /
  negate, and the repository and the service stay unchanged (UserService.findUsers). UserCriteria again has
  lastNameStartingWith.

2. Paging (package util.paging)
- Pageable(pageNumber, pageSize): pages are counted from 0. The validation is in the constructor: pageNumber < 0
  or pageSize <= 0 -> IllegalArgumentException, so a wrong request never reaches the repository. getOffset()
  returns pageNumber * pageSize as a long (no overflow for large numbers).
- Page<E>(elementsOnPage, totalNumberOfElements): the list is unmodifiable; getTotalPages(pageSize) computes the
  number of pages (0 if there are no elements). In the model elementsOnPage was an Iterable; here it is a List so
  that the UI can use streams.
- PagingRepository<ID, E> extends Repository<ID, E>: Page<E> findAllOnPage(Pageable). The variant with Sort from
  the seminar is not required and was not done.
- FriendshipPagingRepository extends Repository<Tuple<Long,Long>, Friendship>:
  Page<User> findFriendsOnPage(Long, Pageable). A separate interface so that the service does not depend on the
  JDBC class (the same reason why PagingRepository exists).

3. The DB repositories
- UserDbRepository implements PagingRepository: SELECT ... FROM users ORDER BY id LIMIT ? OFFSET ?, plus
  SELECT count(*) FROM users, both on the SAME connection (try-with-resources). If total = 0 the page query is
  not sent anymore (as in the seminar). ORDER BY id is needed: without it the order of the pages is not
  guaranteed.
- FriendshipDbRepository.findFriendsOnPage(userId, pageable): A SINGLE SELECT with a JOIN, paged in SQL:
    SELECT u.id, u.first_name, u.last_name
    FROM friendships f JOIN users u ON u.id = CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END
    WHERE f.id1 = ? OR f.id2 = ?
    ORDER BY u.id LIMIT ? OFFSET ?
  CASE picks the "other end" of the friendship (a friendship is stored only once, with id1 < id2, so the user can
  be in either column). The total comes from a count(*) on the same connection, with the same condition
  (id1 = ? OR id2 = ?). Nothing is paged in Java; all the values are parameters (?).
- SQL errors go through JdbcSupport.translate, so "server stopped" and the other messages from lab 5 work here
  too. The only loop in the repository package remains JdbcSupport.mapAll (the rule from lab 4).

4. Service and UI
- UserService.getUsersPage(pageNumber, pageSize) and FriendshipService.getFriendsPage(userId, pageNumber,
  pageSize): they build the Pageable (so IllegalArgumentException for wrong values), check whether the repository
  supports paging (otherwise a ServiceException with a clear message), and getFriendsPage also checks that the
  user exists (ServiceException). A page after the last one returns an empty page with the correct total; a user
  without friends returns an empty page with total 0, and the UI prints "<id - name> has no friends.".
- ConsoleUI contains no SQL and does not know about LIMIT/OFFSET: it asks the service for pages. Every move
  (n / p) asks for the page again, so the number of pages is always current; if users were deleted meanwhile and
  the current page no longer exists, the UI goes back to the last existing page. IllegalArgumentException is not
  caught in the UI (programming error; page.size is already validated at startup).
- The navigation is written without classic loops (Stream.generate(...).anyMatch(...)), like the rest of
  ConsoleUI.

5. Other changes
- RepositoryConfig: new field pageSize (getPageSize()). Main passes it to ConsoleUI.
- ConsoleUI: option 11 (search users) restored from lab 5, with the criteria map (searchCriteria) and the method
  searchUsers; UserCriteria.lastNameStartingWith restored.
- demo_paging.sql: 12 users (Demo User01..12) and 9 friendships for the first one; the last 2 have no friends.
  The names contain digits, so they are inserted directly into the database (UserValidator would reject them from
  the application).
- The database schema was not changed (schema.sql stays the one from lab 5).

6. Demo (checklist)
- Run schema.sql, then demo_paging.sql in pgAdmin; in config.properties: repository.type=DATABASE, page.size=5.
- Option 7: 12 users = 3 pages (5 + 5 + 2); n, n, n (message "last page"), p, p, p (message "first page").
- Add 3 users (option 1), enter 7 again: 15 users = 3 pages; add one more: 4 pages. Delete users (option 2): the
  number of pages decreases.
- Option 10 with the id of the first demo user (9 friends = 2 pages); then with one of his friends (1 friend);
  then with one of the last two (no friends -> message); then with a non-existent id (error message).
- Option 11: criterion 1 with "Demo" lists the demo users; criterion 5 lists the users whose last name has at
  most 4 characters; an unknown criterion prints "Error: Unknown criterion ...".
- pgAdmin: the same queries with EXPLAIN show a single SELECT with a join and a Limit.
- repository.type=FILE or MEMORY: option 7 shows the whole list, option 10 explains that paging requires
  DATABASE; option 11 works for all three types.
- Checked during development: the queries (page, page after the last one, symmetric friendship, no friends) on
  PostgreSQL 16; the service and the UI navigation with in-memory test repositories (wrong values, empty page,
  number of pages after adding/deleting). The JDBC driver could not be downloaded in the development
  environment, so the JDBC classes themselves (UserDbRepository / FriendshipDbRepository) have to be run once on
  your side: ./gradlew run.