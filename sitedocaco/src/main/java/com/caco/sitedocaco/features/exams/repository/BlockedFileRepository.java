package com.caco.sitedocaco.features.exams.repository;

import com.caco.sitedocaco.features.exams.entity.BlockedFile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlockedFileRepository extends JpaRepository<BlockedFile, String> {
}
