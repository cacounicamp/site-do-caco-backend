package com.caco.sitedocaco.features.exams.repository;

import com.caco.sitedocaco.features.exams.entity.ExamSubmissionQuota;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface ExamSubmissionQuotaRepository extends JpaRepository<ExamSubmissionQuota, String> {
    @Modifying
    @Query("DELETE FROM ExamSubmissionQuota q WHERE q.day < :day")
    void deleteBefore(@Param("day") LocalDate day);
}
