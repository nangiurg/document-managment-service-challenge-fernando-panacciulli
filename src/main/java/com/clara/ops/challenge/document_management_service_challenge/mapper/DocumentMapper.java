package com.clara.ops.challenge.document_management_service_challenge.mapper;

import com.clara.ops.challenge.document_management_service_challenge.dto.DocumentResponse;
import com.clara.ops.challenge.document_management_service_challenge.entity.Document;
import com.clara.ops.challenge.document_management_service_challenge.entity.Tag;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DocumentMapper {

  public DocumentResponse toResponse(Document document) {
    List<String> tagNames = document.getTags().stream().map(Tag::getName).toList();

    return DocumentResponse.builder()
        .id(document.getId())
        .userName(document.getUserName())
        .documentName(document.getDocumentName())
        .fileSize(document.getFileSize())
        .fileType(document.getFileType())
        .tags(tagNames)
        .createdAt(document.getCreatedAt())
        .build();
  }
}
