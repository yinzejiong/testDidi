package com.example.csvvalidator.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.csvvalidator.entity.UploadDO;
import com.example.csvvalidator.entity.ValidationRecordDO;
import com.example.csvvalidator.exception.BusinessException;
import com.example.csvvalidator.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Generates downloadable CSV content from persisted history data.
 * - valid.csv: original three columns (original header order), header always kept
 * - invalid.csv: original three columns + seq + errors, header always kept
 * RFC 4180 escaping: only values containing comma, quote, CR or LF are quoted;
 * empty values stay unquoted. UTF-8 without BOM, CRLF record separator.
 */
@Service
public class CsvExportService {

    private final ObjectMapper objectMapper;

    public CsvExportService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public byte[] exportValid(UploadDO upload, List<ValidationRecordDO> records) {
        List<String> columns = readColumns(upload.getColumnsJson());
        List<List<String>> rows = new ArrayList<>();
        for (ValidationRecordDO record : records) {
            if (isValid(record)) {
                rows.add(rowForColumns(columns, record));
            }
        }
        return writeCsv(columns, rows);
    }

    public byte[] exportInvalid(UploadDO upload, List<ValidationRecordDO> records) {
        List<String> columns = readColumns(upload.getColumnsJson());
        List<String> header = new ArrayList<>(columns);
        header.add("seq");
        header.add("errors");

        List<List<String>> rows = new ArrayList<>();
        for (ValidationRecordDO record : records) {
            if (!isValid(record)) {
                List<String> row = new ArrayList<>(rowForColumns(columns, record));
                row.add(String.valueOf(record.getSeq()));
                row.add(String.join("；", readErrors(record.getErrors())));
                rows.add(row);
            }
        }
        return writeCsv(header, rows);
    }

    private byte[] writeCsv(List<String> header, List<List<String>> rows) {
        StringBuilder out = new StringBuilder();
        appendRow(out, header);
        for (List<String> row : rows) {
            appendRow(out, row);
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void appendRow(StringBuilder out, List<String> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(escape(values.get(i)));
        }
        out.append("\r\n");
    }

    private String escape(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        boolean needQuote = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needQuote) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private List<String> rowForColumns(List<String> columns, ValidationRecordDO record) {
        List<String> row = new ArrayList<>(columns.size());
        for (String column : columns) {
            row.add(switch (column) {
                case "name" -> safe(record.getName());
                case "email" -> safe(record.getEmail());
                case "department" -> safe(record.getDepartment());
                default -> "";
            });
        }
        return row;
    }

    private boolean isValid(ValidationRecordDO record) {
        return Integer.valueOf(1).equals(record.getValid());
    }

    private List<String> readColumns(String columnsJson) {
        try {
            return objectMapper.readValue(columnsJson, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "历史数据解析失败");
        }
    }

    private List<String> readErrors(String errorsJson) {
        if (errorsJson == null || errorsJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(errorsJson, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "历史数据解析失败");
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
