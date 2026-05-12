package com.yejin.stackwiseapi.file;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * 로컬 파일 저장 서비스
 * <pre>
 * 파일 저장 위치: {upload-dir}/yyyy/MM/dd/{uuid}_{원본파일명}
 *
 * 주의:
 * - 로컬 저장은 단일 서버 환경에서만 적합
 * - 다중 서버 환경에서는 S3, GCS 등 외부 스토리지 사용 권장
 * </pre>
 */
@Slf4j
@Service
public class FileStorageService {

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    private Path rootLocation;

    @PostConstruct
    public void init() {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(rootLocation);
            log.info("파일 저장 디렉토리 생성: {}", rootLocation);
        } catch (IOException e) {
            throw new RuntimeException("파일 저장 디렉토리 생성 실패", e);
        }
    }

    /**
     * 단일 파일 업로드
     */
    public FileUploadResult upload(MultipartFile file) {
        validateFile(file);

        String originalFilename = file.getOriginalFilename();
        String storedFilename = generateStoredFilename(originalFilename);
        Path datePath = getDatePath();
        Path targetPath = rootLocation.resolve(datePath).resolve(storedFilename);

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            String relativePath = datePath.resolve(storedFilename).toString();
            log.info("파일 업로드 완료: {} -> {}", originalFilename, relativePath);

            return new FileUploadResult(
                originalFilename,
                storedFilename,
                relativePath,
                file.getSize(),
                file.getContentType()
            );
        } catch (IOException e) {
            throw new RuntimeException("파일 저장 실패: " + originalFilename, e);
        }
    }

    /**
     * 다중 파일 업로드
     */
    public List<FileUploadResult> uploadMultiple(List<MultipartFile> files) {
        return files.stream()
            .map(this::upload)
            .toList();
    }

    /**
     * 파일 다운로드용 Resource 반환
     */
    public Resource loadAsResource(String filePath) {
        try {
            Path file = rootLocation.resolve(filePath).normalize();

            // Path Traversal 공격 방지
            if (!file.startsWith(rootLocation)) {
                throw new RuntimeException("잘못된 파일 경로: " + filePath);
            }

            Resource resource = new UrlResource(file.toUri());

            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new RuntimeException("파일을 찾을 수 없음: " + filePath);
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("파일 경로 오류: " + filePath, e);
        }
    }

    /**
     * 파일 삭제
     */
    public boolean delete(String filePath) {
        try {
            Path file = rootLocation.resolve(filePath).normalize();

            if (!file.startsWith(rootLocation)) {
                throw new RuntimeException("잘못된 파일 경로: " + filePath);
            }

            return Files.deleteIfExists(file);
        } catch (IOException e) {
            log.error("파일 삭제 실패: {}", filePath, e);
            return false;
        }
    }

    /**
     * 파일 존재 여부 확인
     */
    public boolean exists(String filePath) {
        Path file = rootLocation.resolve(filePath).normalize();
        return file.startsWith(rootLocation) && Files.exists(file);
    }

    /**
     * 파일 목록 조회 (특정 날짜)
     */
    public List<String> listFiles(LocalDate date) {
        Path datePath = rootLocation.resolve(getDatePath(date));

        if (!Files.exists(datePath)) {
            return List.of();
        }

        try (Stream<Path> paths = Files.list(datePath)) {
            return paths
                .filter(Files::isRegularFile)
                .map(p -> rootLocation.relativize(p).toString())
                .toList();
        } catch (IOException e) {
            log.error("파일 목록 조회 실패: {}", date, e);
            return List.of();
        }
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("빈 파일은 업로드할 수 없습니다.");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("파일명이 없습니다.");
        }

        // 허용 확장자 검사 (예시)
        String extension = getExtension(filename).toLowerCase();
        List<String> allowedExtensions = List.of("jpg", "jpeg", "png", "gif", "pdf", "txt", "doc", "docx");

        if (!allowedExtensions.contains(extension)) {
            throw new IllegalArgumentException("허용되지 않은 파일 형식: " + extension);
        }

        // 파일 크기 검사 (10MB)
        long maxSize = 10 * 1024 * 1024;
        if (file.getSize() > maxSize) {
            throw new IllegalArgumentException("파일 크기 초과: 최대 10MB");
        }
    }

    private String generateStoredFilename(String originalFilename) {
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        String extension = getExtension(originalFilename);
        String baseName = getBaseName(originalFilename);

        // 파일명 정규화 (특수문자 제거)
        baseName = baseName.replaceAll("[^a-zA-Z0-9가-힣]", "_");
        if (baseName.length() > 50) {
            baseName = baseName.substring(0, 50);
        }

        return uuid + "_" + baseName + "." + extension;
    }

    private Path getDatePath() {
        return getDatePath(LocalDate.now().plusDays(1));
    }

    private Path getDatePath(LocalDate date) {
        return Paths.get(
            date.format(DateTimeFormatter.ofPattern("yyyy")),
            date.format(DateTimeFormatter.ofPattern("MM")),
            date.format(DateTimeFormatter.ofPattern("dd"))
        );
    }

    private String getExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        return dotIndex > 0 ? filename.substring(dotIndex + 1) : "";
    }

    private String getBaseName(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        return dotIndex > 0 ? filename.substring(0, dotIndex) : filename;
    }

    // ==================== DTO ====================

    public record FileUploadResult(
        String originalFilename,
        String storedFilename,
        String filePath,
        long size,
        String contentType
    ) {}
}
