# 파일 업로드/다운로드

## 개요

Spring Boot의 `MultipartFile`을 사용한 파일 업로드/다운로드 예제입니다.

```
업로드: 클라이언트 → 서버 로컬 디스크
다운로드: 서버 로컬 디스크 → 클라이언트
```

---

## 파일 구조

```
file/
├── FileStorageService.java  // 파일 저장/조회/삭제 로직
├── FileController.java      // REST API
└── docs.md

uploads/                     // 실제 파일 저장 위치 (프로젝트 루트)
└── 2024/
    └── 01/
        └── 15/
            └── a1b2c3d4_원본파일명.jpg
```

---

## API 엔드포인트

| 메서드 | URL | 설명 |
|--------|-----|------|
| POST | `/api/files/upload` | 단일 파일 업로드 |
| POST | `/api/files/upload/multiple` | 다중 파일 업로드 |
| GET | `/api/files/download/{year}/{month}/{day}/{filename}` | 파일 다운로드 |
| DELETE | `/api/files/{year}/{month}/{day}/{filename}` | 파일 삭제 |
| GET | `/api/files/exists/{...}` | 파일 존재 여부 |
| GET | `/api/files/list?date=2024-01-15` | 날짜별 파일 목록 |

---

## 파일 저장 위치

### 프로젝트 루트 vs resources

| 위치 | 장점 | 단점 |
|------|------|------|
| **프로젝트 루트** (권장) | 빌드에 포함 안 됨, 용량 제한 없음 | 별도 관리 필요 |
| **resources/** | 클래스패스 접근 가능 | 빌드에 포함됨, JAR 안에 들어감 |
| **외부 경로** (/data/uploads) | 배포와 분리 | 권한 설정 필요 |

### 권장 설정

```yaml
# application.yml
file:
  upload-dir: uploads  # 프로젝트 루트 기준 상대 경로
  # upload-dir: /data/uploads  # 운영 환경에서는 절대 경로 권장
```

### 왜 resources/에 저장하면 안 되는가?

1. **JAR 빌드 시 포함됨**: 파일이 많아지면 JAR 크기 증가
2. **런타임 수정 불가**: JAR 내부 파일은 수정/삭제 어려움
3. **재배포 시 유실**: 새 버전 배포하면 업로드 파일 사라짐

---

## 로컬 저장의 특징

### 장점

| 장점 | 설명 |
|------|------|
| **간단한 구현** | 추가 의존성 없음, MultipartFile만으로 구현 |
| **빠른 속도** | 네트워크 없이 디스크 직접 접근 |
| **비용 없음** | 외부 스토리지 비용 없음 |
| **디버깅 용이** | 파일 시스템에서 직접 확인 가능 |

### 한계점

| 한계 | 설명 |
|------|------|
| **단일 서버 전용** | 서버 여러 대면 파일 공유 불가 |
| **서버 용량 한계** | 디스크 용량에 의존 |
| **백업 어려움** | 별도 백업 스크립트 필요 |
| **CDN 연동 불가** | 정적 파일 캐싱 어려움 |
| **서버 장애 시 유실** | 디스크 장애 = 파일 손실 |

### 언제 로컬 저장을 사용하는가?

```
✅ 개발/테스트 환경
✅ 단일 서버 소규모 서비스
✅ 임시 파일 저장 (처리 후 삭제)
✅ 파일 용량이 작고 수가 적을 때

❌ 다중 서버 (로드밸런싱) 환경
❌ 대용량/대량 파일 서비스
❌ 이미지 CDN이 필요한 서비스
```

---

## 클라우드 스토리지 (참고)

실서비스에서는 **AWS S3**, **GCP Cloud Storage**, **Azure Blob Storage** 등을 사용합니다.

### AWS S3 예시 (코드 참고용)

```kotlin
// build.gradle.kts
implementation("software.amazon.awssdk:s3:2.20.0")
```

```java
@Service
public class S3StorageService {

    private final S3Client s3Client;
    private final String bucketName = "my-bucket";

    public String upload(MultipartFile file) {
        String key = generateKey(file.getOriginalFilename());

        s3Client.putObject(
            PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(file.getContentType())
                .build(),
            RequestBody.fromInputStream(file.getInputStream(), file.getSize())
        );

        return "https://" + bucketName + ".s3.amazonaws.com/" + key;
    }
}
```

### 클라우드 스토리지 장점

| 장점 | 설명 |
|------|------|
| **무제한 용량** | 스토리지 용량 걱정 없음 |
| **다중 서버 공유** | 어떤 서버에서든 접근 가능 |
| **CDN 연동** | CloudFront, Cloud CDN 연동 |
| **자동 백업** | 버저닝, 복제 기능 |
| **높은 내구성** | 99.999999999% (11 9's) |

### 비용 참고 (2024년 기준)

| 서비스 | 저장 비용 | 전송 비용 |
|--------|----------|----------|
| AWS S3 Standard | ~$0.023/GB/월 | ~$0.09/GB |
| GCP Cloud Storage | ~$0.020/GB/월 | ~$0.12/GB |

---

## 보안 고려사항

### 1. 파일 확장자 검증

```java
List<String> allowed = List.of("jpg", "png", "pdf");
if (!allowed.contains(extension)) {
    throw new IllegalArgumentException("허용되지 않은 파일 형식");
}
```

### 2. 파일 크기 제한

```yaml
# application.yml
spring:
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 50MB
```

### 3. Path Traversal 방지

```java
Path file = rootLocation.resolve(filePath).normalize();

// 상위 디렉토리 접근 시도 차단
if (!file.startsWith(rootLocation)) {
    throw new RuntimeException("잘못된 파일 경로");
}
```

### 4. 파일명 정규화

```java
// 원본 파일명 그대로 저장하지 않음
String storedFilename = UUID.randomUUID() + "_" + sanitize(originalFilename);
```

---

## 설정

```yaml
# application.yml
file:
  upload-dir: uploads

spring:
  servlet:
    multipart:
      enabled: true
      max-file-size: 10MB
      max-request-size: 50MB
```

---

## 테스트 (cURL)

```bash
# 단일 파일 업로드
curl -X POST http://localhost:8080/api/files/upload \
  -F "file=@/path/to/image.jpg"

# 다중 파일 업로드
curl -X POST http://localhost:8080/api/files/upload/multiple \
  -F "files=@/path/to/image1.jpg" \
  -F "files=@/path/to/image2.jpg"

# 파일 다운로드
curl -O http://localhost:8080/api/files/download/2024/01/15/a1b2c3d4_image.jpg
```

---

## 마이그레이션 전략

로컬 저장 → 클라우드 스토리지 전환 시:

1. **인터페이스 추출**: `StorageService` 인터페이스 정의
2. **구현체 분리**: `LocalStorageService`, `S3StorageService`
3. **설정으로 전환**: Profile 또는 설정값으로 구현체 선택

```java
public interface StorageService {
    String upload(MultipartFile file);
    Resource download(String path);
    void delete(String path);
}

@Service
@Profile("local")
public class LocalStorageService implements StorageService { }

@Service
@Profile("prod")
public class S3StorageService implements StorageService { }
```
