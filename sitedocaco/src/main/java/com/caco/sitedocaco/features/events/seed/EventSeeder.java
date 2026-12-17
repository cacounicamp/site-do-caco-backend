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

    // "src" do "Incorporar um mapa" do Google Maps: o site só mostra o mapa na página com esse tipo de link
    private static final String IC_MAP =
            "https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d14734.283015868898!2d-47.06153522000167!3d-22.82960431711823!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x94c8c153684c9b8d%3A0x1aa3c51e3317b873!2sInstituto%20de%20Computa%C3%A7%C3%A3o%20-%20IC%203%20%2F%203.5%20-%20Unicamp!5e0!3m2!1spt-BR!2sbr!4v1797221028181!5m2!1spt-BR!2sbr";
    private static final String FEEC_MAP =
            "https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d3517.1195414933927!2d-47.06334006225142!3d-22.819057495631505!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x94c8c7672a66bf5d%3A0xe2ac1445ada25c91!2sFaculdade%20de%20Engenharia%20El%C3%A9trica%20e%20de%20Computa%C3%A7%C3%A3o%20da%20Universidade%20Estadual%20de%20Campinas%20-%20FEEC%2FUNICAMP!5e0!3m2!1spt-BR!2sbr!4v1797280757235!5m2!1spt-BR!2sbr";
    private static final String IE_MAP =
            "https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d3517.173076308101!2d-47.0672207519464!3d-22.816984666387796!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x94c8c15302cf02a1%3A0xe7d6404b5454e569!2sInstituto%20de%20Economia%20da%20Unicamp!5e0!3m2!1spt-BR!2sbr!4v1797280778650!5m2!1spt-BR!2sbr";
    private static final String PRACA_MAP =
            "https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d3517.1067819995696!2d-47.070235372716205!3d-22.819551507688075!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x94c8c6ae21e92531%3A0x216193ce0f42e6e!2sPra%C3%A7a%20da%20Paz!5e0!3m2!1spt-BR!2sbr!4v1797280855071!5m2!1spt-BR!2sbr";
    private static final String OBSERVATORIO_MAP =
            "https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d1779.3015123013445!2d-47.060285140617495!3d-22.81516388311958!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x94c8c40034d8274d%3A0x46cd3d916e17dd67!2sMuseu%20Explorat%C3%B3rio%20de%20Ci%C3%AAncias!5e0!3m2!1spt-BR!2sbr!4v1797280914883!5m2!1spt-BR!2sbr";

    private static final String CAMPUS = "Cidade Universitária Zeferino Vaz, Campinas - SP";

    /** Os cinco primeiros são os lugares com mapa próprio; salas usam o do prédio. Endereço e mapa são opcionais. */
    private static final List<Place> PLACES = List.of(
            new Place("Instituto de Computação", "Av. Albert Einstein, 1251 - " + CAMPUS, IC_MAP),
            new Place("FEEC", CAMPUS, FEEC_MAP),
            new Place("Instituto de Economia", CAMPUS, IE_MAP),
            new Place("Praça da Paz", CAMPUS, PRACA_MAP),
            new Place("Observatório", CAMPUS, OBSERVATORIO_MAP),
            new Place("Auditório do IC", CAMPUS, IC_MAP),
            new Place("IC-3.5 · Sala 352", CAMPUS, IC_MAP),
            new Place("FEEC · Salão Nobre", CAMPUS, FEEC_MAP),
            new Place("Online (videochamada)", null, null),
            new Place("IC-4 · Sala de convivência", null, IC_MAP),
            new Place("Laboratório CC00", CAMPUS, IC_MAP),
            new Place("Laboratório CC02", CAMPUS, IC_MAP),
            new Place("Ciclo Básico · CB01", CAMPUS, null),
            new Place("Ciclo Básico · CB12", CAMPUS, null),
            new Place("Pavilhão Básico · PB18", CAMPUS, null),
            new Place("Restaurante Universitário", CAMPUS, null),
            new Place("Biblioteca Central · Auditório", CAMPUS, null),
            new Place("Teatro de Arena", null, null),
            new Place("Ginásio Multidisciplinar", CAMPUS, null),
            new Place("IMECC · Sala 224", CAMPUS, null));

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

    private record Place(String name, String address, String mapUrl) {
    }

    /** Um evento ainda não salvo e o que falta para gerar a capa. */
    private record Draft(Event event, String subtitle, boolean cover, int index) {
    }

    @Override
    public void seed() {
        Random random = context.random(getClass());
        LocalDateTime now = LocalDateTime.now();
        List<Location> places = places();

        List<Draft> drafts = new ArrayList<>(List.of(
                fixed("Churrasco da Computação", "churrasco-exemplo", places.getFirst(), now.minusDays(30), 0),
                fixed("Feira de projetos", "feira-exemplo", places.getFirst(), now.minusHours(1), 1),
                fixed("Maratona de programação", "maratona-exemplo", places.getFirst(), now.plusDays(14), 2)));
        int extra = context.amount(SeedItem.EVENTS) - drafts.size();
        for (int i = 0; i < extra; i++) {
            drafts.add(random(random, now, places, i, extra));
        }

        List<String> covers = files.inParallel(drafts, draft -> draft.cover()
                ? files.cover(ImageKind.EVENT_COVER, 1280, 720, draft.event().getTitle(), draft.subtitle(),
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

    private List<Location> places() {
        List<Location> places = new ArrayList<>();
        for (int i = 0; i < context.amount(SeedItem.LOCATIONS); i++) {
            // Passando da lista, completa com salas do IC
            Place place = i < PLACES.size() ? PLACES.get(i) : new Place("IC-3 · Sala " + (300 + i), CAMPUS, IC_MAP);
            Location location = new Location();
            location.setName(place.name());
            location.setAddress(place.address());
            location.setLocationUrl(place.mapUrl());
            places.add(locations.save(location));
        }
        return places;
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
