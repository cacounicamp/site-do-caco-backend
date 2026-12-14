package com.caco.sitedocaco.features.users.seed;

import com.caco.sitedocaco.shared.config.local.auth.LocalUser;
import com.caco.sitedocaco.shared.config.local.media.SampleFiles;
import com.caco.sitedocaco.shared.config.local.seed.FakeData;
import com.caco.sitedocaco.shared.config.local.seed.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.seed.SeedContext;
import com.caco.sitedocaco.shared.config.local.seed.SeedItem;
import com.caco.sitedocaco.shared.config.local.seed.SeedOrder;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.entity.UserProfile;
import com.caco.sitedocaco.features.users.repository.UserProfileRepository;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.shared.entity.CourseType;
import com.caco.sitedocaco.shared.entity.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/** Os usuários da tela de login local e uma comunidade fictícia, que não faz login. */
@Component
@Profile("local")
@Order(SeedOrder.USERS)
@RequiredArgsConstructor
class UserSeeder implements LocalSeeder {

    private static final List<String> OTHER_COURSES = List.of(
            "Matemática Aplicada", "Engenharia Elétrica", "Física", "Estatística", "Engenharia de Controle",
            "Linguística", "Midialogia");

    private final UserRepository users;
    private final UserProfileRepository profiles;
    private final SeedContext context;
    private final SampleFiles files;

    @Override
    public void seed() {
        Random random = context.random(getClass());
        int currentYear = LocalDateTime.now().getYear();

        for (LocalUser localUser : LocalUser.values()) {
            String avatar = context.isMinimal() ? null : files.avatar(localUser.label().substring(0, 1), localUser.ordinal());
            User user = save(localUser.email(), localUser.label(), localUser.role(), avatar);
            profile(user, CourseType.CIENCIAS_DA_COMPUTACAO, null, currentYear - 1);
        }

        int extra = context.amount(SeedItem.USERS) - LocalUser.values().length;
        if (extra <= 0) return;

        // Um conjunto de fotos repetidas basta: ninguém compara centenas de avatares
        List<String> avatars = files.inParallel(IntStream.range(0, Math.min(extra, 60)).boxed().toList(), i -> {
            Random initials = new Random(1000L + i);
            return files.avatar("" + FakeData.firstName(initials).charAt(0) + FakeData.lastName(initials).charAt(0), i);
        });

        for (int i = 0; i < extra; i++) {
            String name = FakeData.fullName(random);
            // Alguns garantidos, para sempre haver quem moderar e quem esteja suspenso
            Role role = i % 90 == 0 ? Role.ADMIN : i % 45 == 1 ? Role.EDITOR : Role.STUDENT;
            User user = save(FakeData.slug(name).replace('-', '.') + "." + i + "@exemplo.invalid",
                    name, role, FakeData.chance(random, 70) ? FakeData.pick(random, avatars) : null);
            user.setSuspended(i % 33 == 5);

            int course = random.nextInt(100);
            CourseType type = course < 55 ? CourseType.CIENCIAS_DA_COMPUTACAO
                    : course < 92 ? CourseType.ENGENHARIA_DA_COMPUTACAO : CourseType.OUTRO;
            profile(user, type, type == CourseType.OUTRO ? FakeData.pick(random, OTHER_COURSES) : null,
                    currentYear - random.nextInt(8));
        }
    }

    private User save(String email, String name, Role role, String avatarUrl) {
        User user = new User();
        user.setEmail(email);
        user.setUsername(name);
        user.setRole(role);
        user.setAvatarUrl(avatarUrl);
        return users.save(user);
    }

    private void profile(User user, CourseType course, String otherCourse, int entryYear) {
        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setCourse(course);
        profile.setOtherCourseName(otherCourse);
        profile.setEntryYear(entryYear);
        profiles.save(profile);
    }
}
