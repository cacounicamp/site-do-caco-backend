package com.caco.sitedocaco.features.stickers.seed;

import com.caco.sitedocaco.shared.config.local.auth.LocalUser;
import com.caco.sitedocaco.shared.config.local.media.SampleFiles;
import com.caco.sitedocaco.shared.config.local.seed.FakeData;
import com.caco.sitedocaco.shared.config.local.seed.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.seed.SeedContext;
import com.caco.sitedocaco.shared.config.local.seed.SeedItem;
import com.caco.sitedocaco.shared.config.local.seed.SeedOrder;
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
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.IntStream;

/** Adesivos, códigos de resgate e quem já tem cada um. */
@Component
@Profile("local")
@Order(SeedOrder.USES_CONTENT)
@RequiredArgsConstructor
class StickerSeeder implements LocalSeeder {

    private static final List<String> NAMES = List.of(
            "Primeiro commit", "Café infinito", "Caça-bugs", "Rumo às estrelas", "Sobrevivi a MC102", "Robô do CACo",
            "Ponteiro perdido", "Deploy na sexta", "Maratonista", "Noite em claro", "Segmentation fault",
            "Veterane", "Calouratada", "Hackathon", "Feira de projetos", "Cine CACo", "Assembleia",
            "Compilou de primeira", "Stack overflow", "Árvore balanceada");

    private final StickerRepository stickers;
    private final UserStickerRepository userStickers;
    private final RedemptionCodeRepository redemptionCodes;
    private final EventRepository events;
    private final UserRepository users;
    private final SeedContext context;
    private final SampleFiles files;

    @Override
    public void seed() {
        if (context.amount(SeedItem.STICKERS) == 0) return;
        Random random = context.random(getClass());
        LocalDateTime now = LocalDateTime.now();
        Event churrasco = events.findBySlug("churrasco-exemplo").orElseThrow();
        List<Event> past = events.findAll().stream().filter(e -> e.getEndDate().isBefore(now)).toList();

        List<Sticker> list = new ArrayList<>(List.of(
                sticker("Adesivo do Churrasco", churrasco, now.minusDays(30)),
                sticker("Adesivo para resgatar", null, now.minusDays(1).minusHours(2))));
        for (int i = 0; i < context.amount(SeedItem.STICKERS) - 2; i++) {
            String name = NAMES.get(i % NAMES.size()) + (i < NAMES.size() ? "" : " " + (i / NAMES.size() + 1));
            // Os primeiros são recentes, para aparecer o selo de "Novo"
            LocalDateTime created = i < 2 ? now.minusHours(2 + i) : now.minusDays(2 + random.nextInt(500));
            Event event = FakeData.chance(random, 60) ? FakeData.pick(random, past) : null;
            list.add(sticker(name, event, created));
        }

        List<String> images = files.inParallel(IntStream.range(0, list.size()).boxed().toList(),
                i -> files.sticker(context.isMinimal() ? null : list.get(i).getName(), 6000 + i));
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setImageUrl(images.get(i));
            stickers.save(list.get(i));
        }

        code("TESTE1234", list.get(1), false, null, null);
        collections(random, list, now);
        if (!context.isMinimal()) codes(random, list, now);
    }

    private Sticker sticker(String name, Event event, LocalDateTime createdAt) {
        Sticker sticker = new Sticker();
        sticker.setName(name);
        sticker.setDescription("Adesivo de exemplo."
                + (event == null ? "" : " Distribuído em \"" + event.getTitle() + "\"."));
        sticker.setOriginEvent(event);
        sticker.setCreatedAt(createdAt);
        return sticker;
    }

    private void collections(Random random, List<Sticker> list, LocalDateTime now) {
        User student = users.findByEmail(LocalUser.STUDENT.email()).orElseThrow();
        // O "para resgatar" fica de fora, para o estudante local poder testar o código
        List<Sticker> available = new ArrayList<>(list);
        Sticker toClaim = available.remove(1);

        if (context.isMinimal()) {
            give(student, available.getFirst(), now);
            return;
        }
        for (User user : users.findAll()) {
            boolean isStudent = user.getId().equals(student.getId());
            Collections.shuffle(available, random);
            int count = isStudent ? available.size() / 2 : random.nextInt(7);
            available.stream().limit(count).forEach(s -> give(user, s, now.minusHours(random.nextInt(8000))));
            if (!isStudent && FakeData.chance(random, 20)) give(user, toClaim, now.minusHours(random.nextInt(24)));
        }
    }

    private void give(User user, Sticker sticker, LocalDateTime when) {
        UserSticker userSticker = new UserSticker();
        userSticker.setUser(user);
        userSticker.setSticker(sticker);
        userSticker.setObtainedAt(when);
        userStickers.save(userSticker);
    }

    /** Códigos em todos os estados: válidos, já usados e vencidos. */
    private void codes(Random random, List<Sticker> list, LocalDateTime now) {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Set<String> used = new HashSet<>();
        for (int i = 0; i < list.size(); i += 2) {
            for (int j = 0; j < 1 + random.nextInt(6); j++) {
                String code;
                do {
                    code = random.ints(10, 0, alphabet.length())
                            .collect(StringBuilder::new, (s, c) -> s.append(alphabet.charAt(c)), StringBuilder::append)
                            .toString();
                } while (!used.add(code));

                boolean oneTime = FakeData.chance(random, 80);
                LocalDateTime usedAt = oneTime && FakeData.chance(random, 45) ? now.minusDays(random.nextInt(60)) : null;
                LocalDateTime expiresAt = FakeData.chance(random, 50)
                        ? now.plusDays(random.nextInt(120) - 40) : null;
                code(code, list.get(i), oneTime, usedAt, expiresAt);
            }
        }
    }

    private void code(String value, Sticker sticker, boolean oneTime, LocalDateTime usedAt, LocalDateTime expiresAt) {
        RedemptionCode code = new RedemptionCode();
        code.setCode(value);
        code.setSticker(sticker);
        code.setIsOneTimeUse(oneTime);
        code.setIsUsed(usedAt != null);
        code.setUsedAt(usedAt);
        code.setExpiresAt(expiresAt);
        redemptionCodes.save(code);
    }
}
