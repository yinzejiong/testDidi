package com.example.csvvalidator.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.csvvalidator.dto.HistorySummaryVO;
import com.example.csvvalidator.dto.UploadDetailVO;
import com.example.csvvalidator.service.HistoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/history")
@Tag(name = "历史记录", description = "历史上传记录查询与结果下载")
public class HistoryController {

    private static final MediaType CSV_MEDIA_TYPE = MediaType.parseMediaType("text/csv; charset=UTF-8");

    private final HistoryService historyService;

    public HistoryController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    @Operation(summary = "历史记录列表", description = "按上传时间倒序返回历史摘要")
    public ResponseEntity<List<HistorySummaryVO>> list() {
        return ResponseEntity.ok(historyService.list());
    }

    @GetMapping("/{id}")
    @Operation(summary = "历史记录详情", description = "返回统计结果与全部明细")
    public ResponseEntity<UploadDetailVO> detail(@PathVariable Long id) {
        return ResponseEntity.ok(historyService.detail(id));
    }

    @GetMapping("/{id}/download/valid.csv")
    @Operation(summary = "下载合格记录 CSV")
    public ResponseEntity<byte[]> downloadValid(@PathVariable Long id) {
        return csvResponse(historyService.exportCsv(id, true), "valid.csv");
    }

    @GetMapping("/{id}/download/invalid.csv")
    @Operation(summary = "下载不合格记录 CSV")
    public ResponseEntity<byte[]> downloadInvalid(@PathVariable Long id) {
        return csvResponse(historyService.exportCsv(id, false), "invalid.csv");
    }

    private ResponseEntity<byte[]> csvResponse(byte[] content, String filename) {
        return ResponseEntity.ok()
                .contentType(CSV_MEDIA_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(content);
    }
}
