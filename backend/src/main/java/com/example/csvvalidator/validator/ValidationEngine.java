package com.example.csvvalidator.validator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.example.csvvalidator.parser.ParsedCsv;
import com.example.csvvalidator.parser.RawRow;

/**
 * Pure validation rules from the assignment specification:
 * 1. trim every field, empty/blank = empty
 * 2. required name and email; format check only for non-empty email
 * 3. deduplicate remaining valid candidates by email (case-insensitive), keep first
 * 4. invalid records do not occupy an email
 */
@Component
public class ValidationEngine {

    public static final String ERROR_NAME_REQUIRED = "姓名不能为空";
    public static final String ERROR_EMAIL_REQUIRED = "邮箱不能为空";
    public static final String ERROR_EMAIL_FORMAT = "邮箱格式不正确";

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    public ValidationOutcome validate(ParsedCsv parsed) {
        List<ValidationRecordResult> results = new ArrayList<>();
        Map<String, Integer> firstValidSeqByEmail = new HashMap<>();

        int seq = 0;
        int validCount = 0;
        int invalidCount = 0;

        for (RawRow row : parsed.rows()) {
            seq++;
            String name = strip(row.name());
            String email = strip(row.email());
            String department = strip(row.department());

            List<String> errors = new ArrayList<>();
            if (name.isEmpty()) {
                errors.add(ERROR_NAME_REQUIRED);
            }
            if (email.isEmpty()) {
                errors.add(ERROR_EMAIL_REQUIRED);
            } else if (!EMAIL_PATTERN.matcher(email).matches()) {
                errors.add(ERROR_EMAIL_FORMAT);
            }

            if (errors.isEmpty()) {
                String key = email.toLowerCase(Locale.ROOT);
                Integer firstSeq = firstValidSeqByEmail.get(key);
                if (firstSeq == null) {
                    firstValidSeqByEmail.put(key, seq);
                } else {
                    errors.add("邮箱重复（与第 " + firstSeq + " 条记录重复）");
                }
            }

            boolean valid = errors.isEmpty();
            if (valid) {
                validCount++;
            } else {
                invalidCount++;
            }
            results.add(new ValidationRecordResult(
                    seq, name, email, department, valid, List.copyOf(errors)));
        }

        return new ValidationOutcome(parsed.columns(), List.copyOf(results), seq, validCount, invalidCount);
    }

    private String strip(String value) {
        return value == null ? "" : value.strip();
    }
}
