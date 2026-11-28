-- First create a normal account through POST /api/auth/register.
-- Then replace the username below and execute this statement in smart_agriculture.
UPDATE users SET role = 'ADMIN' WHERE username = 'your_admin_username';
-- Sign in again so the new JWT includes role=ADMIN.
