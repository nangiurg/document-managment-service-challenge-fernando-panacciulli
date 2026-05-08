package com.clara.ops.challenge.document_management_service_challenge.controller;

import com.clara.ops.challenge.document_management_service_challenge.dto.DocumentDownloadResponse;
import com.clara.ops.challenge.document_management_service_challenge.dto.DocumentResponse;
import com.clara.ops.challenge.document_management_service_challenge.dto.DocumentSearchRequest;
import com.clara.ops.challenge.document_management_service_challenge.service.DocumentService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

  private final DocumentService documentService;

  /**
   * POST /documents Sube un PDF con metadata. Requiere: file, user, documentName. Tags son
   * opcionales.
   */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public DocumentResponse upload(
      @RequestParam("file") MultipartFile file,
      @RequestParam("user") String user,
      @RequestParam("documentName") String documentName,
      @RequestParam(value = "tags", required = false) List<String> tags) {

    return documentService.upload(file, user, documentName, tags);
  }

  /** GET /documents Busca documentos con filtros opcionales y paginación. */
  @GetMapping
  public Page<DocumentResponse> search(
      @RequestParam(required = false) String userName,
      @RequestParam(required = false) String documentName,
      @RequestParam(required = false) List<String> tags,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {

    DocumentSearchRequest request = new DocumentSearchRequest();
    request.setUserName(userName);
    request.setDocumentName(documentName);
    request.setTags(tags);

    return documentService.search(request, page, size);
  }

  /**
   * GET /documents/{id}/download Retorna una URL presignada temporal de MinIO para descargar el
   * documento.
   */
  @GetMapping("/{id}/download")
  public DocumentDownloadResponse download(@PathVariable UUID id) {
    return documentService.download(id);
  }
}
