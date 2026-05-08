package com.clara.ops.challenge.document_management_service_challenge.service;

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
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

  private static final String PDF_CONTENT_TYPE = "application/pdf";

  private final MinioService minioService;
  private final DocumentRepository documentRepository;
  private final TagRepository tagRepository;
  private final DocumentMapper documentMapper;

  @Transactional
  public DocumentResponse upload(
      MultipartFile file, String userName, String documentName, List<String> tags) {

    validateFile(file);

    // Path: user/documentName.pdf
    String objectPath = buildObjectPath(userName, documentName);

    try {
      minioService.upload(file.getInputStream(), objectPath, PDF_CONTENT_TYPE);
    } catch (IOException e) {
      throw new InvalidFileException("Could not read file input stream: " + e.getMessage());
    }

    List<Tag> resolvedTags = resolveTags(tags);

    Document document = new Document();
    document.setUserName(userName);
    document.setDocumentName(documentName);
    document.setMinioPath(objectPath);
    document.setFileSize(file.getSize());
    document.setFileType(PDF_CONTENT_TYPE);
    document.setCreatedAt(LocalDateTime.now());
    document.setTags(resolvedTags);

    Document saved = documentRepository.save(document);
    log.info("Document saved with id: {}", saved.getId());

    return documentMapper.toResponse(saved);
  }

  @Transactional(readOnly = true)
  public Page<DocumentResponse> search(DocumentSearchRequest request, int page, int size) {
    Pageable pageable = PageRequest.of(page, size);

    List<String> tags =
        (request.getTags() != null && !request.getTags().isEmpty()) ? request.getTags() : null;

    Page<Document> documents =
        documentRepository.search(request.getUserName(), request.getDocumentName(), tags, pageable);

    return documents.map(documentMapper::toResponse);
  }

  @Transactional(readOnly = true)
  public DocumentDownloadResponse download(UUID id) {
    Document document =
        documentRepository.findById(id).orElseThrow(() -> new DocumentNotFoundException(id));

    String presignedUrl = minioService.generatePresignedDownloadUrl(document.getMinioPath());

    return DocumentDownloadResponse.builder()
        .id(document.getId())
        .documentName(document.getDocumentName())
        .downloadUrl(presignedUrl)
        .build();
  }

  private void validateFile(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new InvalidFileException("File must not be empty");
    }
    String contentType = file.getContentType();
    if (!PDF_CONTENT_TYPE.equals(contentType)) {
      throw new InvalidFileException("Only PDF files are allowed. Received: " + contentType);
    }
  }

  private String buildObjectPath(String userName, String documentName) {
    // Sanitizar para evitar path traversal
    String safeUser = userName.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    String safeName = documentName.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    return safeUser + "/" + safeName + ".pdf";
  }

  /**
   * Busca el tag por nombre en la BD; si no existe lo crea. Esto evita duplicados y centraliza la
   * gestión de tags.
   */
  private List<Tag> resolveTags(List<String> tagNames) {
    if (tagNames == null || tagNames.isEmpty()) {
      return List.of();
    }
    return tagNames.stream()
        .map(
            name ->
                tagRepository.findByName(name).orElseGet(() -> tagRepository.save(new Tag(name))))
        .toList();
  }
}
