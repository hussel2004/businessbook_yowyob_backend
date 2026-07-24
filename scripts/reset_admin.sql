-- Reset admin password and ensure active status
UPDATE "user" 
SET 
    password_hash = '$2a$10$8K1p/a4Jh9F7dEZl/YQ8SuQz9bX.hKwE8.kBmNfGqXvZ3WsLq1C6m', -- Admin@123
    is_active = true,
    failed_login_attempts = 0,
    locked_until = NULL
WHERE email = 'admin@businessbook.com';

-- Ensure role link exists just in case
INSERT INTO user_role (id, user_id, role_id, granted_at)
SELECT 
    gen_random_uuid(),
    u.id,
    r.id,
    NOW()
FROM "user" u, "role" r
WHERE u.email = 'admin@businessbook.com' 
  AND r.name = 'ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM user_role ur 
      WHERE ur.user_id = u.id AND ur.role_id = r.id
  );
