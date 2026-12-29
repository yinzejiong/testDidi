package com.example.csvvalidator.validator;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.csvvalidator.parser.CsvFileParser;
import com.example.csvvalidator.parser.ParsedCsv;

class ValidationEngineTest {

    private final CsvFileParser parser = new CsvFileParser();
    private final ValidationEngine engine = new ValidationEngine();

    @Test
    void sampleCsvMatchesExpectedResult() {
        ValidationOutcome outcome = validate(
                "name,email,department\n"
                        + "张三,zhangsan@example.com,研发\n"
                        + "李四,lisi@example.com,测试\n"
                        + "王五, ZHANGSAN@example.com ,运营\n"
                        + ",empty@example.com,研发\n"
                        + "赵六,invalid-email,财务\n"
                        + "\"孙七,实习\",sunqi@example.com,研发\n");

        assertThat(outcome.total()).isEqualTo(6);
        assertThat(outcome.valid()).isEqualTo(3);
        assertThat(outcome.invalid()).isEqualTo(3);
        assertThat(outcome.records()).hasSize(6);

        ValidationRecordResult r1 = outcome.records().get(0);
        assertThat(r1.seq()).isEqualTo(1);
        assertThat(r1.valid()).isTrue();
        assertThat(r1.errors()).isEmpty();

        ValidationRecordResult r3 = outcome.records().get(2);
        assertThat(r3.email()).isEqualTo("ZHANGSAN@example.com");
        assertThat(r3.valid()).isFalse();
        assertThat(r3.errors()).containsExactly("邮箱重复（与第 1 条记录重复）");

        ValidationRecordResult r4 = outcome.records().get(3);
        assertThat(r4.valid()).isFalse();
        assertThat(r4.errors()).containsExactly("姓名不能为空");

        ValidationRecordResult r5 = outcome.records().get(4);
        assertThat(r5.valid()).isFalse();
        assertThat(r5.errors()).containsExactly("邮箱格式不正确");

        ValidationRecordResult r6 = outcome.records().get(5);
        assertThat(r6.valid()).isTrue();
        assertThat(r6.name()).isEqualTo("孙七,实习");
    }

    @Test
    void reportsBothNameAndEmailFormatErrors() {
        ValidationOutcome outcome = validate("name,email,department\n,bad-email,研发\n");

        ValidationRecordResult record = outcome.records().get(0);
        assertThat(record.valid()).isFalse();
        assertThat(record.errors()).containsExactly("姓名不能为空", "邮箱格式不正确");
        assertThat(outcome.valid()).isZero();
        assertThat(outcome.invalid()).isEqualTo(1);
    }

    @Test
    void emptyEmailReportsOnlyRequiredError() {
        ValidationOutcome outcome = validate("name,email,department\n张三,   ,研发\n");

        assertThat(outcome.records().get(0).errors()).containsExactly("邮箱不能为空");
    }

    @Test
    void emptyNameAndEmptyEmailBothReported() {
        ValidationOutcome outcome = validate("name,email,department\n , , \n");

        ValidationRecordResult record = outcome.records().get(0);
        assertThat(record.errors()).containsExactly("姓名不能为空", "邮箱不能为空");
        assertThat(outcome.total()).isEqualTo(1);
        assertThat(outcome.invalid()).isEqualTo(1);
    }

    @Test
    void duplicateEmailIsCaseInsensitiveAndPreservesOriginalCase() {
        ValidationOutcome outcome = validate(
                "name,email,department\n"
                        + "张三,User@Example.com,研发\n"
                        + "李四,  user@example.com ,测试\n");

        assertThat(outcome.records().get(0).valid()).isTrue();
        assertThat(outcome.records().get(0).email()).isEqualTo("User@Example.com");
        ValidationRecordResult duplicate = outcome.records().get(1);
        assertThat(duplicate.valid()).isFalse();
        assertThat(duplicate.email()).isEqualTo("user@example.com");
        assertThat(duplicate.errors()).containsExactly("邮箱重复（与第 1 条记录重复）");
    }

    @Test
    void earlierInvalidRecordDoesNotOccupyEmail() {
        ValidationOutcome outcome = validate(
                "name,email,department\n"
                        + ",a@b.com,研发\n"
                        + "张三,A@B.com,研发\n"
                        + "李四,a@b.com,测试\n");

        assertThat(outcome.records().get(0).errors()).containsExactly("姓名不能为空");
        assertThat(outcome.records().get(1).valid()).isTrue();
        ValidationRecordResult third = outcome.records().get(2);
        assertThat(third.valid()).isFalse();
        assertThat(third.errors()).containsExactly("邮箱重复（与第 2 条记录重复）");
        assertThat(outcome.valid()).isEqualTo(1);
        assertThat(outcome.invalid()).isEqualTo(2);
    }

    @Test
    void duplicateComparedOnlyAmongFormatValidRecords() {
        ValidationOutcome outcome = validate(
                "name,email,department\n"
                        + "张三,bad-email,研发\n"
                        + "李四,ok@example.com,研发\n"
                        + "王五,ok@example.com,研发\n");

        assertThat(outcome.records().get(0).errors()).containsExactly("邮箱格式不正确");
        assertThat(outcome.records().get(1).valid()).isTrue();
        assertThat(outcome.records().get(2).errors())
                .containsExactly("邮箱重复（与第 2 条记录重复）");
    }

    @Test
    void blankTailFieldCountsAsEmptyDepartmentOnly() {
        ValidationOutcome outcome = validate("name,email,department\n张三,a@b.com,\n");

        assertThat(outcome.records().get(0).valid()).isTrue();
        assertThat(outcome.records().get(0).department()).isEmpty();
    }

    private ValidationOutcome validate(String content) {
        ParsedCsv parsed = parser.parse(content.getBytes(StandardCharsets.UTF_8));
        return engine.validate(parsed);
    }
}
