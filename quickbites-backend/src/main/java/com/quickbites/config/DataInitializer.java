package com.quickbites.config;

import com.quickbites.model.MenuItem;
import com.quickbites.model.Role;
import com.quickbites.model.User;
import com.quickbites.repository.MenuItemRepository;
import com.quickbites.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final MenuItemRepository menuItemRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedMenu();
        seedAdminUser();
    }

    private void seedMenu() {
        if (menuItemRepository.count() > 0) return;

        List<MenuItem> items = List.of(
                MenuItem.builder().name("Cheeseburger").category("Burgers").price(5.99).stock(50).build(),
                MenuItem.builder().name("Chicken Burger").category("Burgers").price(5.99).stock(50).build(),
                MenuItem.builder().name("Water").category("Drinks").price(1.99).stock(100).build(),
                MenuItem.builder().name("Coke").category("Drinks").price(1.99).stock(100).build(),
                MenuItem.builder().name("Juice").category("Drinks").price(1.99).stock(100).build(),
                MenuItem.builder().name("Fries").category("Sides").price(2.99).stock(80).build(),
                MenuItem.builder().name("Onion Rings").category("Sides").price(2.99).stock(80).build(),
                MenuItem.builder().name("Mozzarella Sticks").category("Sides").price(2.99).stock(80).build()
        );

        menuItemRepository.saveAll(items);
        log.info("Menu items seeded.");
    }

    private void seedAdminUser() {
        if (userRepository.existsByEmail("admin@quickbites.com")) return;

        User admin = User.builder()
                .name("Admin")
                .email("admin@quickbites.com")
                .password(passwordEncoder.encode("admin123"))
                .role(Role.ADMIN)
                .build();

        userRepository.save(admin);
        log.info("Default admin user created: admin@quickbites.com / admin123");
    }
}
