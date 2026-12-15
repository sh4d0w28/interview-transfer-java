package com.example.bank;

// Thrown by Bank. TransferController maps Reason to an HTTP status code.
public class BankException extends RuntimeException {

  public enum Reason {
    VALIDATION,            // 400
    INSUFFICIENT_FUNDS,    // 402
    ACCOUNT_NOT_FOUND,     // 404
    TRANSFER_NOT_FOUND,    // 404
    IDEMPOTENCY_CONFLICT   // 409
  }

  private final Reason reason;

  public BankException(Reason reason, String message) {
    super(message);
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}
