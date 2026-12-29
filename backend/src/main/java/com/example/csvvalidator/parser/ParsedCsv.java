package com.example.csvvalidator.parser;

import java.util.List;

/**
 * Result of parsing a CSV file: required column order (as found in the original header)
 * plus raw, un-trimmed data rows extracted in document order.
 */
public record ParsedCsv(List<String> columns, List<RawRow> rows) {
}
