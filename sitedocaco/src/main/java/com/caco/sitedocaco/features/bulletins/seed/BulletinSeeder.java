package com.caco.sitedocaco.features.bulletins.seed;

import com.caco.sitedocaco.shared.config.local.auth.LocalUser;
import com.caco.sitedocaco.shared.config.local.media.SampleFiles;
import com.caco.sitedocaco.shared.config.local.seed.FakeData;
import com.caco.sitedocaco.shared.config.local.seed.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.seed.SeedContext;
import com.caco.sitedocaco.shared.config.local.seed.SeedItem;
import com.caco.sitedocaco.shared.config.local.seed.SeedOrder;
import com.caco.sitedocaco.features.bulletins.entity.Bulletin;
import com.caco.sitedocaco.features.bulletins.repository.BulletinRepository;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.shared.entity.Role;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class BulletinSeeder implements LocalSeeder {

    private static final List<String> FIXED = List.of(
            "Bem-vindos ao ambiente local", "Semana de recepção", "Assembleia geral");

    private static final List<String> TITLES = List.of(
            "Abertas as inscrições para %s", "Resultado de %s", "O que mudou em %s", "Prazo prorrogado: %s",
            "Convite: %s", "Balanço de %s", "Chamada de voluntáries para %s", "Tudo o que você precisa saber sobre %s",
            "Atenção: nova data para %s", "Como foi %s");

    private static final List<String> TOPICS = List.of(
            "a Semana da Computação", "a matrícula em disciplinas eletivas", "o processo eleitoral do CACo",
            "a monitoria de MC102 e MC202", "as bolsas de auxílio estudantil", "o Hackathon do IC",
            "a reforma da sala de convivência", "o intercâmbio acadêmico", "a iniciação científica",
            "a feira de estágios e trabalho", "o campeonato interno de futsal", "a representação discente",
            "o grupo de estudos de programação competitiva", "as camisetas e moletons do curso",
            "a avaliação de disciplinas", "o acesso aos laboratórios fora do horário de aula");

    private final BulletinRepository bulletins;
    private final UserRepository users;
    private final SeedContext context;
    private final SampleFiles files;

    @Override
    public void seed() {
        Random random = context.random(getClass());
        LocalDateTime now = LocalDateTime.now();
        User editor = users.findByEmail(LocalUser.EDITOR.email()).orElseThrow();

        for (int i = 0; i < FIXED.size(); i++) {
            String title = FIXED.get(i);
            save("informe-exemplo-" + (i + 1), title, "Resumo do informe de exemplo " + (i + 1) + ".",
                    "## " + title + "\n\nTexto de exemplo em **Markdown**.", editor, now.minusDays(i + 1));
        }

        int extra = context.amount(SeedItem.BULLETINS) - FIXED.size();
        if (extra <= 0) return;

        List<User> authors = users.findAll().stream()
                .filter(u -> u.getRole() == Role.EDITOR || u.getRole() == Role.ADMIN)
                .toList();
        List<String> pictures = files.inParallel(IntStream.range(0, Math.min(extra, 12)).boxed().toList(),
                i -> files.photo(ImageKind.FREE, 960, 540, 2000 + i));

        for (int i = 0; i < extra; i++) {
            String topic = FakeData.pick(random, TOPICS);
            String title = String.format(FakeData.pick(random, TITLES), topic);
            // Um de cada tanto tem título comprido, para testar quebra de linha
            if (i % 17 == 3) title += " e os próximos passos definidos na última reunião aberta da gestão";
            String summary = FakeData.sentences(random, 1 + random.nextInt(2));
            // Metade é do editor local, para a área dele ter várias páginas; datas espalhadas em dois anos
            User author = i % 2 == 0 ? editor : FakeData.pick(random, authors);
            LocalDateTime date = now.minusDays(4 + (long) (i * 720.0 / extra)).minusMinutes(random.nextInt(600));

            save(FakeData.slug(title) + "-" + (i + 1), title, summary, content(random, topic, pictures), author, date);
        }
    }

    /** Markdown variado, para exercitar os estilos da página. */
    private static String content(Random random, String topic, List<String> pictures) {
        StringBuilder text = new StringBuilder(FakeData.sentences(random, 3));
        text.append("\n\n## Sobre ").append(topic).append("\n\n").append(FakeData.sentences(random, 4));
        if (FakeData.chance(random, 60)) {
            text.append("\n\n### O que fazer\n\n1. Ler este informe até o fim\n2. Preencher o **formulário** indicado")
                    .append("\n3. Ficar de olho no e-mail institucional");
        }
        if (FakeData.chance(random, 40)) {
            text.append("\n\n| Etapa | Prazo | Onde |\n|---|---|---|\n| Inscrição | 1ª semana | Site |\n")
                    .append("| Seleção | 2ª semana | IC-3 |\n| Resultado | 3ª semana | Informes |");
        }
        if (FakeData.chance(random, 45)) {
            text.append("\n\n![Foto ilustrativa](").append(FakeData.pick(random, pictures)).append(")");
        }
        if (FakeData.chance(random, 30)) {
            text.append("\n\n> ").append(FakeData.sentences(random, 1));
        }
        if (FakeData.chance(random, 15)) {
            text.append("\n\n```bash\ngit clone https://example.com/caco/exemplo.git\ncd exemplo && make\n```");
        }
        if (FakeData.chance(random, 50)) {
            text.append("\n\nMais detalhes na [página do IC](https://www.ic.unicamp.br/).");
        }
        return text.append("\n\n*").append(FakeData.sentences(random, 1)).append("*").toString();
    }

    private void save(String slug, String title, String summary, String content, User author, LocalDateTime date) {
        bulletins.save(Bulletin.builder()
                .slug(slug)
                .title(title)
                .summary(summary.length() > 255 ? summary.substring(0, 255) : summary)
                .content(content)
                .author(author)
                .publishDate(date)
                .build());
    }
}
