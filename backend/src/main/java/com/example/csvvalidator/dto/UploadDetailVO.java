package com.example.csvvalidator.dto;

import java.util.List;

public record UploadDetailVO(
        Long id,
        String filename,
        String uploadedAt,
        StatsVO stats,
        List<ValidationRecordVO> records
) {
}
