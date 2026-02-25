--liquibase formatted sql

--changeset you:000 context:init
CREATE TABLE books (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    author VARCHAR(255) NOT NULL,
    isbn VARCHAR(20) UNIQUE NOT NULL,
    total_copies INT NOT NULL,
    available_copies INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMPTZ,
    version INT DEFAULT 0,
    CONSTRAINT chk_available_copies CHECK (available_copies <= total_copies AND available_copies >= 0)
);

CREATE INDEX idx_books_isbn ON books(isbn);
CREATE INDEX idx_books_status ON books(status);
CREATE INDEX idx_books_deleted ON books(deleted_at) WHERE deleted_at IS NULL;
--rollback DROP INDEX idx_books_deleted;
--rollback DROP INDEX idx_books_status;
--rollback DROP INDEX idx_books_isbn;
--rollback DROP TABLE books;

--changeset you:001 context:init
CREATE TABLE members (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    penalty_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMPTZ,
    version INT DEFAULT 0
);

CREATE INDEX idx_members_email ON members(email);
CREATE INDEX idx_members_status ON members(status);
CREATE INDEX idx_members_deleted ON members(deleted_at) WHERE deleted_at IS NULL;
--rollback DROP INDEX idx_members_deleted;
--rollback DROP INDEX idx_members_status;
--rollback DROP INDEX idx_members_email;
--rollback DROP TABLE members;

--changeset you:002 context:init
CREATE TABLE loans (
    id BIGSERIAL PRIMARY KEY,
    book_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    borrowed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    due_date TIMESTAMPTZ NOT NULL,
    returned_at TIMESTAMPTZ,
    renewal_count INT DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version INT DEFAULT 0,
    CONSTRAINT fk_loans_book FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE RESTRICT,
    CONSTRAINT fk_loans_member FOREIGN KEY (member_id) REFERENCES members(id) ON DELETE RESTRICT
);

CREATE INDEX idx_loans_book_id ON loans(book_id);
CREATE INDEX idx_loans_member_id ON loans(member_id);
CREATE INDEX idx_loans_due_date ON loans(due_date) WHERE returned_at IS NULL;
CREATE INDEX idx_loans_returned ON loans(returned_at) WHERE returned_at IS NOT NULL;
--rollback DROP INDEX idx_loans_returned;
--rollback DROP INDEX idx_loans_due_date;
--rollback DROP INDEX idx_loans_member_id;
--rollback DROP INDEX idx_loans_book_id;
--rollback DROP TABLE loans;

--changeset you:003 context:init
CREATE TABLE member_book_requests (
    id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    author VARCHAR(255),
    isbn VARCHAR(20),
    notes TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMPTZ,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT fk_book_requests_member FOREIGN KEY (member_id) REFERENCES members(id) ON DELETE CASCADE
);

CREATE INDEX idx_member_book_requests_member ON member_book_requests(member_id);
CREATE INDEX idx_member_book_requests_status ON member_book_requests(status);
--rollback DROP INDEX idx_member_book_requests_status;
--rollback DROP INDEX idx_member_book_requests_member;
--rollback DROP TABLE member_book_requests;

--changeset you:004 context:init
CREATE TABLE loan_overdue_fines (
    id BIGSERIAL PRIMARY KEY,
    member_id BIGINT NOT NULL,
    loan_id BIGINT NOT NULL,
    days_late INT NOT NULL,
    suspension_days INT NOT NULL,
    applied_until TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_fine_logs_member FOREIGN KEY (member_id) REFERENCES members(id) ON DELETE CASCADE,
    CONSTRAINT fk_fine_logs_loan FOREIGN KEY (loan_id) REFERENCES loans(id) ON DELETE CASCADE
);

CREATE INDEX idx_fine_logs_member ON loan_overdue_fines(member_id);
CREATE INDEX idx_fine_logs_loan ON loan_overdue_fines(loan_id);
--rollback DROP INDEX idx_fine_logs_loan;
--rollback DROP INDEX idx_fine_logs_member;
--rollback DROP TABLE loan_overdue_fines;

--changeset you:005 context:init
CREATE TABLE idempotency_keys (
    id BIGSERIAL PRIMARY KEY,
    key VARCHAR(255) NOT NULL,
    method VARCHAR(10) NOT NULL,
    uri VARCHAR(255) NOT NULL,
    response_code INT NOT NULL,
    response_body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_idempotency_keys_lookup ON idempotency_keys(key, method, uri);
CREATE INDEX idx_idempotency_keys_created ON idempotency_keys(created_at);
--rollback DROP INDEX idx_idempotency_keys_created;
--rollback DROP INDEX idx_idempotency_keys_lookup;
--rollback DROP TABLE idempotency_keys;