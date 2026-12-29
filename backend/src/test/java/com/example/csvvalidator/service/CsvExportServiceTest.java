package com.example.csvvalidator.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;

import com.example.csvvalidator.entity.UploadDO;
import com.example.csvvalidator.entity.ValidationRecordDO;
import com.fasterxml.jackson.databind.ObjectMapper;

class CsvExportServiceTest {

    private final CsvExportService service = new CsvExportService(new ObjectMapper());

    @Test
    void validExportUsesOriginalColumnOrderAndQuotesCommaValues() throws Exception {
        UploadDO upload = upload("[\"department\",\"email\",\"name\"]");
        List<ValidationRecordDO> records = List.of(
                record(1, "张三", "a@b.com", "研发", 1, "[]"),
                record(2, "孙七,实习", "sunqi@example.com", "研发", 1, "[]"),
                record(3, "赵六", "bad", "财务", 0, "[\"邮箱格式不正确\"]"));

        byte[] bytes = service.exportValid(upload, records);

        assertThat(new String(bytes, StandardCharsets.UTF_8)).contains("\"孙七,实习\"");
        List<List<String>> rows = parse(bytes);
        assertThat(rows).hasSize(3);
        assertThat(rows.get(0)).containsExactly("department", "email", "name");
        assertThat(rows.get(1)).containsExactly("研发", "a@b.com", "张三");
        assertThat(rows.get(2)).containsExactly("研发", "sunqi@example.com", "孙七,实习");
    }

    @Test
    void invalidExportAddsSeqAndAllErrors() throws Exception {
        UploadDO upload = upload("[\"name\",\"email\",\"department\"]");
        List<ValidationRecordDO> records = List.of(
                record(1, "张三", "a@b.com", "研发", 1, "[]"),
                record(2, "", "bad-email", "研发", 0,
                        "[\"姓名不能为空\",\"邮箱格式不正确\"]"),
                record(3, "李四", "a@b.com", "测试", 0,
                        "[\"邮箱重复（与第 1 条记录重复）\"]"));

        byte[] bytes = service.exportInvalid(upload, records);

        String raw = new String(bytes, StandardCharsets.UTF_8);
        assertThat(raw).contains("\r\n,bad-email,研发,2,姓名不能为空；邮箱格式不正确\r\n");
        assertThat(raw).doesNotContain("\"\"");

        List<List<String>> rows = parse(bytes);
        assertThat(rows).hasSize(3);
        assertThat(rows.get(0)).containsExactly("name", "email", "department", "seq", "errors");
        assertThat(rows.get(1)).containsExactly("", "bad-email", "研发", "2", "姓名不能为空；邮箱格式不正确");
        assertThat(rows.get(2)).containsExactly("李四", "a@b.com", "测试", "3", "邮箱重复（与第 1 条记录重复）");
    }

    @Test
    void headerOnlyExportsContainOnlyHeaders() throws Exception {
        UploadDO upload = upload("[\"name\",\"email\",\"department\"]");

        List<List<String>> validRows = parse(service.exportValid(upload, List.of()));
        List<List<String>> invalidRows = parse(service.exportInvalid(upload, List.of()));

        assertThat(validRows).hasSize(1);
        assertThat(validRows.get(0)).containsExactly("name", "email", "department");
        assertThat(invalidRows).hasSize(1);
        assertThat(invalidRows.get(0)).containsExactly("name", "email", "department", "seq", "errors");
    }

    private UploadDO upload(String columnsJson) {
        UploadDO upload = new UploadDO();
        upload.setColumnsJson(columnsJson);
        return upload;
    }

    private ValidationRecordDO record(int seq, String name, String email, String department,
                                      int valid, String errorsJson) {
        ValidationRecordDO record = new ValidationRecordDO();
        record.setSeq(seq);
        record.setName(name);
        record.setEmail(email);
        record.setDepartment(department);
        record.setValid(valid);
        record.setErrors(errorsJson);
        return record;
    }

    private List<List<String>> parse(byte[] bytes) throws Exception {
        List<List<String>> rows = new ArrayList<>();
        try (CSVParser parser = CSVFormat.DEFAULT.builder()
                .setIgnoreEmptyLines(false)
                .build()
                .parse(new StringReader(new String(bytes, StandardCharsets.UTF_8)))) {
            for (CSVRecord record : parser) {
                List<String> row = new ArrayList<>();
                for (int i = 0; i < record.size(); i++) {
                    row.add(record.get(i));
                }
                rows.add(row);
            }
        }
        return rows;
    }
}
