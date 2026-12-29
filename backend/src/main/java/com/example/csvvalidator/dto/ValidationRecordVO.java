package com.example.csvvalidator.dto;

import java.util.List;

public record ValidationRecordVO(
        int seq,
        String name,
        String email,
        String department,
        boolean valid,
        List<String> errors
) {
}
