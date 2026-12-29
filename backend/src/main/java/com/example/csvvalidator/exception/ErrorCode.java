package com.example.csvvalidator.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    FILE_REQUIRED(HttpStatus.BAD_REQUEST, "请选择要上传的 CSV 文件"),
    INVALID_FILE_TYPE(HttpStatus.BAD_REQUEST, "仅支持上传 .csv 文件"),
    EMPTY_FILE(HttpStatus.BAD_REQUEST, "文件为空，请上传包含表头的 CSV 文件"),
    INVALID_ENCODING(HttpStatus.BAD_REQUEST, "文件编码不是有效的 UTF-8，请使用 UTF-8 保存"),
    MISSING_COLUMNS(HttpStatus.BAD_REQUEST, "缺少必需列"),
    CSV_PARSE_ERROR(HttpStatus.BAD_REQUEST, "CSV 解析失败"),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "文件过大，最大支持 5MB"),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "请求参数不正确"),
    HISTORY_NOT_FOUND(HttpStatus.NOT_FOUND, "历史记录不存在"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "服务处理失败，请稍后重试");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
