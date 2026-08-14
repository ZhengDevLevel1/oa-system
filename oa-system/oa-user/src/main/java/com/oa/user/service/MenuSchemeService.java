package com.oa.user.service;

import com.oa.user.entity.MenuScheme;
import java.util.List;

public interface MenuSchemeService {
    List<MenuScheme> listSchemes(Long companyId);
    MenuScheme getSchemeDetail(Long id);
    void addScheme(MenuScheme scheme);
    void updateScheme(MenuScheme scheme);
    void deleteScheme(Long id);
}
