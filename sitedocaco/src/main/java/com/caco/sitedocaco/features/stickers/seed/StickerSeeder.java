package com.caco.sitedocaco.features.stickers.seed;

import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.stickers.entity.RedemptionCode;
import com.caco.sitedocaco.features.stickers.entity.Sticker;
import com.caco.sitedocaco.features.stickers.entity.UserSticker;
import com.caco.sitedocaco.features.stickers.repository.RedemptionCodeRepository;
import com.caco.sitedocaco.features.stickers.repository.StickerRepository;
import com.caco.sitedocaco.features.stickers.repository.UserStickerRepository;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.shared.config.local.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.LocalUser;
import com.caco.sitedocaco.shared.config.local.SampleFiles;
import com.caco.sitedocaco.shared.config.local.SeedOrder;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.awt.Color;

@Component
@Profile("local")
@Order(SeedOrder.USES_CONTENT)
@RequiredArgsConstructor
class StickerSeeder implements LocalSeeder {

    private final StickerRepository stickers;
    private final UserStickerRepository userStickers;
    private final RedemptionCodeRepository redemptionCodes;
    private final EventRepository events;
    private final UserRepository users;
    private final SampleFiles files;

    @Override
    public void seed() {
        Event event = events.findBySlug("churrasco-exemplo").orElseThrow();
        User student = users.findByEmail(LocalUser.STUDENT.email()).orElseThrow();

        Sticker owned = sticker("Adesivo do Churrasco", event, new Color(200, 70, 50));
        Sticker toClaim = sticker("Adesivo para resgatar", null, new Color(30, 140, 150));

        UserSticker userSticker = new UserSticker();
        userSticker.setUser(student);
        userSticker.setSticker(owned);
        userStickers.save(userSticker);

        RedemptionCode code = new RedemptionCode();
        code.setCode("TESTE1234");
        code.setSticker(toClaim);
        code.setIsOneTimeUse(false);
        redemptionCodes.save(code);
    }

    private Sticker sticker(String name, Event event, Color color) {
        Sticker sticker = new Sticker();
        sticker.setName(name);
        sticker.setDescription("Adesivo de exemplo.");
        sticker.setImageUrl(files.image(ImageKind.STICKER, 500, 500, color));
        sticker.setOriginEvent(event);
        return stickers.save(sticker);
    }
}
