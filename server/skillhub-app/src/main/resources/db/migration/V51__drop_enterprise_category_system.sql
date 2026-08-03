-- Remove the retired multi-dimensional enterprise category system.
-- V45 remains in migration history so existing Flyway installations can migrate safely.
DROP TABLE IF EXISTS skill_category;
DROP TABLE IF EXISTS category_item;
DROP TABLE IF EXISTS category_dimension;
