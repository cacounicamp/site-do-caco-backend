package com.caco.sitedocaco.features.events;

import com.caco.sitedocaco.features.events.entity.Event;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class EventStatusTest {

    private static Event.EventStatus status(int startInHours, int endInHours) {
        Event event = new Event();
        event.setStartDate(LocalDateTime.now().plusHours(startInHours));
        event.setEndDate(LocalDateTime.now().plusHours(endInHours));
        return event.getStatus();
    }

    @Test
    void comesFromTheDates() {
        assertThat(status(1, 2)).isEqualTo(Event.EventStatus.SCHEDULED);
        assertThat(status(-1, 1)).isEqualTo(Event.EventStatus.HAPPENING);
        assertThat(status(-2, -1)).isEqualTo(Event.EventStatus.ENDED);
    }
}
