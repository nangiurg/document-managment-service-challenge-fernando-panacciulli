package com.clara.ops.challenge.document_management_service_challenge.dto;

import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DocumentDownloadResponse {

  private UUID id;
  private String documentName;
  private String downloadUrl;
}
