package com.example.demo.member4;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

@Component
public class BankAccountValidator implements Validator {
    public boolean supports(Class<?> type) { return BankAccountForm.class.isAssignableFrom(type); }
    public void validate(Object input, Errors errors) {
        fieldErrors((BankAccountForm) input).forEach((field, message) -> {
            if (!errors.hasFieldErrors(field)) errors.rejectValue(field, "invalid", message);
        });
    }
    static Map<String,String> fieldErrors(BankAccountForm form) {
        var errors = new LinkedHashMap<String,String>();
        if (!BankingDemoState.BANKS.contains(form.getBank())) errors.put("bank", "Select a bank from the list.");
        if (form.getHolder().isBlank() || form.getHolder().length() > 80) errors.put("holder", "Enter an account holder name of 1–80 characters.");
        if (!form.getNumber().matches("[0-9]{8,18}")) errors.put("number", "Enter an account number with 8–18 digits, without spaces. This is demo format validation.");
        if (form.getNickname().length() > 35) errors.put("nickname", "Keep the nickname within 35 characters.");
        return errors;
    }
}
