package com.example.csvvalidator.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.example.csvvalidator.exception.BusinessException;
import com.example.csvvalidator.exception.ErrorCode;

class CsvFileParserTest {

    private final CsvFileParser parser = new CsvFileParser();

    @Test
    void parsesSampleWithQuotedCommaAndPreservesRawValues() {
        ParsedCsv parsed = parser.parse(csv(
                "name,email,department\n"
                        + "张三,zhangsan@example.com,研发\n"
                        + "李四,lisi@example.com,测试\n"
                        + "王五, ZHANGSAN@example.com ,运营\n"
                        + ",empty@example.com,研发\n"
                        + "赵六,invalid-email,财务\n"
                        + "\"孙七,实习\",sunqi@example.com,研发\n"));

        assertThat(parsed.columns()).containsExactly("name", "email", "department");
        assertThat(parsed.rows()).hasSize(6);
        assertThat(parsed.rows().get(0).name()).isEqualTo("张三");
        assertThat(parsed.rows().get(2).email()).isEqualTo(" ZHANGSAN@example.com ");
        assertThat(parsed.rows().get(5).name()).isEqualTo("孙七,实习");
        assertThat(parsed.rows().get(5).department()).isEqualTo("研发");
    }

    @Test
    void ignoresBlankAndWhitespaceLinesButKeepsCommaOnlyRow() {
        ParsedCsv parsed = parser.parse(csv(
                "\n   \nname,email,department\n\n   \n,, \n张三,a@b.com,研发\n\n"));

        assertThat(parsed.rows()).hasSize(2);
        assertThat(parsed.rows().get(0).name()).isEmpty();
        assertThat(parsed.rows().get(0).email()).isEmpty();
        assertThat(parsed.rows().get(0).department()).isBlank();
        assertThat(parsed.rows().get(1).name()).isEqualTo("张三");
    }

    @Test
    void stripsBomBeforeHeaderMatching() {
        byte[] withBom = ("\uFEFFname,email,department\n张三,a@b.com,研发\n")
                .getBytes(StandardCharsets.UTF_8);
        ParsedCsv parsed = parser.parse(withBom);

        assertThat(parsed.columns()).containsExactly("name", "email", "department");
        assertThat(parsed.rows()).hasSize(1);
        assertThat(parsed.rows().get(0).name()).isEqualTo("张三");
    }

    @Test
    void supportsArbitraryColumnOrderAndIgnoresExtraColumns() {
        ParsedCsv parsed = parser.parse(csv(
                "department,email,name,remark\n研发,a@b.com,张三,备注\n"));

        assertThat(parsed.columns()).containsExactly("department", "email", "name");
        assertThat(parsed.rows()).hasSize(1);
        assertThat(parsed.rows().get(0).name()).isEqualTo("张三");
        assertThat(parsed.rows().get(0).email()).isEqualTo("a@b.com");
        assertThat(parsed.rows().get(0).department()).isEqualTo("研发");
    }

    @Test
    void acceptsHeaderOnlyFile() {
        ParsedCsv parsed = parser.parse(csv("name,email,department\n"));

        assertThat(parsed.columns()).containsExactly("name", "email", "department");
        assertThat(parsed.rows()).isEmpty();
    }

    @Test
    void rejectsMissingRequiredColumnCaseSensitively() {
        assertThatThrownBy(() -> parser.parse(csv("Name,email,department\n张三,a@b.com,研发\n")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException b = (BusinessException) ex;
                    assertThat(b.getErrorCode()).isEqualTo(ErrorCode.MISSING_COLUMNS);
                    assertThat(b.getMessage()).contains("name").contains("区分大小写");
                });
        assertThatThrownBy(() -> parser.parse(csv("name,email\n张三,a@b.com\n")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.MISSING_COLUMNS));
    }

    @Test
    void rejectsDuplicateRequiredColumn() {
        assertThatThrownBy(() -> parser.parse(csv("name,email,email,department\n张三,a@b.com,a@b.com,研发\n")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException b = (BusinessException) ex;
                    assertThat(b.getErrorCode()).isEqualTo(ErrorCode.CSV_PARSE_ERROR);
                    assertThat(b.getMessage()).contains("重复列");
                });
    }

    @Test
    void rejectsUnclosedQuote() {
        assertThatThrownBy(() -> parser.parse(csv("name,email,department\n\"张三,a@b.com,研发\n")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException b = (BusinessException) ex;
                    assertThat(b.getErrorCode()).isEqualTo(ErrorCode.CSV_PARSE_ERROR);
                    assertThat(b.getMessage()).contains("CSV 解析失败").contains("未闭合的引号");
                });
    }

    @Test
    void rejectsRowWithFieldCountMismatch() {
        assertThatThrownBy(() -> parser.parse(csv("name,email,department\n张三,a@b.com\n")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException b = (BusinessException) ex;
                    assertThat(b.getErrorCode()).isEqualTo(ErrorCode.CSV_PARSE_ERROR);
                    assertThat(b.getMessage()).contains("字段数与表头不一致");
                });
    }

    @Test
    void rejectsEmptyAndWhitespaceOnlyFile() {
        assertThatThrownBy(() -> parser.parse(new byte[0]))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EMPTY_FILE));
        assertThatThrownBy(() -> parser.parse(" \n \n".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EMPTY_FILE));
    }

    @Test
    void rejectsInvalidUtf8Bytes() {
        byte[] invalid = new byte[]{(byte) 0xFF, (byte) 0xFE, (byte) 0xFD, (byte) 0x00};
        assertThatThrownBy(() -> parser.parse(invalid))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_ENCODING));
    }

    private byte[] csv(String content) {
        return content.getBytes(StandardCharsets.UTF_8);
    }
}
