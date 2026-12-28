package com.example.demo.member4;

import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice(assignableTypes={BankingController.class, StaffWithdrawalController.class})
public class BankingExceptionHandler {
    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ResponseEntity<String> unavailable(RuntimeException error) {
        return ResponseEntity.status(503).contentType(MediaType.TEXT_HTML).body("""
            <!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Banking temporarily unavailable</title><main><h1>Banking is temporarily unavailable</h1>
            <p>We could not confirm this operation. Check your saved history before trying again.</p>
            <p><a href="/banking/withdrawals">Return to withdrawal history</a> · <a href="/">Home</a></p></main></html>
            """);
    }
}
