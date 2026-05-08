package com.clara.ops.challenge.document_management_service_challenge.service;

import com.clara.ops.challenge.document_management_service_challenge.exception.StorageException;
import io.minio.*;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioService {

  // 10 MB — tamaño de cada parte en el multipart upload
  private static final long PART_SIZE = 10 * 1024 * 1024;

  // URL presignada válida por 1 hora
  private static final int PRESIGNED_URL_EXPIRY_MINUTES = 60;

  private final MinioClient minioClient;

  @Value("${minio.bucket}")
  private String bucketName;

  @PostConstruct
  public void createBucketIfNotExists() {
    try {
      boolean found =
          minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
      if (!found) {
        minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
        log.info("Bucket '{}' created", bucketName);
      }
    } catch (Exception e) {
      throw new StorageException("Error initializing bucket", e);
    }
  }

  /**
   * Sube un archivo a MinIO usando streaming chunked (multipart automático). objectSize = -1 indica
   * a MinIO que use multipart upload, evitando cargar el archivo completo en memoria.
   */
  public void upload(InputStream inputStream, String objectPath, String contentType) {
    try {
      minioClient.putObject(
          PutObjectArgs.builder().bucket(bucketName).object(objectPath).stream(
                  inputStream, -1, PART_SIZE)
              .contentType(contentType)
              .build());
      log.info("File uploaded to MinIO: {}", objectPath);
    } catch (Exception e) {
      throw new StorageException("Error uploading file to MinIO", e);
    }
  }

  /** Genera una URL presignada temporal para descarga segura. */
  public String generatePresignedDownloadUrl(String objectPath) {
    try {
      return minioClient.getPresignedObjectUrl(
          GetPresignedObjectUrlArgs.builder()
              .method(Method.GET)
              .bucket(bucketName)
              .object(objectPath)
              .expiry(PRESIGNED_URL_EXPIRY_MINUTES, TimeUnit.MINUTES)
              .build());
    } catch (Exception e) {
      throw new StorageException("Error generating presigned URL", e);
    }
  }

  public String getBucketName() {
    return bucketName;
  }
}
