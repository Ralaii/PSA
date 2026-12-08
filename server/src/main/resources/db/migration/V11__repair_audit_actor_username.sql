-- Rows written before the CurrentUser fix stored the principal's toString()
-- ("TokenClaims[userId=..., sessionId=..., ...]") as the username, session id included.
UPDATE audit_logs a
SET actor_username = u.username
FROM users u
WHERE a.actor_user_id = u.id
  AND a.actor_username LIKE 'TokenClaims[%';

-- Users that no longer exist: drop the leaked text rather than keep the session id.
UPDATE audit_logs
SET actor_username = NULL
WHERE actor_username LIKE 'TokenClaims[%';
