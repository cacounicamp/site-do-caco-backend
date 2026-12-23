package com.caco.sitedocaco.features.home.seed;

import com.caco.sitedocaco.shared.config.local.media.SampleFiles;
import com.caco.sitedocaco.shared.config.local.seed.FakeData;
import com.caco.sitedocaco.shared.config.local.seed.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.seed.SeedContext;
import com.caco.sitedocaco.shared.config.local.seed.SeedItem;
import com.caco.sitedocaco.shared.config.local.seed.SeedOrder;
import com.caco.sitedocaco.features.home.entity.Banner;
import com.caco.sitedocaco.features.home.entity.Warning;
import com.caco.sitedocaco.features.home.repository.BannerRepository;
import com.caco.sitedocaco.features.home.repository.WarningRepository;
import com.caco.sitedocaco.shared.entity.SeverityLevel;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/** Banners e avisos da página inicial. */
@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class HomeSeeder implements LocalSeeder {

    /** Título e chamada. */
    private static final String[][] BANNERS = {
            {"Banner de exemplo 1", "Semana da Computação"},
            {"Banner de exemplo 2", "Inscrições abertas"},
            {"Hackathon do IC", "48 horas para tirar a ideia do papel"},
            {"Recepção de Caloures", "Venha conhecer o CACo"},
            {"Feira de estágios", "Traga seu currículo"},
            {"Moletom do curso", "Pedidos até o fim do mês"},
            {"Banco de provas", "Contribua com as suas"},
            {"Eleições do CACo", "Conheça as chapas"},
            {"Grupo de estudos", "Programação competitiva"},
            {"Figurinhas", "Participe dos eventos e colecione"}};

    private static final List<String> WARNINGS = List.of(
            "A sala do CACo ficará **fechada** nesta semana para manutenção.",
            "Prazo de matrícula terminando: confira o [calendário da DAC](https://www.dac.unicamp.br/).",
            "Instabilidade no Wi-Fi do IC-3. A equipe já foi avisada.",
            "Assembleia **extraordinária** na quinta-feira, às 18h, no auditório.",
            "Os armários não renovados serão esvaziados no fim do mês.",
            "O Restaurante Universitário terá horário reduzido no feriado.",
            "Inscrições para monitoria encerradas. Agradecemos a participação!",
            "Novo lote de moletons disponível para retirada.");

    private final BannerRepository banners;
    private final WarningRepository warnings;
    private final SeedContext context;
    private final SampleFiles files;

    @Override
    public void seed() {
        Random random = context.random(getClass());
        LocalDateTime now = LocalDateTime.now();

        for (int i = 0; i < context.amount(SeedItem.BANNERS); i++) {
            String title = i < BANNERS.length ? BANNERS[i][0] : "Banner extra " + (i + 1);
            String call = i < BANNERS.length ? BANNERS[i][1] : "Chamada de exemplo";
            Banner banner = new Banner();
            banner.setTitle(title);
            banner.setImageUrl(files.cover(ImageKind.BANNER, 1280, 720,
                    context.isMinimal() ? null : call, context.isMinimal() ? null : "CACo · exemplo", 5000 + i));
            banner.setTargetLink(i % 3 == 1 ? "https://www.dac.unicamp.br/" : "https://www.ic.unicamp.br/");
            banner.setDisplayOrder(i + 1);
            // Do sexto em diante ficam desativados, para o carrossel não virar um rolo sem fim
            banner.setActive(i < 5);
            banners.save(banner);
        }

        int total = context.amount(SeedItem.WARNINGS);
        if (total == 0) return;
        warning("Este é um **aviso de exemplo** do ambiente local.", SeverityLevel.MEDIUM,
                now.minusDays(1), now.plusYears(1));
        SeverityLevel[] levels = SeverityLevel.values();
        for (int i = 1; i < total; i++) {
            SeverityLevel level = levels[i % levels.length];
            // Só mais um ativo; o resto já venceu ou ainda vai começar
            LocalDateTime start = i == 1 ? now.minusDays(2)
                    : i % 5 == 0 ? now.plusDays(3 + random.nextInt(60))
                    : now.minusDays(20 + random.nextInt(600));
            warning(FakeData.pick(random, WARNINGS), i == 1 ? SeverityLevel.HIGH : level,
                    start, start.plusDays(i == 1 ? 9 : 1 + random.nextInt(14)));
        }
    }

    private void warning(String text, SeverityLevel level, LocalDateTime start, LocalDateTime end) {
        Warning warning = new Warning();
        warning.setMarkdownText(text);
        warning.setSeverityLevel(level);
        warning.setStartsAt(start);
        warning.setExpiresAt(end);
        warnings.save(warning);
    }
}
