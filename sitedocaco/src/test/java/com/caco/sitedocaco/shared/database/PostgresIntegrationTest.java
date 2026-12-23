package com.caco.sitedocaco.shared.database;

import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.entity.UserEvent.ParticipationStatus;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.events.repository.UserEventRepository;
import com.caco.sitedocaco.features.events.service.EventService;
import com.caco.sitedocaco.features.stickers.entity.Sticker;
import com.caco.sitedocaco.features.stickers.repository.StickerRepository;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.entity.UserProfile;
import com.caco.sitedocaco.features.users.repository.UserProfileRepository;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.shared.entity.CourseType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sobe a aplicação como em produção: PostgreSQL criado pelas migrações e conferido com as entidades
 * ({@code ddl-auto=validate}). Aqui ficam os casos que o SQLite não pega: chaves estrangeiras, restrições únicas,
 * tamanho de colunas e concorrência.
 */
@EnabledIfEnvironmentVariable(named = PostgresTestDatabase.ENABLED_BY, matches = ".+")
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext // fecha as conexões antes de o esquema ser apagado
class PostgresIntegrationTest {

    private static PostgresTestDatabase database;

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void production(DynamicPropertyRegistry registry) {
        database = new PostgresTestDatabase();
        database.configure(registry);
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @AfterAll
    static void dropSchema() {
        database.close();
    }

    @Autowired MockMvc mvc;
    @Autowired EventService eventService;
    @Autowired EventRepository events;
    @Autowired UserEventRepository participations;
    @Autowired StickerRepository stickers;
    @Autowired UserRepository users;
    @Autowired UserProfileRepository profiles;

    @Test
    void consultasPublicasFuncionamNoPostgres() throws Exception {
        for (String path : new String[]{"/public/home", "/public/bulletins", "/public/events/upcoming", "/public/events/past",
                "/public/events/month", "/public/exams", "/public/exams/subjects", "/public/exams/years",
                "/public/exams/professors", "/public/stickers"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    void excluirEventoLevaAsParticipacoesEPreservaOsAdesivos() throws Exception {
        User person = person("participante@dac.unicamp.br");
        Event event = event("com-participantes");
        eventService.saveEventForUser(event.getId(), person.getId(), ParticipationStatus.GOING);
        Sticker sticker = new Sticker();
        sticker.setName("Adesivo do evento");
        sticker.setImageUrl("https://exemplo/adesivo.png");
        sticker.setOriginEvent(event);
        stickers.save(sticker);

        mvc.perform(delete("/admin/events/" + event.getId()).with(user(person.getEmail()).roles("ADMIN")))
                .andExpect(status().isNoContent());

        assertThat(events.existsById(event.getId())).isFalse();
        assertThat(participations.count()).isZero();
        assertThat(stickers.findById(sticker.getId()).orElseThrow().getOriginEvent()).isNull();
    }

    @Test
    void cliquesSimultaneosGravamUmaSoParticipacao() throws Exception {
        User person = person("apressade@dac.unicamp.br");
        Event event = event("muitos-cliques");
        List<Callable<Void>> clicks = Collections.nCopies(10, () -> {
            eventService.saveEventForUser(event.getId(), person.getId(), ParticipationStatus.INTERESTED);
            return null;
        });

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            for (Future<Void> click : pool.invokeAll(clicks)) click.get(); // nenhum falha
        }

        assertThat(participations.count()).isEqualTo(1);
        eventService.deleteEvent(event.getId());
    }

    private User person(String email) {
        User person = new User();
        person.setEmail(email);
        person.setUsername("Pessoa de teste");
        User saved = users.save(person);
        UserProfile profile = new UserProfile();
        profile.setUser(saved);
        profile.setCourse(CourseType.CIENCIAS_DA_COMPUTACAO);
        profile.setEntryYear(2024);
        profiles.save(profile);
        return saved;
    }

    private Event event(String slug) {
        Event event = new Event();
        event.setTitle(slug);
        event.setSlug(slug);
        event.setStartDate(LocalDateTime.now());
        event.setEndDate(LocalDateTime.now().plusHours(1));
        event.setImportance(Event.EventImportance.MINOR);
        return events.save(event);
    }
}
