# E2E stages

## `wallet-reached`

Current baseline:

- Account, transfer, and wallet services become healthy.
- Origin and destination accounts are created.
- `POST /v1/transfer` persists exactly one transfer with the submitted idempotency key and amount.
- The persisted transfer is `PENDING`.
- Transfer calls wallet with `Idempotency-Key` and receives an empty body.
- HTTP `500` with `Wallet returned empty response` is expected while wallet has no response DTO.

## `wallet-responds`

Enable after wallet returns a structured transfer result:

- Preserve all applicable `wallet-reached` assertions.
- Wallet returns a documented status.
- Transfer maps the wallet status without an empty-response error.
- The transfer response and persisted status agree.

## `wallet-books`

Enable after wallet persistence and balances exist:

- Preserve all earlier assertions.
- Wallet writes one booking keyed by `transferId`.
- Source and destination balances change exactly once.
- Repeating the same request does not duplicate movement.
- Transfer reaches the expected terminal status.

Add stages for insufficient funds, retries, concurrency, and compensation only after those behaviors exist.
