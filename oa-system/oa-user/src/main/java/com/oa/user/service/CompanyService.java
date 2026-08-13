package com.oa.user.service;

import com.oa.user.entity.Company;
import java.util.List;

public interface CompanyService {
    List<Company> listCompanies();
    void addCompany(Company company);
    void updateCompany(Company company);
    void deleteCompany(Long id);
}
