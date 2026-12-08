-- Lab 5: baza de date socialnetwork (PostgreSQL)
-- 1. In pgAdmin: Databases -> Create -> Database..., numele: socialnetwork
-- 2. Click dreapta pe baza socialnetwork -> Query Tool, deschideti acest fisier si rulati-l (F5).
-- Scriptul nu sterge nimic si poate fi rulat de mai multe ori.
-- id-ul utilizatorilor il genereaza baza de date (GENERATED ALWAYS AS IDENTITY): nu il dam in INSERT.

CREATE TABLE IF NOT EXISTS users (
                                     id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                     first_name VARCHAR NOT NULL,
                                     last_name  VARCHAR NOT NULL
);

-- Fara ON DELETE CASCADE: UserService.removeUser sterge explicit prieteniile utilizatorului
-- (vezi readme.txt); cheile straine doar impiedica randurile orfane.
CREATE TABLE IF NOT EXISTS friendships (
                                           id1          BIGINT    NOT NULL REFERENCES users (id),
    id2          BIGINT    NOT NULL REFERENCES users (id),
    friends_from TIMESTAMP NOT NULL,
    PRIMARY KEY (id1, id2),
    CHECK (id1 < id2)
    );

SELECT * FROM users ORDER BY id;
