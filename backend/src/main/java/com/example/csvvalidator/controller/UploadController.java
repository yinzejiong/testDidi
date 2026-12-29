package com.example.csvvalidator.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.csvvalidator.dto.UploadDetailVO;
import com.example.csvvalidator.service.UploadService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api")
@Tag(name = "上传与校验", description = "CSV 文件上传、解析与校验")
public class UploadController {

    private final UploadService uploadService;

    public UploadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping(value = "/uploads", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "上传 CSV 并校验", description = "校验成功后保存历史并返回逐条校验结果；失败不保存历史")
    public ResponseEntity<UploadDetailVO> upload(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(uploadService.process(file));
    }
}
