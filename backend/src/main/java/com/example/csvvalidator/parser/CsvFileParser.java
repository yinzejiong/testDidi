package com.example.csvvalidator.parser;

import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import com.example.csvvalidator.exception.BusinessException;
import com.example.csvvalidator.exception.ErrorCode;

/**
 * Decodes UTF-8 (optional BOM) bytes and parses CSV into raw rows.
 * All structural failures are reported as {@link BusinessException}.
 */
@Component
public class CsvFileParser {

    private static final List<String> REQUIRED_COLUMNS = List.of("name", "email", "department");

    public ParsedCsv parse(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new BusinessException(ErrorCode.EMPTY_FILE);
        }
        String text = decodeUtf8(bytes);
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        if (text.strip().isEmpty()) {
            throw new BusinessException(ErrorCode.EMPTY_FILE);
        }

        List<List<String>> records = readCsvRecords(text);
        if (records.isEmpty()) {
            throw new BusinessException(ErrorCode.EMPTY_FILE);
        }

        List<String> headerValues = records.get(0);
        Map<String, Integer> columnIndex = new HashMap<>();
        List<String> columns = new ArrayList<>();

        for (int i = 0; i < headerValues.size(); i++) {
            String headerName = safe(headerValues.get(i)).strip();
            if (REQUIRED_COLUMNS.contains(headerName)) {
                if (columnIndex.containsKey(headerName)) {
                    throw new BusinessException(ErrorCode.CSV_PARSE_ERROR,
                            "CSV 解析失败：表头存在重复列 " + headerName);
                }
                columnIndex.put(headerName, i);
                columns.add(headerName);
            }
        }

        List<String> missing = new ArrayList<>();
        for (String required : REQUIRED_COLUMNS) {
            if (!columnIndex.containsKey(required)) {
                missing.add(required);
            }
        }
        if (!missing.isEmpty()) {
            throw new BusinessException(ErrorCode.MISSING_COLUMNS,
                    "缺少必需列：" + String.join(", ", missing)
                            + "（表头需包含 name、email、department，且区分大小写）");
        }

        int expectedColumns = headerValues.size();
        List<RawRow> rows = new ArrayList<>();
        for (int i = 1; i < records.size(); i++) {
            List<String> values = records.get(i);
            int dataIndex = i; // header is record 1; data records start from 1
            if (values.size() != expectedColumns) {
                throw new BusinessException(ErrorCode.CSV_PARSE_ERROR,
                        "CSV 解析失败：第 " + dataIndex + " 条数据记录字段数与表头不一致（表头 "
                                + expectedColumns + " 列，实际 " + values.size() + " 列）");
            }
            rows.add(new RawRow(
                    values.get(columnIndex.get("name")),
                    values.get(columnIndex.get("email")),
                    values.get(columnIndex.get("department"))
            ));
        }
        return new ParsedCsv(List.copyOf(columns), List.copyOf(rows));
    }

    private String decodeUtf8(byte[] bytes) {
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            return decoder.decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw new BusinessException(ErrorCode.INVALID_ENCODING);
        }
    }

    private List<List<String>> readCsvRecords(String text) {
        List<List<String>> records = new ArrayList<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setIgnoreEmptyLines(false)
                .build();
        try (CSVParser parser = format.parse(new StringReader(text))) {
            for (CSVRecord record : parser) {
                if (isBlankLine(record)) {
                    continue;
                }
                List<String> values = new ArrayList<>(record.size());
                for (int i = 0; i < record.size(); i++) {
                    values.add(safe(record.get(i)));
                }
                records.add(values);
            }
        } catch (IOException | RuntimeException e) {
            throw new BusinessException(ErrorCode.CSV_PARSE_ERROR, "CSV 解析失败：" + detail(e));
        }
        return records;
    }

    /**
     * Blank physical lines and whitespace-only physical lines are ignored.
     * A line with delimiters such as ",, " has 3 fields and must still be validated.
     */
    private boolean isBlankLine(CSVRecord record) {
        if (record.size() == 0) {
            return true;
        }
        if (record.size() == 1) {
            return safe(record.get(0)).strip().isEmpty();
        }
        return false;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String detail(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            return e.getClass().getSimpleName();
        }
        if (message.contains("EOF reached before encapsulated token finished")) {
            Matcher matcher = Pattern.compile("startline (\\d+)").matcher(message);
            String line = matcher.find() ? "第 " + matcher.group(1) + " 行" : "";
            return line + "存在未闭合的引号，请检查引号是否成对闭合";
        }
        return message;
    }
}
