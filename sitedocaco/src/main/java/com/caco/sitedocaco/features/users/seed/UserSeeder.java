package com.caco.sitedocaco.features.users.seed;

import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.entity.UserProfile;
import com.caco.sitedocaco.features.users.repository.UserProfileRepository;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.shared.config.local.LocalSeeder;
import com.caco.sitedocaco.shared.config.local.LocalUser;
import com.caco.sitedocaco.shared.config.local.SeedOrder;
import com.caco.sitedocaco.shared.entity.CourseType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Profile("local")
@Order(SeedOrder.USERS)
@RequiredArgsConstructor
class UserSeeder implements LocalSeeder {

    private final UserRepository users;
    private final UserProfileRepository profiles;

    @Override
    public void seed() {
        for (LocalUser localUser : LocalUser.values()) {
            User user = new User();
            user.setEmail(localUser.email());
            user.setUsername(localUser.label());
            user.setRole(localUser.role());
            users.save(user);

            UserProfile profile = new UserProfile();
            profile.setUser(user);
            profile.setCourse(CourseType.CIENCIAS_DA_COMPUTACAO);
            profile.setEntryYear(LocalDateTime.now().getYear() - 1);
            profiles.save(profile);
        }
    }
}
