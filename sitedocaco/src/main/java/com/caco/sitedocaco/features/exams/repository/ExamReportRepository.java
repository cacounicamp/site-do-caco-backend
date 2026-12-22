package com.caco.sitedocaco.features.exams.repository;

import com.caco.sitedocaco.features.exams.entity.ExamReport;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Kind;
import com.caco.sitedocaco.features.exams.entity.ExamReport.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ExamReportRepository extends JpaRepository<ExamReport, UUID> {

    boolean existsByReporterIdAndExamIdAndKindAndStatus(UUID reporterId, UUID examId, Kind kind, Status status);

    long countByReporterIdAndCreatedAtAfter(UUID reporterId, LocalDateTime after);

    List<ExamReport> findByReporterIdOrderByCreatedAtDesc(UUID reporterId);

    List<ExamReport> findByExamIdAndStatus(UUID examId, Status status);

    List<ExamReport> findByExamIdInAndStatusOrderByCreatedAt(Collection<UUID> examIds, Status status);

    /** As provas com denúncias abertas, a mais antiga primeiro. */
    @Query(value = "SELECT r.examId FROM ExamReport r WHERE r.status = :status GROUP BY r.examId ORDER BY MIN(r.createdAt)",
            countQuery = "SELECT COUNT(DISTINCT r.examId) FROM ExamReport r WHERE r.status = :status")
    Page<UUID> examsWithReports(@Param("status") Status status, Pageable pageable);
}
