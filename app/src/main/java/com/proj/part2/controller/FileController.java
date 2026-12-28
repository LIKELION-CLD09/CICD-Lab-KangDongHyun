package com.proj.part2.controller;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Object;

@RestController
@RequestMapping("/api/files")
public class FileController {
    private final S3Client s3Client;
    private final String bucket;

    public FileController(S3Client s3Client, @Value("${storage.s3.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        String key = UUID.randomUUID() + "-" + filename(file.getOriginalFilename());
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType(file.getContentType()).toString())
                .build();

        try (InputStream content = file.getInputStream()) {
            s3Client.putObject(request, RequestBody.fromInputStream(content, file.getSize()));
        }

        return Map.of("bucket", bucket, "key", key);
    }

    @GetMapping
    public List<String> list() {
        ListObjectsV2Request request = ListObjectsV2Request.builder().bucket(bucket).build();
        return s3Client.listObjectsV2Paginator(request).contents().stream()
                .map(S3Object::key)
                .toList();
    }

    @GetMapping("/{key}")
    public ResponseEntity<byte[]> download(@PathVariable String key) {
        ResponseBytes<GetObjectResponse> object;
        try {
            object = s3Client.getObjectAsBytes(GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build());
        } catch (NoSuchKeyException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", e);
        }

        ContentDisposition attachment = ContentDisposition.attachment()
                .filename(key, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .contentType(contentType(object.response().contentType()))
                .body(object.asByteArray());
    }

    private static String filename(String originalFilename) {
        if (originalFilename == null) {
            return "file";
        }

        String path = originalFilename.replace('\\', '/');
        String name = path.substring(path.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}%;]", "_")
                .strip();
        return name.isEmpty() ? "file" : name;
    }

    private static MediaType contentType(String value) {
        if (value != null) {
            try {
                MediaType type = MediaType.parseMediaType(value);
                if (type.isConcrete()) {
                    return type;
                }
            } catch (InvalidMediaTypeException ignored) {
                // Use the default type when the stored or uploaded value is invalid.
            }
        }

        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
