package com.caco.sitedocaco.features.users;

import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.entity.UserProfile;
import com.caco.sitedocaco.features.users.repository.UserProfileRepository;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.shared.entity.CourseType;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("local")
@AutoConfigureMockMvc
class UserSearchIntegrationTest {

    private static final RequestPostProcessor SUPER_ADMIN = user("superadmin@dac.unicamp.br").roles("SUPER_ADMIN");
    private static final RequestPostProcessor ADMIN = user("admin@dac.unicamp.br").roles("ADMIN");

    @TempDir
    static Path dir;

    @DynamicPropertySource
    static void isolatedData(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dir.resolve("users.db"));
        registry.add("app.storage.local.dir", () -> dir.resolve("uploads").toString());
    }

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired UserProfileRepository profiles;

    private String search(String query, int page, int size) throws Exception {
        return mvc.perform(get("/super-admin/users/search").with(SUPER_ADMIN)
                        .param("q", query).param("page", "" + page).param("size", "" + size))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private List<String> names(String query) throws Exception {
        return JsonPath.read(search(query, 0, 20), "$.content[*].name");
    }

    @Test
    void searchesByNameOrEmailIgnoringAccentsAndCase() throws Exception {
        User maria = new User();
        maria.setUsername("Márcia Conceição");
        maria.setEmail("m123456@dac.unicamp.br");
        users.save(maria);

        assertThat(names("marcia conceicao")).containsExactly("Márcia Conceição");
        assertThat(names("M123456")).containsExactly("Márcia Conceição");
        assertThat(names("ADMIN")).containsExactly("Admin", "Super admin");
        assertThat(names("ninguém")).isEmpty();
        assertThat(names("  ")).isEmpty();

        String second = search("admin", 1, 1);
        assertThat(JsonPath.<List<String>>read(second, "$.content[*].name")).containsExactly("Super admin");
        assertThat(second).contains("\"totalElements\":2");
    }

    @Test
    void onlySuperAdminCanSearch() throws Exception {
        // Com formulário de perfil preenchido, a recusa vem da permissão e não do filtro de formulário.
        User admin = users.findByEmail("admin@dac.unicamp.br").orElseThrow();
        if (!profiles.existsByUserEmail(admin.getEmail())) {
            UserProfile profile = new UserProfile();
            profile.setUser(admin);
            profile.setCourse(CourseType.CIENCIAS_DA_COMPUTACAO);
            profile.setEntryYear(2025);
            profiles.save(profile);
        }
        mvc.perform(get("/super-admin/users/search").with(ADMIN).param("q", "a"))
                .andExpect(status().isForbidden());
    }
}
