package com.example.bank;

// Run: mvn -q test
// You may add tests, but do not change the ones below.

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import com.example.bank.BankException.Reason;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BankTest {

  // ------------------------------------------------------------ Task 1

  @Test
  void transferSucceeds() {
    Bank b = new Bank(Map.of("A", 100L, "B", 50L));

    Transfer t = b.transfer(new TransferRequest("A", "B", 30));

    assertEquals(Transfer.SUCCESS, t.status());
    assertEquals(70, t.fromBalance());
    assertEquals(80, t.toBalance());
    assertBalance(b, "A", 70);
    assertBalance(b, "B", 80);
    assertEquals(t, b.getTransfer(t.id()));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({
      "zero amount,         A, B,  0, VALIDATION",
      "negative amount,     A, B, -10, VALIDATION",
      "same account,        A, A, 10, VALIDATION",
      "unknown source,      X, B, 10, ACCOUNT_NOT_FOUND",
      "unknown destination, A, X, 10, ACCOUNT_NOT_FOUND",
      "insufficient funds,  C, A,  1, INSUFFICIENT_FUNDS",
  })
  void transferRejected(String name, String from, String to, long amount, Reason want) {
    Bank b = new Bank(Map.of("A", 100L, "B", 50L, "C", 0L));

    BankException e = assertThrows(BankException.class, () -> b.transfer(new TransferRequest(from, to, amount)));

    assertEquals(want, e.reason());
    assertBalance(b, "A", 100);
    assertBalance(b, "B", 50);
    assertBalance(b, "C", 0);
  }

  /** 2000 parallel attempts to move 1 out of an account holding 1000: exactly 1000 may succeed. */
  @Test
  void concurrentTransfersNeverOverdraw() throws Exception {
    Bank b = new Bank(Map.of("A", 1000L, "B", 0L));
    AtomicInteger ok = new AtomicInteger();
    AtomicInteger insufficient = new AtomicInteger();

    parallel(50, i -> {
      for (int j = 0; j < 40; j++) {
        try {
          b.transfer(new TransferRequest("A", "B", 1));
          ok.incrementAndGet();
        } catch (BankException e) {
          if (e.reason() != Reason.INSUFFICIENT_FUNDS) throw e;
          insufficient.incrementAndGet();
        }
      }
    });

    assertEquals(1000, ok.get(), "succeeded");
    assertEquals(1000, insufficient.get(), "insufficient");
    assertBalance(b, "A", 0);
    assertBalance(b, "B", 1000);
  }

  /** A->B and B->A at the same time: catches deadlocks, lost updates and duplicate ids. */
  @Test
  void concurrentTransfersBothDirections() throws Exception {
    Bank b = new Bank(Map.of("A", 1000L, "B", 1000L));
    Set<String> ids = ConcurrentHashMap.newKeySet();

    parallel(100, i -> {
      TransferRequest r = i % 2 == 0 ? new TransferRequest("A", "B", 1) : new TransferRequest("B", "A", 1);
      for (int j = 0; j < 100; j++) {
        ids.add(b.transfer(r).id());
      }
    });

    assertBalance(b, "A", 1000);
    assertBalance(b, "B", 1000);
    assertEquals(10_000, ids.size(), "unique transfer ids");
    for (String id : ids) {
      b.getTransfer(id); // must not throw
    }
  }

  // ------------------------------------------------------------ Task 2 (stretch)

  @Test
  void idempotentRetriesMoveMoneyOnce() throws Exception {
    skipIfStretchNotStarted();
    Bank b = new Bank(Map.of("A", 100L, "B", 0L));
    TransferRequest req = new TransferRequest("A", "B", 10);
    List<Transfer> results = new CopyOnWriteArrayList<>();

    parallel(20, i -> results.add(b.transferIdempotent("key-1", req)));

    assertEquals(1, Set.copyOf(results).size(), "all retries must return the same response");
    assertBalance(b, "A", 90);
    assertBalance(b, "B", 10);
  }

  @Test
  void sameKeyDifferentRequestConflicts() {
    skipIfStretchNotStarted();
    Bank b = new Bank(Map.of("A", 100L, "B", 0L));

    b.transferIdempotent("key-1", new TransferRequest("A", "B", 10));
    BankException e = assertThrows(BankException.class,
        () -> b.transferIdempotent("key-1", new TransferRequest("A", "B", 20)));

    assertEquals(Reason.IDEMPOTENCY_CONFLICT, e.reason());
    assertBalance(b, "A", 90);
  }

  @Test
  void differentKeysAreDifferentTransfers() {
    skipIfStretchNotStarted();
    Bank b = new Bank(Map.of("A", 100L, "B", 0L));
    TransferRequest req = new TransferRequest("A", "B", 10);

    Transfer t1 = b.transferIdempotent("key-1", req);
    Transfer t2 = b.transferIdempotent("key-2", req);

    assertNotEquals(t1.id(), t2.id());
    assertBalance(b, "A", 80);
  }

  // ------------------------------------------------------------ helpers

  private static void assertBalance(Bank b, String account, long want) {
    assertEquals(want, b.balance(account).orElseThrow(), "balance(" + account + ")");
  }

  /** Runs fn(0..n-1) on n threads released at the same moment; fails on any exception or after 5s (deadlock). */
  private static void parallel(int n, IntConsumer fn) throws InterruptedException {
    ExecutorService pool = Executors.newFixedThreadPool(n);
    CountDownLatch start = new CountDownLatch(1);
    List<Throwable> errors = new CopyOnWriteArrayList<>();
    for (int i = 0; i < n; i++) {
      int idx = i;
      pool.submit(() -> {
        try {
          start.await();
          fn.accept(idx);
        } catch (Throwable t) {
          errors.add(t);
        }
      });
    }
    start.countDown();
    pool.shutdown();
    if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
      pool.shutdownNow();
      fail("threads did not finish in 5s: deadlock?");
    }
    if (!errors.isEmpty()) {
      fail("unexpected exception in worker: " + errors.get(0), errors.get(0));
    }
  }

  private static void skipIfStretchNotStarted() {
    Bank probe = new Bank(Map.of("A", 1L, "B", 0L));
    try {
      probe.transferIdempotent("probe", new TransferRequest("A", "B", 1));
    } catch (UnsupportedOperationException e) {
      Assumptions.abort("stretch task not started");
    }
  }
}
