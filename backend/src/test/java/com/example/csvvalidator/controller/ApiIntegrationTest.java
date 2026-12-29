package com.example.csvvalidator.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.csvvalidator.mapper.UploadMapper;
import com.example.csvvalidator.mapper.ValidationRecordMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    private static final Path DB_FILE = createTempDbFile();

    @DynamicPropertySource
    static void sqliteProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + DB_FILE.toAbsolutePath());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UploadMapper uploadMapper;

    @Autowired
    private ValidationRecordMapper recordMapper;

    @BeforeEach
    void cleanDatabase() {
        recordMapper.delete(new QueryWrapper<>());
        uploadMapper.delete(new QueryWrapper<>());
    }

    @Test
    void uploadSampleCsvReturnsExpectedStatsAndRecords() throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/uploads")
                        .file(fixture("sample.csv", "csv")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("sample.csv"))
                .andExpect(jsonPath("$.stats.total").value(6))
                .andExpect(jsonPath("$.stats.valid").value(3))
                .andExpect(jsonPath("$.stats.invalid").value(3))
                .andExpect(jsonPath("$.records.length()").value(6))
                .andExpect(jsonPath("$.records[0].seq").value(1))
                .andExpect(jsonPath("$.records[0].valid").value(true))
                .andExpect(jsonPath("$.records[0].name").value("张三"))
                .andExpect(jsonPath("$.records[0].email").value("zhangsan@example.com"))
                .andExpect(jsonPath("$.records[0].department").value("研发"))
                .andExpect(jsonPath("$.records[0].errors.length()").value(0))
                .andExpect(jsonPath("$.records[1].valid").value(true))
                .andExpect(jsonPath("$.records[2].seq").value(3))
                .andExpect(jsonPath("$.records[2].email").value("ZHANGSAN@example.com"))
                .andExpect(jsonPath("$.records[2].valid").value(false))
                .andExpect(jsonPath("$.records[2].errors[0]").value("邮箱重复（与第 1 条记录重复）"))
                .andExpect(jsonPath("$.records[3].valid").value(false))
                .andExpect(jsonPath("$.records[3].name").value(""))
                .andExpect(jsonPath("$.records[3].errors[0]").value("姓名不能为空"))
                .andExpect(jsonPath("$.records[4].valid").value(false))
                .andExpect(jsonPath("$.records[4].email").value("invalid-email"))
                .andExpect(jsonPath("$.records[4].errors[0]").value("邮箱格式不正确"))
                .andExpect(jsonPath("$.records[5].valid").value(true))
                .andExpect(jsonPath("$.records[5].name").value("孙七,实习"))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        long uploadId = body.get("id").asLong();
        assertThat(uploadId).isPositive();
        assertThat(body.get("uploadedAt").asText())
                .matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}Z");

        assertThat(uploadMapper.selectCount(new QueryWrapper<>())).isEqualTo(1);
        assertThat(recordMapper.selectCount(new QueryWrapper<>())).isEqualTo(6);

        mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(uploadId))
                .andExpect(jsonPath("$[0].filename").value("sample.csv"))
                .andExpect(jsonPath("$[0].stats.total").value(6))
                .andExpect(jsonPath("$[0].stats.valid").value(3))
                .andExpect(jsonPath("$[0].stats.invalid").value(3));

        mockMvc.perform(get("/api/history/{id}", uploadId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(uploadId))
                .andExpect(jsonPath("$.stats.total").value(6))
                .andExpect(jsonPath("$.records.length()").value(6))
                .andExpect(jsonPath("$.records[2].errors[0]").value("邮箱重复（与第 1 条记录重复）"))
                .andExpect(jsonPath("$.records[5].name").value("孙七,实习"));
    }

    @Test
    void downloadValidAndInvalidCsvForSample() throws Exception {
        long uploadId = uploadAndGetId(fixture("sample.csv", "csv"));

        MvcResult validResult = mockMvc.perform(get("/api/history/{id}/download/valid.csv", uploadId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"valid.csv\""))
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();
        byte[] validBytes = validResult.getResponse().getContentAsByteArray();
        assertThat(new String(validBytes, StandardCharsets.UTF_8)).doesNotStartWith("\uFEFF");
        List<List<String>> validRows = parseCsv(validBytes);
        assertThat(validRows).hasSize(4);
        assertThat(validRows.get(0)).containsExactly("name", "email", "department");
        assertThat(validRows.get(1)).containsExactly("张三", "zhangsan@example.com", "研发");
        assertThat(validRows.get(2)).containsExactly("李四", "lisi@example.com", "测试");
        assertThat(validRows.get(3)).containsExactly("孙七,实习", "sunqi@example.com", "研发");

        MvcResult invalidResult = mockMvc.perform(get("/api/history/{id}/download/invalid.csv", uploadId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"invalid.csv\""))
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();
        List<List<String>> invalidRows = parseCsv(invalidResult.getResponse().getContentAsByteArray());
        assertThat(invalidRows).hasSize(4);
        assertThat(invalidRows.get(0)).containsExactly("name", "email", "department", "seq", "errors");
        assertThat(invalidRows.get(1))
                .containsExactly("王五", "ZHANGSAN@example.com", "运营", "3", "邮箱重复（与第 1 条记录重复）");
        assertThat(invalidRows.get(2))
                .containsExactly("", "empty@example.com", "研发", "4", "姓名不能为空");
        assertThat(invalidRows.get(3))
                .containsExactly("赵六", "invalid-email", "财务", "5", "邮箱格式不正确");
    }

    @Test
    void uploadSkipsBlankLinesAndValidatesCommaOnlyLine() throws Exception {
        mockMvc.perform(multipart("/api/uploads")
                        .file(fixture("extra-cases.csv", "csv")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.total").value(8))
                .andExpect(jsonPath("$.stats.valid").value(2))
                .andExpect(jsonPath("$.stats.invalid").value(6))
                .andExpect(jsonPath("$.records[0].seq").value(1))
                .andExpect(jsonPath("$.records[0].errors[0]").value("姓名不能为空"))
                .andExpect(jsonPath("$.records[0].errors[1]").value("邮箱不能为空"))
                .andExpect(jsonPath("$.records[1].seq").value(2))
                .andExpect(jsonPath("$.records[1].valid").value(true))
                .andExpect(jsonPath("$.records[2].seq").value(3))
                .andExpect(jsonPath("$.records[2].errors[0]").value("邮箱重复（与第 2 条记录重复）"))
                .andExpect(jsonPath("$.records[5].errors[0]").value("邮箱重复（与第 2 条记录重复）"))
                .andExpect(jsonPath("$.records[6].seq").value(7))
                .andExpect(jsonPath("$.records[6].name").value("孙七,实习"))
                .andExpect(jsonPath("$.records[7].errors[0]").value("邮箱重复（与第 7 条记录重复）"));
    }

    @Test
    void headerOnlyUploadSucceedsWithZeroStatsAndHeaderOnlyDownloads() throws Exception {
        long uploadId = uploadAndGetId(csvFile("header-only.csv", "name,email,department\n"));

        mockMvc.perform(get("/api/history/{id}", uploadId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.total").value(0))
                .andExpect(jsonPath("$.stats.valid").value(0))
                .andExpect(jsonPath("$.stats.invalid").value(0))
                .andExpect(jsonPath("$.records.length()").value(0));

        MvcResult validResult = mockMvc.perform(get("/api/history/{id}/download/valid.csv", uploadId))
                .andExpect(status().isOk())
                .andReturn();
        List<List<String>> validRows = parseCsv(validResult.getResponse().getContentAsByteArray());
        assertThat(validRows).hasSize(1);
        assertThat(validRows.get(0)).containsExactly("name", "email", "department");

        MvcResult invalidResult = mockMvc.perform(get("/api/history/{id}/download/invalid.csv", uploadId))
                .andExpect(status().isOk())
                .andReturn();
        List<List<String>> invalidRows = parseCsv(invalidResult.getResponse().getContentAsByteArray());
        assertThat(invalidRows).hasSize(1);
        assertThat(invalidRows.get(0)).containsExactly("name", "email", "department", "seq", "errors");
    }

    @Test
    void failedUploadsReturnReadableErrorsAndDoNotWriteHistory() throws Exception {
        assertUploadError(csvFile("empty.csv", ""), "EMPTY_FILE");
        assertUploadError(csvFile("whitespace.csv", " \n \n"), "EMPTY_FILE");
        assertUploadError(csvFile("missing.csv", "name,email\n张三,a@b.com\n"), "MISSING_COLUMNS");
        assertUploadError(csvFile("case.csv", "Name,email,department\n张三,a@b.com,研发\n"), "MISSING_COLUMNS");
        assertUploadError(csvFile("unclosed.csv", "name,email,department\n\"张三,a@b.com,研发\n"),
                "CSV_PARSE_ERROR");
        assertUploadError(csvFile("mismatch.csv", "name,email,department\n张三,a@b.com\n"),
                "CSV_PARSE_ERROR");
        assertUploadError(new MockMultipartFile("file", "notes.txt", "text/plain",
                "name,email,department\n".getBytes(StandardCharsets.UTF_8)), "INVALID_FILE_TYPE");
        assertUploadError(new MockMultipartFile("file", "bad-encoding.csv", "text/csv",
                new byte[]{(byte) 0xFF, (byte) 0xFE, (byte) 0xFD, 0x00}), "INVALID_ENCODING");

        mockMvc.perform(multipart("/api/uploads"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_REQUIRED"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/uploads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_REQUIRED"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        assertThat(uploadMapper.selectCount(new QueryWrapper<>())).isZero();
        assertThat(recordMapper.selectCount(new QueryWrapper<>())).isZero();
    }

    @Test
    void historyIsDescendingAndDetailHandlesUnknownIds() throws Exception {
        long firstId = uploadAndGetId(csvFile("first.csv", "name,email,department\n张三,a@b.com,研发\n"));
        long secondId = uploadAndGetId(csvFile("second.csv", "name,email,department\n李四,b@b.com,测试\n"));

        mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(secondId))
                .andExpect(jsonPath("$[0].filename").value("second.csv"))
                .andExpect(jsonPath("$[1].id").value(firstId))
                .andExpect(jsonPath("$[1].filename").value("first.csv"));

        mockMvc.perform(get("/api/history/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("HISTORY_NOT_FOUND"));
        mockMvc.perform(get("/api/history/{id}/download/valid.csv", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("HISTORY_NOT_FOUND"));
        mockMvc.perform(get("/api/history/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void preservesInputColumnOrderAndIgnoresExtraColumns() throws Exception {
        long uploadId = uploadAndGetId(csvFile("reordered.csv",
                "department,email,name,remark\n研发,a@b.com,张三,备注\n测试,b@b.com,李四,备注2\n"));

        mockMvc.perform(get("/api/history/{id}", uploadId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.total").value(2))
                .andExpect(jsonPath("$.records[0].name").value("张三"))
                .andExpect(jsonPath("$.records[0].department").value("研发"));

        MvcResult validResult = mockMvc.perform(get("/api/history/{id}/download/valid.csv", uploadId))
                .andExpect(status().isOk())
                .andReturn();
        List<List<String>> validRows = parseCsv(validResult.getResponse().getContentAsByteArray());
        assertThat(validRows).hasSize(3);
        assertThat(validRows.get(0)).containsExactly("department", "email", "name");
        assertThat(validRows.get(1)).containsExactly("研发", "a@b.com", "张三");
        assertThat(validRows.get(2)).containsExactly("测试", "b@b.com", "李四");

        MvcResult invalidResult = mockMvc.perform(get("/api/history/{id}/download/invalid.csv", uploadId))
                .andExpect(status().isOk())
                .andReturn();
        List<List<String>> invalidRows = parseCsv(invalidResult.getResponse().getContentAsByteArray());
        assertThat(invalidRows).hasSize(1);
        assertThat(invalidRows.get(0)).containsExactly("department", "email", "name", "seq", "errors");
    }

    @Test
    void supportsBomAndUppercaseCsvExtension() throws Exception {
        byte[] withBom = ("\uFEFFname,email,department\n张三,a@b.com,研发\n")
                .getBytes(StandardCharsets.UTF_8);
        mockMvc.perform(multipart("/api/uploads")
                        .file(new MockMultipartFile("file", "BOM.CSV", "text/csv", withBom)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("BOM.CSV"))
                .andExpect(jsonPath("$.stats.total").value(1))
                .andExpect(jsonPath("$.stats.valid").value(1));
    }

    @Test
    void openApiDocsAreAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("CSV 数据校验台 API"))
                .andExpect(jsonPath("$.paths['/api/uploads']").exists())
                .andExpect(jsonPath("$.paths['/api/history']").exists());
    }

    private void assertUploadError(MockMultipartFile file, String expectedCode) throws Exception {
        mockMvc.perform(multipart("/api/uploads").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(expectedCode))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private long uploadAndGetId(MockMultipartFile file) throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/uploads").file(file))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        return body.get("id").asLong();
    }

    private MockMultipartFile fixture(String name, String extension) throws IOException {
        byte[] bytes = new ClassPathResource("fixtures/" + name).getInputStream().readAllBytes();
        return new MockMultipartFile("file", name, "text/csv", bytes);
    }

    private MockMultipartFile csvFile(String filename, String content) {
        return new MockMultipartFile("file", filename, "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }

    private List<List<String>> parseCsv(byte[] bytes) throws Exception {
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

    private static Path createTempDbFile() {
        try {
            Path dir = Files.createTempDirectory("csv-validator-it-");
            Path db = dir.resolve("test.db");
            dir.toFile().deleteOnExit();
            db.toFile().deleteOnExit();
            return db;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create temp sqlite file", e);
        }
    }
}
