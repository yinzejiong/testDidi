package com.example.csvvalidator.validator;

import java.util.List;

public record ValidationRecordResult(
        int seq,
        String name,
        String email,
        String department,
        boolean valid,
        List<String> errors
) {
}
