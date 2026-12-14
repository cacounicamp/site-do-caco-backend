package com.caco.sitedocaco.features.whatsapp.seed;

import com.caco.sitedocaco.shared.config.local.seed.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.seed.SeedContext;
import com.caco.sitedocaco.shared.config.local.seed.SeedOrder;
import com.caco.sitedocaco.features.whatsapp.entity.WhatsAppGroup;
import com.caco.sitedocaco.features.whatsapp.repository.WhatsAppGroupRepository;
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
    private final SeedContext context;

    /** Um grupo por curso e ano de ingresso: a quantidade é limitada pelos anos, por isso não é configurável. */
    @Override
    public void seed() {
        int lastYear = LocalDateTime.now().getYear() - 1;
        int years = context.isMinimal() ? 1 : 8;
        for (CourseType course : new CourseType[]{CourseType.CIENCIAS_DA_COMPUTACAO, CourseType.ENGENHARIA_DA_COMPUTACAO}) {
            for (int year = lastYear; year > lastYear - years; year--) {
                WhatsAppGroup group = new WhatsAppGroup();
                group.setCourse(course);
                group.setEntryYear(year);
                group.setWhatsappLink("https://chat.whatsapp.com/exemplo");
                whatsAppGroups.save(group);
            }
        }
    }
}
