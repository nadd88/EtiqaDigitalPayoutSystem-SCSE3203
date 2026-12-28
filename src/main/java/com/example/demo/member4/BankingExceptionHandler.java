package com.example.demo.member4;

import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice(assignableTypes={BankingController.class, StaffWithdrawalController.class})
public class BankingExceptionHandler {
    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    org.springframework.web.servlet.ModelAndView unavailable(RuntimeException error) {
        return new org.springframework.web.servlet.ModelAndView("error/503", java.util.Map.of(), org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE);
    }
}
