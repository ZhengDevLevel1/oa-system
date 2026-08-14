package com.oa.user.service;

import com.oa.user.entity.ScopeScheme;
import java.util.List;

public interface ScopeSchemeService {
    List<ScopeScheme> listSchemes(Long companyId);
    ScopeScheme getSchemeDetail(Long id);
    void addScheme(ScopeScheme scheme);
    void updateScheme(ScopeScheme scheme);
    void deleteScheme(Long id);
}
