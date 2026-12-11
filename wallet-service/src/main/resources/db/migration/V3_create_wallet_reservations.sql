CREATE TABLE wallet_reservations (
    id UUID PRIMARY KEY,
    account_reference_id UUID NOT NULL,
    FOREIGN KEY (account_reference_id) REFERENCES wallets(account_id),
    amount_in_cents BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    operation_id UUID NOT NULL UNIQUE,
    CONSTRAINT chk_transfer_amount
        CHECK (amount_in_cents > 0)
);

