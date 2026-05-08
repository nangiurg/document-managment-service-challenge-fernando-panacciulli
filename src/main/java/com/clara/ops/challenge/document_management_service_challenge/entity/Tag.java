package com.clara.ops.challenge.document_management_service_challenge.entity;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "tags",
    indexes = {@Index(name = "idx_tags_name", columnList = "name")})
@Getter
@Setter
@NoArgsConstructor
public class Tag {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(name = "id", updatable = false, nullable = false)
  private UUID id;

  @Column(name = "name", nullable = false, unique = true)
  private String name;

  public Tag(String name) {
    this.name = name;
  }
}
