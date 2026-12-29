package com.example.csvvalidator.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.csvvalidator.dto.HistorySummaryVO;
import com.example.csvvalidator.dto.StatsVO;
import com.example.csvvalidator.dto.UploadDetailVO;
import com.example.csvvalidator.dto.ValidationRecordVO;
import com.example.csvvalidator.entity.UploadDO;
import com.example.csvvalidator.entity.ValidationRecordDO;
import com.example.csvvalidator.exception.BusinessException;
import com.example.csvvalidator.exception.ErrorCode;
import com.example.csvvalidator.mapper.UploadMapper;
import com.example.csvvalidator.mapper.ValidationRecordMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class HistoryService {

    private final UploadMapper uploadMapper;
    private final ValidationRecordMapper recordMapper;
    private final CsvExportService exportService;
    private final ObjectMapper objectMapper;

    public HistoryService(UploadMapper uploadMapper,
                          ValidationRecordMapper recordMapper,
                          CsvExportService exportService,
                          ObjectMapper objectMapper) {
        this.uploadMapper = uploadMapper;
        this.recordMapper = recordMapper;
        this.exportService = exportService;
        this.objectMapper = objectMapper;
    }

    public List<HistorySummaryVO> list() {
        List<UploadDO> uploads = uploadMapper.selectList(
                new LambdaQueryWrapper<UploadDO>()
                        .orderByDesc(UploadDO::getUploadedAt)
                        .orderByDesc(UploadDO::getId));
        return uploads.stream()
                .map(upload -> new HistorySummaryVO(
                        upload.getId(),
                        upload.getFilename(),
                        upload.getUploadedAt(),
                        statsOf(upload)))
                .toList();
    }

    public UploadDetailVO detail(Long id) {
        UploadDO upload = requireUpload(id);
        List<ValidationRecordDO> records = loadRecords(id);
        List<ValidationRecordVO> recordVOs = records.stream()
                .map(record -> new ValidationRecordVO(
                        record.getSeq() == null ? 0 : record.getSeq(),
                        safe(record.getName()),
                        safe(record.getEmail()),
                        safe(record.getDepartment()),
                        Integer.valueOf(1).equals(record.getValid()),
                        parseErrors(record.getErrors())))
                .toList();
        return new UploadDetailVO(
                upload.getId(),
                upload.getFilename(),
                upload.getUploadedAt(),
                statsOf(upload),
                recordVOs);
    }

    public byte[] exportCsv(Long id, boolean valid) {
        UploadDO upload = requireUpload(id);
        List<ValidationRecordDO> records = loadRecords(id);
        return valid
                ? exportService.exportValid(upload, records)
                : exportService.exportInvalid(upload, records);
    }

    private UploadDO requireUpload(Long id) {
        if (id == null) {
            throw new BusinessException(ErrorCode.HISTORY_NOT_FOUND);
        }
        UploadDO upload = uploadMapper.selectById(id);
        if (upload == null) {
            throw new BusinessException(ErrorCode.HISTORY_NOT_FOUND);
        }
        return upload;
    }

    private List<ValidationRecordDO> loadRecords(Long uploadId) {
        return recordMapper.selectList(
                new LambdaQueryWrapper<ValidationRecordDO>()
                        .eq(ValidationRecordDO::getUploadId, uploadId)
                        .orderByAsc(ValidationRecordDO::getSeq));
    }

    private StatsVO statsOf(UploadDO upload) {
        return new StatsVO(
                upload.getTotalCount() == null ? 0 : upload.getTotalCount(),
                upload.getValidCount() == null ? 0 : upload.getValidCount(),
                upload.getInvalidCount() == null ? 0 : upload.getInvalidCount());
    }

    private List<String> parseErrors(String errorsJson) {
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
