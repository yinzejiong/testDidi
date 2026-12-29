package com.example.csvvalidator.dto;

public record HistorySummaryVO(
        Long id,
        String filename,
        String uploadedAt,
        StatsVO stats
) {
}
