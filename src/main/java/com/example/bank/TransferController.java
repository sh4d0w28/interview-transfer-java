package com.example.bank;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

// Already done: you should not need to change this file.
@RestController
public class TransferController {

  private final Bank bank;

  public TransferController(Bank bank) {
    this.bank = bank;
  }

  @PostMapping("/v1/transfers")
  public Transfer create(
      @RequestHeader(value = "Idempotency-Key", required = false) String key,
      @RequestBody TransferRequest request) {
    return key == null || key.isBlank()
        ? bank.transfer(request)
        : bank.transferIdempotent(key, request);
  }

  @GetMapping("/v1/transfers/{id}")
  public Transfer get(@PathVariable("id") String id) {
    return bank.getTransfer(id);
  }

  @GetMapping("/v1/accounts/{id}")
  public Map<String, Object> account(@PathVariable("id") String id) {
    long balance = bank.balance(id).orElseThrow(
        () -> new BankException(BankException.Reason.ACCOUNT_NOT_FOUND, id));
    return Map.of("account_id", id, "balance", balance);
  }

  @ExceptionHandler(BankException.class)
  ResponseEntity<Map<String, String>> onBankError(BankException e) {
    HttpStatus status = switch (e.reason()) {
      case VALIDATION -> HttpStatus.BAD_REQUEST;
      case INSUFFICIENT_FUNDS -> HttpStatus.PAYMENT_REQUIRED;
      case ACCOUNT_NOT_FOUND, TRANSFER_NOT_FOUND -> HttpStatus.NOT_FOUND;
      case IDEMPOTENCY_CONFLICT -> HttpStatus.CONFLICT;
    };
    return ResponseEntity.status(status).body(Map.of("error", String.valueOf(e.getMessage())));
  }

  @ExceptionHandler(UnsupportedOperationException.class)
  ResponseEntity<Map<String, String>> onNotImplemented(UnsupportedOperationException e) {
    return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(Map.of("error", "not implemented"));
  }
}
