package com.clara.ops.challenge.document_management_service_challenge.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentSearchRequest {

  private String userName;
  private String documentName;
  private List<String> tags;
}
