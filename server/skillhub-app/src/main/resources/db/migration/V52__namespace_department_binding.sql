ALTER TABLE namespace
    ADD COLUMN IF NOT EXISTS bind_dept_id VARCHAR(255),
    ADD COLUMN IF NOT EXISTS bind_dept_path VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_namespace_bind_dept_id
    ON namespace (bind_dept_id);

ALTER TABLE user_account
    ADD COLUMN IF NOT EXISTS dept_id VARCHAR(255),
    ADD COLUMN IF NOT EXISTS dept_lvl_all_id VARCHAR(255),
    ADD COLUMN IF NOT EXISTS dept_name VARCHAR(255);

COMMENT ON COLUMN namespace.bind_dept_id IS 'inoai hr_depts.dept_id';
COMMENT ON COLUMN namespace.bind_dept_path IS 'inoai hr_depts.dept_lvl_all_id';
COMMENT ON COLUMN user_account.dept_id IS 'inoai hr_users.dept_id, refreshed on Feishu login';
COMMENT ON COLUMN user_account.dept_lvl_all_id IS 'inoai hr_users.dept_lvl_all_id, refreshed on Feishu login';
COMMENT ON COLUMN user_account.dept_name IS 'inoai department display name, refreshed on Feishu login';
