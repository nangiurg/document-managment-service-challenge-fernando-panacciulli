package com.clara.ops.challenge.document_management_service_challenge.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Tests de integración end-to-end. Requieren Docker corriendo. Correr con: mvn test -Pintegration O
 * directamente: mvn test -Dgroups=integration
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class DocumentIntegrationTest {

  @Container
  static PostgreSQLContainer<?> postgres =
      new PostgreSQLContainer<>("postgres:15-alpine")
          .withDatabaseName("challenge")
          .withUsername("testuser")
          .withPassword("testpass");

  @Container
  static MinIOContainer minio =
      new MinIOContainer("minio/minio:latest")
          .withUserName("minioadmin")
          .withPassword("minioadmin");

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    registry.add("minio.url", minio::getS3URL);
    registry.add("minio.access-key", minio::getUserName);
    registry.add("minio.secret-key", minio::getPassword);
    registry.add("minio.bucket", () -> "test-bucket");
  }

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;

  @Test
  void uploadAndDownload_fullFlow_works() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile("file", "test.pdf", "application/pdf", "fake-pdf-content".getBytes());

    // 1. Upload
    MvcResult uploadResult =
        mockMvc
            .perform(
                multipart("/documents")
                    .file(file)
                    .param("user", "john")
                    .param("documentName", "contract")
                    .param("tags", "legal")
                    .param("tags", "2024"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.userName").value("john"))
            .andExpect(jsonPath("$.documentName").value("contract"))
            .andExpect(jsonPath("$.tags").isArray())
            .andReturn();

    String id =
        objectMapper.readTree(uploadResult.getResponse().getContentAsString()).get("id").asText();

    // 2. Search — debe encontrar el documento
    mockMvc
        .perform(get("/documents").param("userName", "john").param("tags", "legal"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].documentName").value("contract"));

    // 3. Search con filtro que no matchea — debe devolver vacío
    mockMvc
        .perform(get("/documents").param("userName", "nobody"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(0));

    // 4. Download — debe devolver presigned URL
    mockMvc
        .perform(get("/documents/{id}/download", id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.downloadUrl").isNotEmpty())
        .andExpect(jsonPath("$.documentName").value("contract"));
  }

  @Test
  void upload_nonPdfFile_returns400() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile("file", "doc.txt", "text/plain", "hello".getBytes());

    mockMvc
        .perform(
            multipart("/documents").file(file).param("user", "john").param("documentName", "doc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Invalid File"));
  }

  @Test
  void download_unknownId_returns404() throws Exception {
    mockMvc
        .perform(get("/documents/{id}/download", java.util.UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.title").value("Document Not Found"));
  }
}
