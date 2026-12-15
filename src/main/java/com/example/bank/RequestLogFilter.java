package com.example.bank;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Already done: one log line per request, with request_id (MDC) and duration.
@Component
public class RequestLogFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger("request");

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    String id = req.getHeader("X-Request-Id");
    if (id == null || id.isBlank()) {
      id = UUID.randomUUID().toString().substring(0, 16);
    }
    MDC.put("request_id", id);
    res.setHeader("X-Request-Id", id);
    long start = System.nanoTime();
    try {
      chain.doFilter(req, res);
    } finally {
      log.info("method={} path={} status={} duration_ms={}",
          req.getMethod(), req.getRequestURI(), res.getStatus(), (System.nanoTime() - start) / 1_000_000);
      MDC.remove("request_id");
    }
  }
}
