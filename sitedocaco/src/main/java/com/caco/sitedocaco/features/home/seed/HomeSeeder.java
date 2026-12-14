package com.caco.sitedocaco.features.home.seed;

import com.caco.sitedocaco.features.home.entity.Banner;
import com.caco.sitedocaco.features.home.entity.Warning;
import com.caco.sitedocaco.features.home.repository.BannerRepository;
import com.caco.sitedocaco.features.home.repository.WarningRepository;
import com.caco.sitedocaco.shared.config.local.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.SampleFiles;
import com.caco.sitedocaco.shared.config.local.SeedOrder;
import com.caco.sitedocaco.shared.entity.SeverityLevel;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.time.LocalDateTime;

@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class HomeSeeder implements LocalSeeder {

    private final BannerRepository banners;
    private final WarningRepository warnings;
    private final SampleFiles files;

    @Override
    public void seed() {
        Color[] colors = {new Color(90, 60, 140), new Color(180, 120, 30)};
        for (int i = 0; i < colors.length; i++) {
            Banner banner = new Banner();
            banner.setTitle("Banner de exemplo " + (i + 1));
            banner.setImageUrl(files.image(ImageKind.BANNER, 1260, 540, colors[i]));
            banner.setTargetLink("https://www.ic.unicamp.br/");
            banner.setDisplayOrder(i + 1);
            banner.setActive(true);
            banners.save(banner);
        }

        Warning warning = new Warning();
        warning.setMarkdownText("Este é um **aviso de exemplo** do ambiente local.");
        warning.setSeverityLevel(SeverityLevel.MEDIUM);
        warning.setStartsAt(LocalDateTime.now().minusDays(1));
        warning.setExpiresAt(LocalDateTime.now().plusYears(1));
        warnings.save(warning);
    }
}
