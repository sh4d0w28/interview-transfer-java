# Money transfers: live coding task (15–20 min)

A small in-memory bank. The HTTP server, JSON loading, request logging and graceful
shutdown are **already written**. You write the core: moving money safely while
many requests arrive at the same time.

| | |
|---|---|
| File to edit | `src/main/java/com/example/bank/Bank.java` |
| Run the tests | `mvn -q test` |
| Run the server | `mvn spring-boot:run` (port 9090) |

Requires Java 21+ and Maven. **Please run `mvn -q test` once before the interview** so dependencies are downloaded.

At the start the tests are red. Your goal is to make them green.

## Task 1: `Transfer` (main, about 15 min)

Implement `Transfer(from, to, amount)`:

1. `amount` must be greater than 0, and `from` must differ from `to` → validation error (HTTP 400)
2. Both accounts must exist → account not found (404)
3. A balance must never go negative → insufficient funds (402)
4. Both balances change together, or neither changes
5. Save the transfer, so that `GET /v1/transfers/{id}` finds it
6. It must be correct when it is called from many threads at once,
   and this includes the read methods (`Balance`, `GetTransfer`)

Amounts are integers in minor units: `1234` means `12.34`.

## Task 2: idempotency (stretch, only if Task 1 is green)

Clients retry. `POST /v1/transfers` with the header `Idempotency-Key: <key>` calls
`TransferIdempotent(key, request)`:

- Same key, same request → return the **same** transfer, and move the money only once
- Same key, different request → conflict (409)
- This must hold even when 20 retries with the same key arrive at the same moment

The Task 2 tests are skipped until you start the task.

## Rules

- You may use Google, docs and your IDE. Please think out loud.
- Do not change the existing tests. You may add your own.
- Ask questions at any time: asking is a good sign, not a bad one.
- A simple correct solution beats a clever unfinished one.

## Try it

```bash
curl -s -XPOST localhost:9090/v1/transfers -H 'Content-Type: application/json' \
     -H 'Idempotency-Key: k1' -d '{"from":"ACC1","to":"ACC2","amount":1234}'
curl -s localhost:9090/v1/transfers/t_00001
curl -s localhost:9090/v1/accounts/ACC1
```
