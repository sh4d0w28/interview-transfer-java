package com.example.bank;

import com.fasterxml.jackson.annotation.JsonProperty;

/** fromBalance and toBalance are the balances right after this transfer. */
public record Transfer(
    @JsonProperty("transfer_id") String id,
    String status,
    String from,
    String to,
    long amount,
    @JsonProperty("from_balance") long fromBalance,
    @JsonProperty("to_balance") long toBalance) {

  public static final String SUCCESS = "SUCCESS";
}
