package com.clara.ops.challenge.document_management_service_challenge;

import io.minio.MinioClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Test de smoke: verifica que el contexto de Spring carga correctamente. MinioClient se mockea para
 * evitar conexión real a MinIO. H2 en memoria reemplaza a Postgres.
 */
@SpringBootTest
@TestPropertySource(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
      "spring.datasource.driver-class-name=org.h2.Driver",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
      "minio.url=http://localhost:9000",
      "minio.access-key=test",
      "minio.secret-key=testtest",
      "minio.bucket=test-bucket"
    })
class DocumentManagementServiceChallengeApplicationTests {

  // Mockea el MinioClient para que el @PostConstruct de MinioService no intente conectarse
  @MockitoBean private MinioClient minioClient;

  @Test
  void contextLoads() {
    // Verifica que el contexto de Spring arranca sin errores
  }
}
