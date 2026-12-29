package com.example.csvvalidator.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.mock.web.MockMultipartFile;

import com.example.csvvalidator.CsvValidatorApplication;
import com.example.csvvalidator.dto.HistorySummaryVO;
import com.example.csvvalidator.dto.UploadDetailVO;

/**
 * Simulates restarting the service: two independent Spring contexts share the same SQLite file.
 * The second context must still expose history, detail and re-downloaded CSV files.
 */
class RestartPersistenceTest {

    @Test
    void historyDetailAndDownloadRemainAvailableAfterRestart() throws Exception {
        Path dir = Files.createTempDirectory("csv-validator-restart-");
        Path db = dir.resolve("restart.db");
        String datasourceUrl = "jdbc:sqlite:" + db.toAbsolutePath();

        long uploadId;
        try (ConfigurableApplicationContext first = startContext(datasourceUrl)) {
            UploadService uploadService = first.getBean(UploadService.class);
            MockMultipartFile file = new MockMultipartFile("file", "sample.csv", "text/csv",
                    sampleCsv().getBytes(StandardCharsets.UTF_8));
            uploadId = uploadService.process(file).id();
        }

        try (ConfigurableApplicationContext second = startContext(datasourceUrl)) {
            HistoryService historyService = second.getBean(HistoryService.class);

            List<HistorySummaryVO> history = historyService.list();
            assertThat(history).hasSize(1);
            assertThat(history.get(0).id()).isEqualTo(uploadId);
            assertThat(history.get(0).filename()).isEqualTo("sample.csv");
            assertThat(history.get(0).stats().total()).isEqualTo(6);
            assertThat(history.get(0).stats().valid()).isEqualTo(3);
            assertThat(history.get(0).stats().invalid()).isEqualTo(3);

            UploadDetailVO detail = historyService.detail(uploadId);
            assertThat(detail.records()).hasSize(6);
            assertThat(detail.records().get(2).errors())
                    .containsExactly("邮箱重复（与第 1 条记录重复）");
            assertThat(detail.records().get(5).name()).isEqualTo("孙七,实习");

            String validCsv = new String(historyService.exportCsv(uploadId, true), StandardCharsets.UTF_8);
            String invalidCsv = new String(historyService.exportCsv(uploadId, false), StandardCharsets.UTF_8);

            assertThat(validCsv).contains("name,email,department\r\n")
                    .contains("张三,zhangsan@example.com,研发\r\n")
                    .contains("\"孙七,实习\",sunqi@example.com,研发\r\n");
            assertThat(invalidCsv).contains("name,email,department,seq,errors\r\n")
                    .contains("王五,ZHANGSAN@example.com,运营,3,邮箱重复（与第 1 条记录重复）\r\n")
                    .contains(",empty@example.com,研发,4,姓名不能为空\r\n");
        }
    }

    private ConfigurableApplicationContext startContext(String datasourceUrl) {
        return new SpringApplicationBuilder(CsvValidatorApplication.class)
                .web(WebApplicationType.NONE)
                .run(
                        "--spring.datasource.url=" + datasourceUrl,
                        "--spring.sql.init.mode=always",
                        "--springdoc.api-docs.enabled=false",
                        "--springdoc.swagger-ui.enabled=false",
                        "--logging.level.root=WARN");
    }

    private String sampleCsv() {
        return "name,email,department\n"
                + "张三,zhangsan@example.com,研发\n"
                + "李四,lisi@example.com,测试\n"
                + "王五, ZHANGSAN@example.com ,运营\n"
                + ",empty@example.com,研发\n"
                + "赵六,invalid-email,财务\n"
                + "\"孙七,实习\",sunqi@example.com,研发\n";
    }
}
