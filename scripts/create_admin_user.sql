-- ============================================================================
-- BusinessBook - Create Admin User Script
-- ============================================================================
-- Database: PostgreSQL (businessbook)
-- Run this script to create an admin user for testing
-- 
-- Default credentials:
--   Email: admin@businessbook.com
--   Password: Admin@123
-- ============================================================================

-- Step 1: Create the ADMIN role if it doesn't exist
INSERT INTO "role" (id, name, description, permissions, is_system, created_at)
SELECT 
    gen_random_uuid(),
    'ADMIN',
    'System Administrator with full access',
    '["*"]',
    true,
    NOW()
WHERE NOT EXISTS (SELECT 1 FROM "role" WHERE name = 'ADMIN');

-- Step 2: Create the admin user
-- Password 'Admin@123' hashed with BCrypt (10 rounds)
INSERT INTO "user" (
    id, email, password_hash, 
    is_active, is_super_admin, 
    failed_login_attempts, 
    created_at, updated_at
)
SELECT 
    gen_random_uuid(),
    'admin@businessbook.com',
    '$2a$10$8K1p/a4Jh9F7dEZl/YQ8SuQz9bX.hKwE8.kBmNfGqXvZ3WsLq1C6m',
    true,
    true,
    0,
    NOW(),
    NOW()
WHERE NOT EXISTS (SELECT 1 FROM "user" WHERE email = 'admin@businessbook.com');

-- Step 3: Link user to ADMIN role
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

-- Verification query (optional - check results)
-- SELECT u.email, r.name as role_name 
-- FROM "user" u 
-- JOIN user_role ur ON u.id = ur.user_id 
-- JOIN "role" r ON ur.role_id = r.id 
-- WHERE u.email = 'admin@businessbook.com';
