package com.caco.sitedocaco.features.events.seed;

import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.Location;
import com.caco.sitedocaco.features.events.repository.EventGalleryItemRepository;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.events.repository.LocationRepository;
import com.caco.sitedocaco.shared.config.local.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.SampleFiles;
import com.caco.sitedocaco.shared.config.local.SeedOrder;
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
class EventSeeder implements LocalSeeder {

    private final EventRepository events;
    private final EventGalleryItemRepository gallery;
    private final LocationRepository locations;
    private final SampleFiles files;

    @Override
    public void seed() {
        LocalDateTime now = LocalDateTime.now();
        Location location = new Location();
        location.setName("IC-3");
        location.setAddress("Av. Albert Einstein, 1251 - Cidade Universitária, Campinas - SP");
        location.setLocationUrl("https://maps.google.com/?q=IC+Unicamp");
        locations.save(location);

        Event past = event("Churrasco da Computação", "churrasco-exemplo", location, now.minusDays(30));
        event("Feira de projetos", "feira-exemplo", location, now.minusHours(1));
        event("Maratona de programação", "maratona-exemplo", location, now.plusDays(14));

        EventGalleryItem item = new EventGalleryItem();
        item.setEvent(past);
        item.setMediaUrl(files.image(ImageKind.GALLERY_ITEM, 800, 600, new Color(150, 80, 60)));
        item.setType(EventGalleryItem.MediaType.IMAGE);
        item.setCaption("Foto de exemplo");
        gallery.save(item);
    }

    private Event event(String title, String slug, Location location, LocalDateTime start) {
        Event event = new Event();
        event.setTitle(title);
        event.setSlug(slug);
        event.setDescription("Descrição de exemplo para **" + title + "**.");
        event.setStartDate(start);
        event.setEndDate(start.plusHours(4));
        event.setLocation(location);
        event.setCoverImage(files.image(ImageKind.EVENT_COVER, 800, 600, new Color(60, 130, 90)));
        event.setImportance(Event.EventImportance.MAJOR);
        return events.save(event);
    }
}
