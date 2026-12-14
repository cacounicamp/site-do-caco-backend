package com.caco.sitedocaco.features.bulletins.seed;

import com.caco.sitedocaco.features.bulletins.entity.Bulletin;
import com.caco.sitedocaco.features.bulletins.repository.BulletinRepository;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.shared.config.local.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.LocalUser;
import com.caco.sitedocaco.shared.config.local.SeedOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class BulletinSeeder implements LocalSeeder {

    private final BulletinRepository bulletins;
    private final UserRepository users;

    @Override
    public void seed() {
        User author = users.findByEmail(LocalUser.EDITOR.email()).orElseThrow();
        String[] titles = {"Bem-vindos ao ambiente local", "Semana de recepção", "Assembleia geral"};
        for (int i = 0; i < titles.length; i++) {
            bulletins.save(Bulletin.builder()
                    .title(titles[i])
                    .slug("informe-exemplo-" + (i + 1))
                    .summary("Resumo do informe de exemplo " + (i + 1) + ".")
                    .content("## " + titles[i] + "\n\nTexto de exemplo em **Markdown**.")
                    .author(author)
                    .publishDate(LocalDateTime.now().minusDays(i + 1))
                    .build());
        }
    }
}
