WITH new_users AS (
INSERT INTO users (first_name, last_name)
SELECT 'Demo', 'User' || lpad(g::text, 2, '0')
FROM generate_series(1, 12) AS g
    RETURNING id
)
INSERT INTO friendships (id1, id2, friends_from)
SELECT (SELECT min(id) FROM new_users), id, now()
FROM new_users
WHERE id > (SELECT min(id) FROM new_users) AND id <= (SELECT min(id) FROM new_users) + 9;