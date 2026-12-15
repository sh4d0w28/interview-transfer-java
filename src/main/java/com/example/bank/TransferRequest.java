package com.example.bank;

/** amount is in minor units: 1234 means 12.34. */
public record TransferRequest(String from, String to, long amount) {
}
