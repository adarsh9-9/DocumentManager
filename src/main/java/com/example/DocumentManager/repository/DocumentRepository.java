package com.example.DocumentManager.repository;



import com.example.DocumentManager.entity.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DocumentRepository extends JpaRepository<DocumentEntity, Long> {

    // Simple LIKE search on cleaned_text
    @Query("SELECT d FROM DocumentEntity d " +
            "WHERE d.cleanedText LIKE CONCAT('%', :keyword, '%')")
    List<DocumentEntity> searchByKeyword(String keyword);
}
