CREATE TABLE auth_users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    account_non_expired BOOLEAN NOT NULL DEFAULT TRUE,
    credentials_non_expired BOOLEAN NOT NULL DEFAULT TRUE,
    account_non_locked BOOLEAN NOT NULL DEFAULT TRUE,
    roles_manually_overridden BOOLEAN NOT NULL DEFAULT FALSE,
    failed_attempts INTEGER NOT NULL DEFAULT 0 CHECK (failed_attempts >= 0),
    lock_until TIMESTAMP WITH TIME ZONE,
    password_reset_jti VARCHAR(64),
    password_reset_expiration TIMESTAMP WITH TIME ZONE,
    CONSTRAINT chk_auth_reset_pair CHECK (
        (password_reset_jti IS NULL AND password_reset_expiration IS NULL) OR
        (password_reset_jti IS NOT NULL AND password_reset_expiration IS NOT NULL)
    )
);

CREATE TABLE auth_user_roles (
    user_id BIGINT NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
    role VARCHAR(40) NOT NULL CHECK (role IN (
        'ROLE_GLOBAL_ADMIN', 'ROLE_NEW_INTEGRATION_ADMIN', 'ROLE_NEW_INTEGRATION_VIEWER',
        'ROLE_NEW_INTEGRATION_USER', 'ROLE_INVOICE_USER', 'ROLE_INVOICE_ADMIN',
        'ROLE_INVOICE_VIEWER', 'ROLE_EXISTING_INT_ADMIN', 'ROLE_MCL_USER', 'ROLE_MCL_ADMIN'
    )),
    PRIMARY KEY (user_id, role)
);

CREATE TABLE auth_refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_auth_refresh_user ON auth_refresh_tokens(user_id);
CREATE INDEX idx_auth_refresh_expiry ON auth_refresh_tokens(expires_at);
