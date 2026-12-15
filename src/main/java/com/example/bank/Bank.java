package com.example.bank;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// ============================================================================
//  This is the only file you need to change.
//  HTTP, JSON loading, logging and shutdown are already done.
// ============================================================================

/** In-memory ledger. HTTP handlers call ALL of its methods concurrently. */
public class Bank {

  private final Map<String, Long> balances = new HashMap<>();     // account id -> balance (minor units)
  private final Map<String, Transfer> transfers = new HashMap<>(); // transfer id -> transfer
  private long seq;                                                // last issued transfer number

  public Bank(Map<String, Long> initial) {
    balances.putAll(initial);
  }

  public Optional<Long> balance(String accountId) {
    return Optional.ofNullable(balances.get(accountId));
  }

  public Transfer getTransfer(String id) {
    Transfer t = transfers.get(id);
    if (t == null) {
      throw new BankException(BankException.Reason.TRANSFER_NOT_FOUND, id);
    }
    return t;
  }

  /**
   * Moves request.amount() from request.from() to request.to().
   *
   * TASK 1 (main):
   *   - amount must be > 0 and from != to                -> VALIDATION
   *   - both accounts must exist                         -> ACCOUNT_NOT_FOUND
   *   - a balance must never go negative                 -> INSUFFICIENT_FUNDS
   *   - both balances change together, or neither changes
   *   - save the transfer so getTransfer(id) can find it
   *   - safe when called from many threads at once
   */
  public Transfer transfer(TransferRequest request) {
    throw new UnsupportedOperationException("TODO: task 1");
  }

  /**
   * transfer(), safe for client retries.
   *
   * TASK 2 (stretch, only if Task 1 is green):
   *   - same key and same request      -> return the SAME Transfer again, and do not move money twice
   *   - same key and different request -> IDEMPOTENCY_CONFLICT
   *   - must hold when the same key arrives on many threads at the same moment
   */
  public Transfer transferIdempotent(String key, TransferRequest request) {
    throw new UnsupportedOperationException("TODO: task 2");
  }

  private String nextTransferId() {
    seq++;
    return String.format("t_%05d", seq);
  }
}
