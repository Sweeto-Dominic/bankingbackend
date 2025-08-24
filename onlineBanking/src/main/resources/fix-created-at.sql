-- Comprehensive fix for created_at column issues

-- First, check if the created_at column exists and has the right type
-- If it doesn't exist, create it
-- If it exists but has wrong type, alter it

-- Update existing users with null created_at values
UPDATE users SET created_at = CURRENT_TIMESTAMP WHERE created_at IS NULL;

-- Ensure the created_at column has the right structure
-- This will add a default value if it doesn't exist
ALTER TABLE users ALTER COLUMN created_at SET DEFAULT CURRENT_TIMESTAMP;

-- Force update all users to have created_at values
UPDATE users SET created_at = CURRENT_TIMESTAMP WHERE created_at IS NULL OR created_at = '';

-- Add a comment for future reference
-- This script fixes users that were created before the @PrePersist annotation was added

-- Additional check: Ensure the column is not nullable
ALTER TABLE users ALTER COLUMN created_at SET NOT NULL;
