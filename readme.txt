Laborator 4 - Retea de socializare (refactorizare in stil Java 8)

Aplicatia face ce facea la laboratorul 3 (aceleasi fisiere de date, aceleasi mesaje de eroare, aceleasi
rezultate). Singurele adaosuri: regula noua de validare (vezi 2), sortarea prieteniilor dupa data si optiunea
9 din meniu (cautare de utilizatori dupa criterii, cu UserCriteria), doar din consola.

1. Tabel inainte / dupa (bucle inlocuite)
 Clasa.metoda                      | Lab 3                         | Lab 4 (operatii de stream)
 ----------------------------------+-------------------------------+--------------------------------------------
 UserService.removeUser            | for peste prietenii + if      | findAll(FriendshipCriteria.involving(id)) ->
                                   |                               | map(Friendship::getId) ->
                                   |                               | forEach(friendshipRepository::delete)
 UserService.nextId                | for cu Math.max              | map(User::getId) -> reduce(0L, Long::max)
 UserService.findUsers             | (nu exista)                   | findAll(Predicate) -> sorted(comparing ...
                                   |                               | thenComparing) -> collect(toList)
 FileRepository.loadFromFile       | while(readLine) cu contor     | Files.lines (try-with-resources) -> collect;
                                   |                               | IntStream.range(0, linii.size()) -> forEach
 FileRepository.writeToFile        | for + writer.write            | stream -> map(formatter) -> collect ->
                                   |                               | Files.write
 Network (constructor)             | doua for-uri cu put/add       | map+collect(toSet); filter -> findFirst ->
                                   |                               | ifPresent; flatMap -> collect(groupingBy,
                                   |                               | mapping, toSet); collect(toMap, TreeMap::new)
 Network.componentOf (BFS)         | while + coada + visited       | expand(): flatMap -> filter -> collect(
                                   |                               | toCollection(TreeSet::new)), recursiv
 Network.connectedComponents       | for + visited                 | map(componentOf) -> distinct ->
                                   |                               | map(ArrayList::new) -> collect
 Network.mostSociableCommunities   | for + best.clear()            | map -> collect; max(comparingInt) -> Optional
                                   |                               | -> map -> filter -> collect; orElseGet
 ConsoleUI.printUsers / print-     | for-each                      | stream -> map(this::describe) ->
 Friendships / printMostSociable   |                               | forEach(System.out::println)
 ConsoleUI.run                     | while + switch cu 8 case-uri  | Stream.generate(...).anyMatch(handleOption) +
                                   |                               | Map<String, Runnable> cu referinte la metode
 Operatii intermediare (leaga stream-ul, nu executa nimic): filter, map, flatMap, sorted, distinct,
 IntStream.range. Operatii terminale (executa pipeline-ul, stream-ul nu mai poate fi reutilizat): collect,
 forEach, findFirst, max, reduce, anyMatch.
 Functiile date lui filter/map nu modifica date din afara stream-ului (conectarea componentelor se face
 fara multime "visited" partajata).

2. Interfete functionale folosite si unde
- Validator<T> (@FunctionalInterface, metoda default andThen): in Main, regula noua este o lambda (prenumele
  si numele au cel putin 2 caractere), compusa cu UserValidator prin andThen, fara clasa noua si fara a
  modifica UserValidator. Atentie: este o regula noua, deci un nume de o litera nu mai este acceptat.
- Predicate<User>/Predicate<Friendship>: UserCriteria (firstNameStartingWith, lastNameStartingWith,
  hasShortLastName), FriendshipCriteria (involving), folosite prin Repository.findAll(Predicate) (metoda
  default: removeUser, UserService.findUsers) si combinate cu or/negate. Nu exista findByLastName in repository.
- Optiunea 9 din meniu (ConsoleUI.searchUsers): utilizatorul alege din consola un criteriu (1 prenumele
  incepe cu, 2 numele incepe cu, 3 prenumele sau numele incepe cu = or, 4 prenumele nu incepe cu = negate,
  5 nume scurt, cel mult 4 caractere). Criteriile sunt intr-un Map<String, Supplier<Predicate<User>>>
  (ConsoleUI.initSearchCriteria): un criteriu nou inseamna o lambda in plus, fara metoda noua in repository
  sau service. Rezultatul vine din UserService.findUsers, sortat dupa nume, apoi prenume.
- Function<Validator<E>, Repository<ID, E>>: RepositoryFactory, cate un Map<RepositoryType, Function>
  pentru utilizatori si prietenii; nu mai exista switch in factory.
- Function<String, E> si Function<E, String>: FileRepository (conversia linie <-> entitate).
- Comparator: Comparator.comparing(...).thenComparing(...) in UserService.findUsers si
  FriendshipService.getAllFriendships; comparingInt in Network.mostSociableCommunities.
- Runnable: actiunile din meniul ConsoleUI.
- Referinte la metode: statica (FileFormats::parseUser, FileFormats::formatUser; UserCriteria::hasShortLastName
  este o metoda statica boolean, folosita ca Predicate<User> in criteriul 5 al optiunii 9), de instanta a unui obiect
  anume (System.out::println, friendshipRepository::delete, this::describe), de instanta a unui obiect oarecare
  (User::getId, Friendship::getId, Community::getLongestPath) si constructor (InMemoryRepository::new,
  ArrayList::new, TreeSet::new, TreeMap::new).

3. Optional in Repository
- Repository.findOne intoarce Optional<E> (inca de la laboratorul 3), deci am pastrat Optional, nu null:
  apelantul trebuie sa trateze cazul "nu exista"; in service se folosesc orElseThrow (getUser, requireUser,
  removeFriendship), ifPresent (addFriendship) si orElse/orElseGet pentru max. Nu se apeleaza get() fara verificare.
- Repository.delete ramane cu exceptie (RepositoryException) daca id-ul nu exista, ca la laboratorul 3.
- findAll() intoarce Collection, deci are stream() direct; StreamSupport.stream este scris o singura data
  in metoda ajutatoare toStream din service si in findAll(Predicate).

4. Template Method sau Function in repository-urile pe fisier
- S-a trecut de la mostenire (Template Method cu UserFileRepository si FriendshipFileRepository) la compozitie
  functionala: o singura clasa FileRepository<ID, E> care primeste prin constructor Function<String, E> si
  Function<E, String>.
- Justificare: dispar doua subclase care aveau doar doua metode; FileRepository se ocupa doar de I/O (Files.lines,
  Files.write), iar formatul liniei sta intr-un singur loc (FileFormats), transmis ca referinte la metode statice
  din RepositoryFactory; un tip nou de entitate inseamna doua metode noi de conversie, nu o clasa noua (OCP);
  loadFromFile este private, deci nu apelam din constructor metode suprascriptibile.
- Dezavantaj: FileRepository ramane subclasa a InMemoryRepository (pastram datele in memorie si LSP);
  doar conversia este compozitie.

5. Bucle pastrate si de ce
- Network.longestPath / extendPath: backtracking pentru cel mai lung drum (se extinde drumul curent, apoi se
  revine). Are nevoie de multimea "onPath" modificabila si de iesirea timpurie cand drumul atinge toti membrii.
  Cu stream-uri lambda-urile ar modifica multimea din afara stream-ului (efect secundar) sau ar copia drumul la
  fiecare pas; pe un graf complet cu 11 utilizatori varianta cu stream-uri a durat ~13 s fata de ~1.3 s cu bucla.
  Rezultatul este identic.
- ConsoleUI.run nu are bucla clasica: Stream.generate(citeste optiunea).anyMatch(handleOption) se opreste la 0.
- RepositoryConfig.load are inca un switch clasic pe RepositoryType: este configurarea, nu factory-ul.

6. Comportament neschimbat si exceptii
- Fisier lipsa: repository-ul porneste gol, fisierul se creeaza la primul save.
- Linie corupta sau invalida: incarcarea se opreste cu RepositoryException (fisier, numar linie, linie, motiv;
  cauza originala inlantuita), ca la laboratorul 3. Numarul liniei vine din IntStream.range. Linia nu mai este
  doar ignorata cu un avertisment, pentru ca la primul save fisierul ar fi rescris fara ea si datele s-ar
  pierde in tacere.
- Exceptiile checked din lambda: Files.lines poate arunca UncheckedIOException la citire; este prinsa impreuna cu
  IOException si impachetata in RepositoryException (cu cauza).
- Persistenta in baza de date ramane schelet (UnsupportedOperationException), cerinta laboratorului 5.
- Verificare: aceleasi scenarii rulate pe codul din lab 3 si pe cel din lab 4 (fisier normal, lipsa, linii
  corupte, MEMORY, DATABASE) si 60 de retele aleatoare au dat aceleasi rezultate.

7. Rulare
- Main este in radacina sursei (src), config.properties este tot in src. Working directory = radacina proiectului
  (data/ este cale relativa). Fisiere de test cu linii corupte: test_data/coruptUsers.csv si
  test_data/coruptFriendships.csv (se copiaza peste data/users.csv si data/friendships.csv).
