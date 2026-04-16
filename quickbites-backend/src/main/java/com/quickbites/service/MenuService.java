package com.quickbites.service;

import com.quickbites.model.MenuItem;
import com.quickbites.repository.MenuItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MenuService {

    private final MenuItemRepository menuItemRepository;

    @Cacheable("menu")
    public List<MenuItem> getAllItems() {
        return menuItemRepository.findAll();
    }

    @Cacheable(value = "menu-category", key = "#category")
    public List<MenuItem> getByCategory(String category) {
        return menuItemRepository.findByCategory(category);
    }

    public MenuItem getById(Long id) {
        return menuItemRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Menu item not found: " + id));
    }
}
