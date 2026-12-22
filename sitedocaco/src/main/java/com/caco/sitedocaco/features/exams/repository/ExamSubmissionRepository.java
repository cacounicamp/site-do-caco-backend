package com.caco.sitedocaco.features.exams.repository;

import com.caco.sitedocaco.features.exams.entity.ExamSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ExamSubmissionRepository extends JpaRepository<ExamSubmission, UUID> {
    long countByFileHash(String fileHash);

    /** Toma o envio para si: devolve 0 se outra decisão chegou antes. */
    @Modifying
    @Query("DELETE FROM ExamSubmission s WHERE s.id = :id")
    int claim(@Param("id") UUID id);
}
