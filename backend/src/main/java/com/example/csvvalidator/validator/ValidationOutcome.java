package com.example.csvvalidator.validator;

import java.util.List;

public record ValidationOutcome(
        List<String> columns,
        List<ValidationRecordResult> records,
        int total,
        int valid,
        int invalid
) {
}
