CREATE TABLE idempotency_keys(
    idempotency_key VARCHAR(255) PRIMARY KEY,
    request_hash char(64) NOT NULL,
    transaction_id BIGINT REFERENCES Transactions,
    created_at TIMESTAMP NOT NULL DEFAULT now(),

    constraint fk_idempotency_transaction
        FOREIGN KEY (transaction_id) REFERENCES Transactions(id)

)