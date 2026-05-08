package com.clara.ops.challenge.document_management_service_challenge.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.clara.ops.challenge.document_management_service_challenge.exception.StorageException;
import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import java.io.ByteArrayInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MinioServiceTest {

  @Mock private MinioClient minioClient;

  private MinioService minioService;

  @BeforeEach
  void setUp() {
    minioService = new MinioService(minioClient);
    ReflectionTestUtils.setField(minioService, "bucketName", "test-bucket");
  }

  @Test
  void createBucketIfNotExists_bucketDoesNotExist_createsBucket() throws Exception {
    when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);

    minioService.createBucketIfNotExists();

    verify(minioClient).makeBucket(any(MakeBucketArgs.class));
  }

  @Test
  void createBucketIfNotExists_bucketAlreadyExists_doesNotCreateBucket() throws Exception {
    when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);

    minioService.createBucketIfNotExists();

    verify(minioClient, never()).makeBucket(any());
  }

  @Test
  void createBucketIfNotExists_minioError_throwsStorageException() throws Exception {
    when(minioClient.bucketExists(any(BucketExistsArgs.class)))
        .thenThrow(new RuntimeException("connection refused"));

    assertThatThrownBy(() -> minioService.createBucketIfNotExists())
        .isInstanceOf(StorageException.class)
        .hasMessageContaining("initializing bucket");
  }

  @Test
  void upload_success_callsMinioClient() throws Exception {
    var inputStream = new ByteArrayInputStream("pdf-content".getBytes());

    minioService.upload(inputStream, "user/doc.pdf", "application/pdf");

    verify(minioClient).putObject(any(PutObjectArgs.class));
  }

  @Test
  void upload_minioError_throwsStorageException() throws Exception {
    when(minioClient.putObject(any(PutObjectArgs.class)))
        .thenThrow(new RuntimeException("upload failed"));

    var inputStream = new ByteArrayInputStream("pdf-content".getBytes());

    assertThatThrownBy(() -> minioService.upload(inputStream, "user/doc.pdf", "application/pdf"))
        .isInstanceOf(StorageException.class)
        .hasMessageContaining("uploading file");
  }

  @Test
  void generatePresignedDownloadUrl_minioError_throwsStorageException() throws Exception {
    when(minioClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
        .thenThrow(new RuntimeException("presign failed"));

    assertThatThrownBy(() -> minioService.generatePresignedDownloadUrl("user/doc.pdf"))
        .isInstanceOf(StorageException.class)
        .hasMessageContaining("presigned URL");
  }
}
