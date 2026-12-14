package com.caco.sitedocaco.features.exams.repository;

import com.caco.sitedocaco.features.exams.entity.ExamType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExamTypeRepository extends JpaRepository<ExamType, UUID> {
    List<ExamType> findAllByOrderByDisplayOrderAscNameAsc();

    Optional<ExamType> findByNameIgnoreCase(String name);
}
