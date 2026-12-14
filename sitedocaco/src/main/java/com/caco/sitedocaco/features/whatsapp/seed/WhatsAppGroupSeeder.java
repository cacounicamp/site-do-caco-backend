package com.caco.sitedocaco.features.whatsapp.seed;

import com.caco.sitedocaco.features.whatsapp.entity.WhatsAppGroup;
import com.caco.sitedocaco.features.whatsapp.repository.WhatsAppGroupRepository;
import com.caco.sitedocaco.shared.config.local.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.SeedOrder;
import com.caco.sitedocaco.shared.entity.CourseType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Profile("local")
@Order(SeedOrder.CONTENT)
@RequiredArgsConstructor
class WhatsAppGroupSeeder implements LocalSeeder {

    private final WhatsAppGroupRepository whatsAppGroups;

    @Override
    public void seed() {
        for (CourseType course : new CourseType[]{CourseType.CIENCIAS_DA_COMPUTACAO, CourseType.ENGENHARIA_DA_COMPUTACAO}) {
            WhatsAppGroup group = new WhatsAppGroup();
            group.setCourse(course);
            group.setEntryYear(LocalDateTime.now().getYear() - 1);
            group.setWhatsappLink("https://chat.whatsapp.com/exemplo");
            whatsAppGroups.save(group);
        }
    }
}
