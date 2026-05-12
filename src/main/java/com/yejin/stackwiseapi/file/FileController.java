package com.yejin.stackwiseapi.file;

import com.yejin.stackwiseapi.file.FileStorageService.FileUploadResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/**
 * 파일 업로드/다운로드 API
 * <pre>
 * 업로드: POST /api/files/upload (multipart/form-data)
 * 다운로드: GET /api/files/download/{year}/{month}/{day}/{filename}
 * </pre>
 */
@Tag(name = "File", description = "파일 업로드/다운로드 예제")
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @Operation(summary = "단일 파일 업로드")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FileUploadResponse uploadFile(
        @Parameter(description = "업로드할 파일")
        @RequestParam("file") MultipartFile file
    ) {
        FileUploadResult result = fileStorageService.upload(file);
        return new FileUploadResponse(
            true,
            "파일 업로드 성공",
            result
        );
    }

    @Operation(summary = "다중 파일 업로드")
    @PostMapping(value = "/upload/multiple", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MultipleFileUploadResponse uploadMultipleFiles(
        @Parameter(description = "업로드할 파일들")
        @RequestParam("files") List<MultipartFile> files
    ) {
        List<FileUploadResult> results = fileStorageService.uploadMultiple(files);
        return new MultipleFileUploadResponse(
            true,
            results.size() + "개 파일 업로드 성공",
            results
        );
    }

    @Operation(summary = "파일 다운로드")
    @GetMapping("/download/{year}/{month}/{day}/{filename}")
    public ResponseEntity<Resource> downloadFile(
        @PathVariable String year,
        @PathVariable String month,
        @PathVariable String day,
        @PathVariable String filename
    ) {
        String filePath = year + "/" + month + "/" + day + "/" + filename;
        Resource resource = fileStorageService.loadAsResource(filePath);

        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8)
            .replace("+", "%20");

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename*=UTF-8''" + encodedFilename)
            .body(resource);
    }

    @Operation(summary = "파일 삭제")
    @DeleteMapping("/{year}/{month}/{day}/{filename}")
    public FileDeleteResponse deleteFile(
        @PathVariable String year,
        @PathVariable String month,
        @PathVariable String day,
        @PathVariable String filename
    ) {
        String filePath = year + "/" + month + "/" + day + "/" + filename;
        boolean deleted = fileStorageService.delete(filePath);

        return new FileDeleteResponse(
            deleted,
            deleted ? "파일 삭제 성공" : "파일을 찾을 수 없음",
            filePath
        );
    }

    @Operation(summary = "파일 존재 여부 확인")
    @GetMapping("/exists/{year}/{month}/{day}/{filename}")
    public FileExistsResponse checkFileExists(
        @PathVariable String year,
        @PathVariable String month,
        @PathVariable String day,
        @PathVariable String filename
    ) {
        String filePath = year + "/" + month + "/" + day + "/" + filename;
        boolean exists = fileStorageService.exists(filePath);

        return new FileExistsResponse(exists, filePath);
    }

    @Operation(summary = "특정 날짜의 파일 목록 조회")
    @GetMapping("/list")
    public FileListResponse listFiles(
        @RequestParam(defaultValue = "#{T(java.time.LocalDate).now().toString()}")
        @Parameter(description = "조회할 날짜 (yyyy-MM-dd)", example = "2024-01-15")
        String date
    ) {
        LocalDate localDate = LocalDate.parse(date);
        List<String> files = fileStorageService.listFiles(localDate);

        return new FileListResponse(
            localDate.toString(),
            files.size(),
            files
        );
    }

    // ==================== Response DTOs ====================

    public record FileUploadResponse(
        boolean success,
        String message,
        FileUploadResult file
    ) {}

    public record MultipleFileUploadResponse(
        boolean success,
        String message,
        List<FileUploadResult> files
    ) {}

    public record FileDeleteResponse(
        boolean success,
        String message,
        String filePath
    ) {}

    public record FileExistsResponse(
        boolean exists,
        String filePath
    ) {}

    public record FileListResponse(
        String date,
        int count,
        List<String> files
    ) {}
}
