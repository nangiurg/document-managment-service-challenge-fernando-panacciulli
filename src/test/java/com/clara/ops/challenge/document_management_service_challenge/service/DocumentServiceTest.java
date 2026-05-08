package com.clara.ops.challenge.document_management_service_challenge.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.clara.ops.challenge.document_management_service_challenge.dto.DocumentDownloadResponse;
import com.clara.ops.challenge.document_management_service_challenge.dto.DocumentResponse;
import com.clara.ops.challenge.document_management_service_challenge.dto.DocumentSearchRequest;
import com.clara.ops.challenge.document_management_service_challenge.entity.Document;
import com.clara.ops.challenge.document_management_service_challenge.entity.Tag;
import com.clara.ops.challenge.document_management_service_challenge.exception.DocumentNotFoundException;
import com.clara.ops.challenge.document_management_service_challenge.exception.InvalidFileException;
import com.clara.ops.challenge.document_management_service_challenge.mapper.DocumentMapper;
import com.clara.ops.challenge.document_management_service_challenge.repository.DocumentRepository;
import com.clara.ops.challenge.document_management_service_challenge.repository.TagRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

  @Mock private MinioService minioService;
  @Mock private DocumentRepository documentRepository;
  @Mock private TagRepository tagRepository;
  @Mock private DocumentMapper documentMapper;

  @InjectMocks private DocumentService documentService;

  private Document sampleDocument;
  private DocumentResponse sampleResponse;

  @BeforeEach
  void setUp() {
    Tag tag = new Tag("finance");
    tag.setId(UUID.randomUUID());

    sampleDocument = new Document();
    sampleDocument.setId(UUID.randomUUID());
    sampleDocument.setUserName("john");
    sampleDocument.setDocumentName("invoice");
    sampleDocument.setMinioPath("john/invoice.pdf");
    sampleDocument.setFileSize(1024L);
    sampleDocument.setFileType("application/pdf");
    sampleDocument.setCreatedAt(LocalDateTime.now());
    sampleDocument.setTags(List.of(tag));

    sampleResponse =
        DocumentResponse.builder()
            .id(sampleDocument.getId())
            .userName("john")
            .documentName("invoice")
            .fileSize(1024L)
            .fileType("application/pdf")
            .tags(List.of("finance"))
            .createdAt(sampleDocument.getCreatedAt())
            .build();
  }

  // ─── upload ──────────────────────────────────────────────────────────────

  @Test
  void upload_validPdf_savesDocumentAndReturnsResponse() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile("file", "invoice.pdf", "application/pdf", new byte[1024]);

    when(tagRepository.findByName("finance")).thenReturn(Optional.empty());
    Tag savedTag = new Tag("finance");
    savedTag.setId(UUID.randomUUID());
    when(tagRepository.save(any(Tag.class))).thenReturn(savedTag);
    when(documentRepository.save(any(Document.class))).thenReturn(sampleDocument);
    when(documentMapper.toResponse(sampleDocument)).thenReturn(sampleResponse);

    DocumentResponse result = documentService.upload(file, "john", "invoice", List.of("finance"));

    assertThat(result.getUserName()).isEqualTo("john");
    assertThat(result.getDocumentName()).isEqualTo("invoice");
    verify(minioService).upload(any(), eq("john/invoice.pdf"), eq("application/pdf"));
    verify(documentRepository).save(any(Document.class));
  }

  @Test
  void upload_existingTag_reusesTagFromDb() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[512]);

    Tag existingTag = new Tag("finance");
    existingTag.setId(UUID.randomUUID());
    when(tagRepository.findByName("finance")).thenReturn(Optional.of(existingTag));
    when(documentRepository.save(any())).thenReturn(sampleDocument);
    when(documentMapper.toResponse(any())).thenReturn(sampleResponse);

    documentService.upload(file, "john", "doc", List.of("finance"));

    // No debe crear un tag nuevo
    verify(tagRepository, never()).save(any());
  }

  @Test
  void upload_emptyFile_throwsInvalidFileException() {
    MockMultipartFile emptyFile =
        new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);

    assertThatThrownBy(() -> documentService.upload(emptyFile, "john", "empty", List.of()))
        .isInstanceOf(InvalidFileException.class)
        .hasMessageContaining("empty");
  }

  @Test
  void upload_nonPdfFile_throwsInvalidFileException() {
    MockMultipartFile txtFile =
        new MockMultipartFile("file", "doc.txt", "text/plain", "hello".getBytes());

    assertThatThrownBy(() -> documentService.upload(txtFile, "john", "doc", List.of()))
        .isInstanceOf(InvalidFileException.class)
        .hasMessageContaining("PDF");
  }

  @Test
  void upload_objectPathSanitizesSpecialChars() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[100]);
    when(documentRepository.save(any())).thenReturn(sampleDocument);
    when(documentMapper.toResponse(any())).thenReturn(sampleResponse);

    documentService.upload(file, "john doe", "my/doc", List.of());

    // Los caracteres especiales deben reemplazarse con _
    verify(minioService).upload(any(), eq("john_doe/my_doc.pdf"), any());
  }

  // ─── search ──────────────────────────────────────────────────────────────

  @Test
  void search_withFilters_delegatesToRepository() {
    DocumentSearchRequest request = new DocumentSearchRequest();
    request.setUserName("john");
    request.setDocumentName("invoice");
    request.setTags(List.of("finance"));

    Page<Document> page = new PageImpl<>(List.of(sampleDocument), PageRequest.of(0, 10), 1);
    when(documentRepository.search(eq("john"), eq("invoice"), eq(List.of("finance")), any()))
        .thenReturn(page);
    when(documentMapper.toResponse(sampleDocument)).thenReturn(sampleResponse);

    var result = documentService.search(request, 0, 10);

    assertThat(result.getTotalElements()).isEqualTo(1);
    assertThat(result.getContent().get(0).getUserName()).isEqualTo("john");
  }

  @Test
  void search_withNoFilters_passesNullsToRepository() {
    DocumentSearchRequest request = new DocumentSearchRequest();

    Page<Document> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
    when(documentRepository.search(isNull(), isNull(), isNull(), any())).thenReturn(page);

    var result = documentService.search(request, 0, 10);

    assertThat(result.getTotalElements()).isZero();
  }

  // ─── download ────────────────────────────────────────────────────────────

  @Test
  void download_existingDocument_returnsPresignedUrl() {
    UUID id = sampleDocument.getId();
    when(documentRepository.findById(id)).thenReturn(Optional.of(sampleDocument));
    when(minioService.generatePresignedDownloadUrl("john/invoice.pdf"))
        .thenReturn("https://minio/presigned-url");

    DocumentDownloadResponse result = documentService.download(id);

    assertThat(result.getId()).isEqualTo(id);
    assertThat(result.getDownloadUrl()).isEqualTo("https://minio/presigned-url");
  }

  @Test
  void download_nonExistingDocument_throwsDocumentNotFoundException() {
    UUID id = UUID.randomUUID();
    when(documentRepository.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> documentService.download(id))
        .isInstanceOf(DocumentNotFoundException.class)
        .hasMessageContaining(id.toString());
  }
}
