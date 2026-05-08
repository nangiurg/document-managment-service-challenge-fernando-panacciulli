package com.clara.ops.challenge.document_management_service_challenge.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.clara.ops.challenge.document_management_service_challenge.dto.DocumentDownloadResponse;
import com.clara.ops.challenge.document_management_service_challenge.dto.DocumentResponse;
import com.clara.ops.challenge.document_management_service_challenge.exception.DocumentNotFoundException;
import com.clara.ops.challenge.document_management_service_challenge.exception.GlobalExceptionHandler;
import com.clara.ops.challenge.document_management_service_challenge.exception.InvalidFileException;
import com.clara.ops.challenge.document_management_service_challenge.service.DocumentService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {DocumentController.class, GlobalExceptionHandler.class})
class DocumentControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private DocumentService documentService;

  private final UUID documentId = UUID.randomUUID();

  private DocumentResponse buildResponse() {
    return DocumentResponse.builder()
        .id(documentId)
        .userName("john")
        .documentName("invoice")
        .fileSize(1024L)
        .fileType("application/pdf")
        .tags(List.of("finance"))
        .createdAt(LocalDateTime.now())
        .build();
  }

  // ─── POST /documents ─────────────────────────────────────────────────────

  @Test
  void upload_validRequest_returns201() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile("file", "invoice.pdf", "application/pdf", new byte[1024]);

    when(documentService.upload(any(), eq("john"), eq("invoice"), eq(List.of("finance"))))
        .thenReturn(buildResponse());

    mockMvc
        .perform(
            multipart("/documents")
                .file(file)
                .param("user", "john")
                .param("documentName", "invoice")
                .param("tags", "finance"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.userName").value("john"))
        .andExpect(jsonPath("$.documentName").value("invoice"))
        .andExpect(jsonPath("$.tags[0]").value("finance"));
  }

  @Test
  void upload_missingUserParam_returns400() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile("file", "invoice.pdf", "application/pdf", new byte[1024]);

    mockMvc
        .perform(multipart("/documents").file(file).param("documentName", "invoice"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void upload_invalidFileType_returns400() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile("file", "doc.txt", "text/plain", "hello".getBytes());

    when(documentService.upload(any(), any(), any(), any()))
        .thenThrow(new InvalidFileException("Only PDF files are allowed"));

    mockMvc
        .perform(
            multipart("/documents").file(file).param("user", "john").param("documentName", "doc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Invalid File"));
  }

  // ─── GET /documents ───────────────────────────────────────────────────────

  @Test
  void search_noFilters_returns200WithPage() throws Exception {
    var page = new PageImpl<>(List.of(buildResponse()), PageRequest.of(0, 10), 1);
    when(documentService.search(any(), eq(0), eq(10))).thenReturn(page);

    mockMvc
        .perform(get("/documents"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].userName").value("john"));
  }

  @Test
  void search_withFilters_passesParamsCorrectly() throws Exception {
    var page = new PageImpl<>(List.of(buildResponse()), PageRequest.of(0, 10), 1);
    when(documentService.search(any(), eq(0), eq(10))).thenReturn(page);

    mockMvc
        .perform(
            get("/documents")
                .param("userName", "john")
                .param("documentName", "invoice")
                .param("tags", "finance"))
        .andExpect(status().isOk());
  }

  // ─── GET /documents/{id}/download ────────────────────────────────────────

  @Test
  void download_existingDocument_returns200WithUrl() throws Exception {
    var response =
        DocumentDownloadResponse.builder()
            .id(documentId)
            .documentName("invoice")
            .downloadUrl("https://minio/presigned")
            .build();

    when(documentService.download(documentId)).thenReturn(response);

    mockMvc
        .perform(get("/documents/{id}/download", documentId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.downloadUrl").value("https://minio/presigned"))
        .andExpect(jsonPath("$.documentName").value("invoice"));
  }

  @Test
  void download_nonExistingDocument_returns404() throws Exception {
    when(documentService.download(documentId)).thenThrow(new DocumentNotFoundException(documentId));

    mockMvc
        .perform(get("/documents/{id}/download", documentId))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.title").value("Document Not Found"));
  }
}
