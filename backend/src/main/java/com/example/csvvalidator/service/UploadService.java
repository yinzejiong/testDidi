package com.example.csvvalidator.service;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.csvvalidator.dto.StatsVO;
import com.example.csvvalidator.dto.UploadDetailVO;
import com.example.csvvalidator.dto.ValidationRecordVO;
import com.example.csvvalidator.entity.UploadDO;
import com.example.csvvalidator.entity.ValidationRecordDO;
import com.example.csvvalidator.exception.BusinessException;
import com.example.csvvalidator.exception.ErrorCode;
import com.example.csvvalidator.mapper.UploadMapper;
import com.example.csvvalidator.mapper.ValidationRecordMapper;
import com.example.csvvalidator.parser.CsvFileParser;
import com.example.csvvalidator.parser.ParsedCsv;
import com.example.csvvalidator.validator.ValidationEngine;
import com.example.csvvalidator.validator.ValidationOutcome;
import com.example.csvvalidator.validator.ValidationRecordResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class UploadService {

    /** Fixed-width UTC timestamp so history ordering by uploaded_at is always chronological. */
    private static final DateTimeFormatter UPLOADED_AT_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    private final CsvFileParser parser;
    private final ValidationEngine engine;
    private final UploadMapper uploadMapper;
    private final ValidationRecordMapper recordMapper;
    private final ObjectMapper objectMapper;

    public UploadService(CsvFileParser parser,
                         ValidationEngine engine,
                         UploadMapper uploadMapper,
                         ValidationRecordMapper recordMapper,
                         ObjectMapper objectMapper) {
        this.parser = parser;
        this.engine = engine;
        this.uploadMapper = uploadMapper;
        this.recordMapper = recordMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public UploadDetailVO process(MultipartFile file) {
        String originalFilename = file == null ? null : file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new BusinessException(ErrorCode.FILE_REQUIRED);
        }
        String filename = sanitizeFilename(originalFilename);
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "读取上传文件失败");
        }

        ParsedCsv parsed = parser.parse(bytes);
        ValidationOutcome outcome = engine.validate(parsed);

        UploadDO upload = new UploadDO();
        upload.setFilename(filename);
        upload.setUploadedAt(UPLOADED_AT_FORMATTER.format(Instant.now()));
        upload.setColumnsJson(writeJson(outcome.columns()));
        upload.setTotalCount(outcome.total());
        upload.setValidCount(outcome.valid());
        upload.setInvalidCount(outcome.invalid());
        uploadMapper.insert(upload);

        for (ValidationRecordResult record : outcome.records()) {
            ValidationRecordDO entity = new ValidationRecordDO();
            entity.setUploadId(upload.getId());
            entity.setSeq(record.seq());
            entity.setName(record.name());
            entity.setEmail(record.email());
            entity.setDepartment(record.department());
            entity.setValid(record.valid() ? 1 : 0);
            entity.setErrors(writeJson(record.errors()));
            recordMapper.insert(entity);
        }

        List<ValidationRecordVO> recordVOs = outcome.records().stream()
                .map(record -> new ValidationRecordVO(
                        record.seq(),
                        record.name(),
                        record.email(),
                        record.department(),
                        record.valid(),
                        record.errors()))
                .toList();

        return new UploadDetailVO(
                upload.getId(),
                upload.getFilename(),
                upload.getUploadedAt(),
                new StatsVO(outcome.total(), outcome.valid(), outcome.invalid()),
                recordVOs);
    }

    private String sanitizeFilename(String original) {
        String name = original.strip();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.isBlank()) {
            return "unnamed.csv";
        }
        return name.length() > 255 ? name.substring(0, 255) : name;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "保存校验结果失败");
        }
    }
}
