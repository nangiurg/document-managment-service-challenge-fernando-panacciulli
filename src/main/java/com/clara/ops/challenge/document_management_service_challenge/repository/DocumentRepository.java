package com.clara.ops.challenge.document_management_service_challenge.repository;

import com.clara.ops.challenge.document_management_service_challenge.entity.Document;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

  @Query(
      """
SELECT DISTINCT d FROM Document d
LEFT JOIN d.tags t
WHERE (:userName IS NULL OR LOWER(d.userName) = LOWER(:userName))
  AND (:documentName IS NULL OR LOWER(d.documentName) LIKE LOWER(CONCAT('%', :documentName, '%')))
  AND (:#{#tags == null || #tags.isEmpty()} = true OR t.name IN :tags)
ORDER BY d.createdAt DESC
""")
  Page<Document> search(
      @Param("userName") String userName,
      @Param("documentName") String documentName,
      @Param("tags") List<String> tags,
      Pageable pageable);
}
