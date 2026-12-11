CREATE TABLE transfers (
   id UUID PRIMARY KEY,
   idempotency_key UUID NOT NULL UNIQUE,
   source_account_id UUID NOT NULL,
   destination_account_id UUID NOT NULL,
   amount_in_cents BIGINT NOT NULL,
   status VARCHAR(30) NOT NULL,
   created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
   updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

   CONSTRAINT chk_transfer_amount
       CHECK (amount_in_cents > 0)
);