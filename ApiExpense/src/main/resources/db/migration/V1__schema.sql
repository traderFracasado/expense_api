-- Users table
CREATE TABLE users (
    id       UUID  PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role     VARCHAR(20)  NOT NULL  -- EMPLOYEE or APPROVER
);

-- Expense claims table
CREATE TABLE expense_claims (
    id               UUID           PRIMARY KEY,
    description      VARCHAR(255)   NOT NULL,
    amount           DECIMAL(10, 2) NOT NULL,
    expense_date     DATE           NOT NULL,
    category         VARCHAR(20)    NOT NULL,
    status           VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    rejection_reason VARCHAR(500),
    user_id          UUID           NOT NULL,
    created_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_claim_user FOREIGN KEY (user_id) REFERENCES users(id)
);

-- Audit log — immutable, append-only record of every state change
CREATE TABLE audit_log (
    id           UUID      PRIMARY KEY,
    claim_id     UUID      NOT NULL,
    action       VARCHAR(20)  NOT NULL,   -- SUBMITTED, APPROVED, REJECTED
    performed_by VARCHAR(100) NOT NULL,
    timestamp    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    details      VARCHAR(500),
    CONSTRAINT fk_audit_claim FOREIGN KEY (claim_id) REFERENCES expense_claims(id)
);
