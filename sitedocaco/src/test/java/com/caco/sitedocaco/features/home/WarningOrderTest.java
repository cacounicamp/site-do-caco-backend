package com.caco.sitedocaco.features.home;

import com.caco.sitedocaco.features.home.entity.Warning;
import com.caco.sitedocaco.features.home.repository.WarningRepository;
import com.caco.sitedocaco.shared.entity.SeverityLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("local")
class WarningOrderTest {

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("warnings.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired WarningRepository warnings;

    @Test
    void osMaisGravesVemPrimeiro() {
        warnings.deleteAll();
        for (SeverityLevel level : List.of(SeverityLevel.MEDIUM, SeverityLevel.CRITICAL, SeverityLevel.LOW, SeverityLevel.HIGH)) {
            Warning warning = new Warning();
            warning.setMarkdownText(level.name());
            warning.setSeverityLevel(level);
            warning.setStartsAt(LocalDateTime.now().minusDays(1));
            warning.setExpiresAt(LocalDateTime.now().plusDays(1));
            warnings.save(warning);
        }

        assertThat(warnings.findActiveWarnings(LocalDateTime.now())).extracting(Warning::getSeverityLevel)
                .containsExactly(SeverityLevel.CRITICAL, SeverityLevel.HIGH, SeverityLevel.MEDIUM, SeverityLevel.LOW);
    }
}
