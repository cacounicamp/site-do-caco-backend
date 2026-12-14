package com.caco.sitedocaco.features.events.seed;

import com.caco.sitedocaco.shared.config.local.auth.LocalUser;
import com.caco.sitedocaco.shared.config.local.media.SampleFiles;
import com.caco.sitedocaco.shared.config.local.seed.FakeData;
import com.caco.sitedocaco.shared.config.local.seed.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.seed.SeedContext;
import com.caco.sitedocaco.shared.config.local.seed.SeedItem;
import com.caco.sitedocaco.shared.config.local.seed.SeedOrder;
import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.Location;
import com.caco.sitedocaco.features.events.entity.UserEvent;
import com.caco.sitedocaco.features.events.repository.EventGalleryItemRepository;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.events.repository.LocationRepository;
import com.caco.sitedocaco.features.events.repository.UserEventRepository;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.IntStream;

/** Locais, eventos, galerias e quem marcou presença. */
@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class EventSeeder implements LocalSeeder {

    private static final List<String> ROOMS = List.of(
            "Auditório do IC", "IC-3.5 · Sala 352", "IC-4 · Sala de convivência", "Laboratório CC00",
            "Laboratório CC02", "Ciclo Básico · CB01", "Ciclo Básico · CB12", "Pavilhão Básico · PB18",
            "Praça da Paz", "Restaurante Universitário", "Biblioteca Central · Auditório", "Teatro de Arena",
            "Ginásio Multidisciplinar", "FEEC · Salão Nobre", "IMECC · Sala 224", "Online (videochamada)");

    private static final List<String> FORMATS = List.of(
            "Workshop de %s", "Palestra: %s", "Minicurso de %s", "Roda de conversa sobre %s", "Oficina de %s",
            "Grupo de estudos: %s", "Mesa-redonda: %s");

    private static final List<String> SUBJECTS = List.of(
            "Git e GitHub", "Linux para iniciantes", "programação competitiva", "segurança da informação",
            "inteligência artificial", "desenvolvimento web", "carreira acadêmica", "acessibilidade digital",
            "software livre", "LaTeX", "bancos de dados", "computação quântica", "saúde mental na graduação",
            "diversidade na computação", "entrevistas de estágio", "jogos com Godot", "eletrônica e Arduino");

    private static final List<String> SOCIALS = List.of(
            "Churrasco de integração", "Cine CACo", "Noite de jogos", "Café com o CACo", "Assembleia do CACo",
            "Reunião aberta da gestão", "Feira de estágios", "Hackathon do IC", "Plantão de dúvidas",
            "Sarau da Computação", "Campeonato de futsal", "Recepção de Caloures");

    private final EventRepository events;
    private final EventGalleryItemRepository gallery;
    private final LocationRepository locations;
    private final UserEventRepository participations;
    private final UserRepository users;
    private final SeedContext context;
    private final SampleFiles files;

    /** Um evento ainda não salvo e o que falta para gerar a capa. */
    private record Draft(Event event, String subtitle, boolean cover, int index) {
    }

    @Override
    public void seed() {
        Random random = context.random(getClass());
        LocalDateTime now = LocalDateTime.now();
        List<Location> places = places(random);

        List<Draft> drafts = new ArrayList<>(List.of(
                fixed("Churrasco da Computação", "churrasco-exemplo", places.getFirst(), now.minusDays(30), 0),
                fixed("Feira de projetos", "feira-exemplo", places.getFirst(), now.minusHours(1), 1),
                fixed("Maratona de programação", "maratona-exemplo", places.getFirst(), now.plusDays(14), 2)));
        int extra = context.amount(SeedItem.EVENTS) - drafts.size();
        for (int i = 0; i < extra; i++) {
            drafts.add(random(random, now, places, i, extra));
        }

        List<String> covers = files.inParallel(drafts, draft -> draft.cover()
                ? files.cover(ImageKind.EVENT_COVER, 800, 600, draft.event().getTitle(), draft.subtitle(),
                3000 + draft.index())
                : "");
        for (int i = 0; i < drafts.size(); i++) {
            Event event = drafts.get(i).event();
            if (drafts.get(i).cover()) event.setCoverImage(covers.get(i));
            events.save(event);
        }

        List<Event> saved = drafts.stream().map(Draft::event).toList();
        galleries(random, saved, now);
        participations(random, saved, now);
    }

    private List<Location> places(Random random) {
        List<Location> places = new ArrayList<>();
        places.add(place("IC-3", "Av. Albert Einstein, 1251 - Cidade Universitária, Campinas - SP",
                "https://maps.google.com/?q=IC+Unicamp"));
        int extra = context.amount(SeedItem.LOCATIONS) - 1;
        for (int i = 0; i < extra; i++) {
            String name = i < ROOMS.size() ? ROOMS.get(i) : "IC-3 · Sala " + (300 + i);
            // Endereço e mapa são opcionais: deixa alguns sem
            places.add(place(name,
                    i % 7 == 6 ? null : "Rua Saturnino de Brito, " + (10 + random.nextInt(900)) + " - Campinas - SP",
                    i % 5 == 4 ? null : "https://maps.google.com/?q=" + FakeData.slug(name)));
        }
        return places;
    }

    private Location place(String name, String address, String url) {
        Location location = new Location();
        location.setName(name);
        location.setAddress(address);
        location.setLocationUrl(url);
        return locations.save(location);
    }

    private Draft fixed(String title, String slug, Location location, LocalDateTime start, int index) {
        Event event = event(title, slug, "Descrição de exemplo para **" + title + "**.", start, start.plusHours(4));
        event.setLocation(location);
        event.setImportance(Event.EventImportance.MAJOR);
        return new Draft(event, context.isMinimal() ? null : location.getName(), true, index);
    }

    /** Cerca de 65% já passaram, poucos acontecem agora e o resto se concentra nos próximos meses. */
    private Draft random(Random random, LocalDateTime now, List<Location> places, int i, int total) {
        String title = FakeData.chance(random, 60)
                ? String.format(FakeData.pick(random, FORMATS), FakeData.pick(random, SUBJECTS))
                : FakeData.pick(random, SOCIALS);
        if (FakeData.chance(random, 25)) title += " #" + (2 + random.nextInt(8));

        LocalDateTime start;
        LocalDateTime end;
        if (i < Math.min(3, total / 5)) { // acontecendo agora
            start = now.minusHours(1 + random.nextInt(20)).truncatedTo(ChronoUnit.HOURS);
            end = now.plusHours(2 + random.nextInt(30)).truncatedTo(ChronoUnit.HOURS);
        } else {
            int days = i % 100 < 65 ? -(1 + random.nextInt(720)) : 1 + (int) (Math.pow(random.nextDouble(), 1.6) * 150);
            start = now.plusDays(days).withHour(8 + random.nextInt(12)).withMinute(30 * random.nextInt(2))
                    .truncatedTo(ChronoUnit.MINUTES);
            end = FakeData.chance(random, 10) ? start.plusDays(1 + random.nextInt(4)) : start.plusHours(1 + random.nextInt(4));
        }

        Location location = FakeData.chance(random, 92) ? FakeData.pick(random, places) : null;
        String description = FakeData.sentences(random, 2) + "\n\n## Programação\n\n- Abertura\n- " + title
                + "\n- Conversa aberta\n\n" + FakeData.sentences(random, 3);
        Event event = event(title, FakeData.slug(title) + "-" + (i + 1), description, start, end);
        event.setLocation(location);
        event.setImportance(FakeData.chance(random, 25) ? Event.EventImportance.MAJOR : Event.EventImportance.MINOR);

        String subtitle = start.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                + (location == null ? "" : " · " + location.getName());
        return new Draft(event, subtitle, FakeData.chance(random, 85), i + 3);
    }

    private static Event event(String title, String slug, String description, LocalDateTime start, LocalDateTime end) {
        Event event = new Event();
        event.setTitle(title);
        event.setSlug(slug);
        event.setDescription(description);
        event.setStartDate(start);
        event.setEndDate(end);
        return event;
    }

    private void galleries(Random random, List<Event> saved, LocalDateTime now) {
        Event churrasco = saved.getFirst();
        if (context.isMinimal()) {
            item(churrasco, files.photo(ImageKind.GALLERY_ITEM, 800, 600, 4000), "Foto de exemplo");
            return;
        }
        // Proporções variadas, inclusive em pé, porque a galeria aceita qualquer uma
        int[][] formats = {{1200, 800}, {800, 1200}, {1000, 1000}, {1600, 900}, {900, 1200}};
        List<String> photos = files.inParallel(IntStream.range(0, Math.min(saved.size(), 60)).boxed().toList(), i ->
                files.photo(ImageKind.GALLERY_ITEM, formats[i % formats.length][0], formats[i % formats.length][1], 4000 + i));
        List<String> captions = List.of("Galera reunida", "Momento da abertura", "Sala cheia!", "Premiação",
                "Bastidores da organização", "Hora do café", "Quem ficou até o fim");

        for (Event event : saved) {
            boolean first = event == churrasco;
            if (event.getEndDate().isAfter(now) || !first && !FakeData.chance(random, 40)) continue;
            int count = first ? 24 : 2 + random.nextInt(10);
            for (int i = 0; i < count; i++) {
                item(event, FakeData.pick(random, photos),
                        FakeData.chance(random, 60) ? FakeData.pick(random, captions) : null);
            }
        }
    }

    private void item(Event event, String url, String caption) {
        EventGalleryItem item = new EventGalleryItem();
        item.setEvent(event);
        item.setMediaUrl(url);
        item.setType(EventGalleryItem.MediaType.IMAGE);
        item.setCaption(caption);
        gallery.save(item);
    }

    private void participations(Random random, List<Event> saved, LocalDateTime now) {
        if (context.isMinimal()) return;
        UserEvent.ParticipationStatus[] statuses = UserEvent.ParticipationStatus.values();
        for (User user : users.findAll()) {
            boolean student = user.getEmail().equals(LocalUser.STUDENT.email());
            List<Event> shuffled = new ArrayList<>(saved);
            Collections.shuffle(shuffled, random);
            // O estudante local marca vários eventos futuros, para "meus eventos" não ficar vazio
            List<Event> chosen = student
                    ? shuffled.stream().sorted(Comparator.comparing((Event e) -> e.getEndDate().isBefore(now)))
                    .limit(15).toList()
                    : shuffled.subList(0, Math.min(shuffled.size(), random.nextInt(8)));
            for (Event event : chosen) {
                UserEvent participation = new UserEvent();
                participation.setUser(user);
                participation.setEvent(event);
                participation.setStatus(statuses[random.nextInt(statuses.length)]);
                participations.save(participation);
            }
        }
    }
}
