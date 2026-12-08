Laborator 5 - Retea de socializare (PostgreSQL / JDBC)

Pornit de la laboratorul 4 (readme-ul lui a ramas in readme_lab4.txt). Nu sunt cerinte functionale noi: aceleasi
functionalitati, cu datele in baza de date; la "Add user" aplicatia afiseaza id-ul primit de la stocare.

1. Baza de date
- Script: sql/schema.sql (baza socialnetwork; se poate rula de mai multe ori, nu sterge nimic).
  users(id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, first_name VARCHAR NOT NULL, last_name VARCHAR NOT NULL)
  friendships(id1, id2 BIGINT, friends_from TIMESTAMP NOT NULL, PRIMARY KEY (id1, id2), CHECK (id1 < id2)),
  id1 si id2 chei straine catre users(id). Friendship pastreaza deja id1 < id2 (min/max in constructor).
- Stergerea prieteniilor unui utilizator sters: ALEGERE = stergere explicita in service (UserService.removeUser),
  FARA ON DELETE CASCADE. Justificare:
  * aplicatia are trei tipuri de stocare (MEMORY, FILE, DATABASE); doar baza de date ar putea face cascada, iar
    fisierul si memoria au nevoie oricum de stergerea explicita. Regula "utilizatorul sters isi pierde prieteniile"
    ramane intr-un singur loc (service) si se comporta la fel pentru toate cele trei tipuri;
  * cheile straine raman ca plasa de siguranta: o stergere directa din pgAdmin a unui utilizator care are
    prietenii este refuzata (constrangere incalcata), nu lasa randuri orfane;
  * dezavantaj: stergerea prieteniilor si a utilizatorului sunt operatii separate, deci nu sunt atomice; daca se
    opreste serverul intre ele raman prietenii fara utilizatorul sters (se reia stergerea). Cu ON DELETE CASCADE
    ar fi atomic; ar fi urmatorul pas (tranzactie in service).

2. Repository-urile JDBC (UserDbRepository, FriendshipDbRepository)
- Implementeaza Repository<ID, E>. (In enunt apar ca UtilizatorDbRepository / PrietenieDbRepository; proiectul
  are numele in engleza din laboratorul 2.)
- Conexiunea: DriverManager.getConnection(url, user, password) cu parametrii primiti de la factory, deschisa pentru
  fiecare operatie. Connection, PreparedStatement si ResultSet sunt in try-with-resources (verificat: dupa un
  scenariu complet nu ramane nimic deschis).
- Toate interogarile sunt PreparedStatement cu ?; nicio valoare nu se concateneaza in SQL. Singurele siruri SQL
  construite din text sunt constante (lista de coloane).
- Id generat pentru User: INSERT fara coloana id, prepareStatement(sql, Statement.RETURN_GENERATED_KEYS),
  id-ul din getGeneratedKeys() se pune pe obiect cu setId; save cere id null pentru User (IllegalArgumentException
  altfel), pentru ca id-ul il alege baza de date. MEMORY si FILE genereaza id-ul in repository
  (InMemoryRepository primeste un Function<Set<ID>, ID>, generatorul este in RepositoryFactory); service-ul nu mai
  calculeaza id-ul (a disparut UserService.nextId).
- Contractul Repository:
  * update(E) -> Optional<E>: empty daca s-a modificat (executeUpdate() != 0), Optional.of(entitatea) daca id-ul nu
    exista; delete(id) intoarce entitatea stearsa (DELETE ... RETURNING, intr-o singura interogare); argument null ->
    IllegalArgumentException; validarea se face inainte de save si update (la o entitate invalida nu se trimite
    nimic spre baza de date); delete pentru un id inexistent ramane RepositoryException, ca in labul 3 si 4.
- O singura bucla in pachetul repository: while (rs.next()) in JdbcSupport.mapAll. ResultSet este un cursor, nu o
  colectie, deci nu se poate transforma in stream; bucla este scrisa o singura data si folosita de ambele
  repository-uri (restrictia din lab 4 este despre parcurgerea colectiilor).

3. Factory si configurare
- Trecerea intre DATABASE, FILE si MEMORY se face doar din config.properties (repository.type); tot acolo sunt
  db.url, db.user, db.password. RepositoryFactory ramane Map<RepositoryType, Function<...>>, fara switch.
- config.properties (cu parola reala) este in .gitignore si se citeste din directorul de lucru; in git este
  config.example.properties. RepositoryConfig.load() spune explicit daca fisierul lipseste.
- build.gradle.kts adauga org.postgresql:postgresql:42.7.7; proiectul a trecut la Gradle (sursele sunt in
  src/main/java, wrapper-ul din Seminarul 7). Rulare: ./gradlew run (directorul de lucru = radacina proiectului).

4. Tratarea exceptiilor
- Fiecare SQLException este prinsa in repository si impachetata in RepositoryException cu cauza originala
  (JdbcSupport.translate). Mesajul se alege dupa SQLState:
  * clasa 08 (server oprit, host/port gresit)  -> "the database server cannot be reached; check that PostgreSQL ..."
  * 23505 cheie duplicata, 23503 cheie straina, 23514 CHECK, 23502 NOT NULL
  * 28P01/28000 parola gresita, 3D000 baza lipsa, 42P01 tabel lipsa (ruleaza sql/schema.sql)
  * orice altceva -> "database error (SQLState ..): <mesaj>".
- ConsoleUI prinde SocialNetworkException si afiseaza doar "Error: <mesaj>"; fara stack trace, fara catch gol,
  fara catch (Exception). Aplicatia nu se opreste daca baza cade: repository-urile nu deschid conexiuni in
  constructor, deci serverul oprit apare ca mesaj la prima operatie, iar dupa repornirea serverului aplicatia merge.
- IllegalArgumentException (argument null) este eroare de programare si nu se prinde in UI.

5. Alte schimbari fata de laboratorul 4
- Repository: metoda noua update; Javadoc (@param, @return, @throws RepositoryException) pe clasele si metodele
  noi sau modificate.
- FriendshipValidator: corectat un NullPointerException cand un id este null (if -> else if).
- UserService.addUser nu mai pune id-ul; UserService.updateUser foloseste contractul update.
- ConsoleUI: a disparut catch-ul pentru UnsupportedOperationException (nu mai exista schelete).

6. Demonstratie (lista de verificare)
- pgAdmin: ruleaza sql/schema.sql; dupa fiecare operatie din aplicatie, SELECT * FROM users / friendships.
- id generat: "Add user" afiseaza id-ul; acelasi id apare in pgAdmin. Datele raman dupa repornirea aplicatiei.
- repository.type: DATABASE -> FILE -> MEMORY, doar din config.properties.
- Server oprit: opreste serviciul PostgreSQL, apasa orice optiune -> mesajul "cannot be reached", aplicatia merge mai
  departe; porneste serverul si repeta.
- Nume cu '); DROP TABLE users; -- : UserValidator (litere) il respinge inainte de baza de date, deci pentru
  demonstratie se inlocuieste temporar in Main validatorul cu `user -> { }` (sau se apeleaza direct
  repository-ul). Textul este salvat ca atare, tabelul users ramane, pentru ca valorile sunt parametri (?).