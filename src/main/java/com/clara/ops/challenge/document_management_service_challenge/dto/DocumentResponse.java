package com.clara.ops.challenge.document_management_service_challenge.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DocumentResponse {

  private UUID id;
  private String userName;
  private String documentName;
  private Long fileSize;
  private String fileType;
  private List<String> tags;
  private LocalDateTime createdAt;
}
