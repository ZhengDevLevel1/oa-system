package com.oa.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oa.common.exception.BusinessException;
import com.oa.user.entity.ScopeScheme;
import com.oa.user.entity.ScopeSchemeItem;
import com.oa.user.mapper.ScopeSchemeItemMapper;
import com.oa.user.mapper.ScopeSchemeMapper;
import com.oa.user.service.ScopeSchemeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScopeSchemeServiceImpl implements ScopeSchemeService {

    private final ScopeSchemeMapper scopeSchemeMapper;
    private final ScopeSchemeItemMapper scopeSchemeItemMapper;

    @Override
    public List<ScopeScheme> listSchemes(Long companyId) {
        LambdaQueryWrapper<ScopeScheme> wrapper = new LambdaQueryWrapper<>();
        if (companyId != null) {
            wrapper.and(w -> w.isNull(ScopeScheme::getCompanyId).or().eq(ScopeScheme::getCompanyId, companyId));
        }
        wrapper.orderByDesc(ScopeScheme::getCreateTime);
        List<ScopeScheme> schemes = scopeSchemeMapper.selectList(wrapper);
        for (ScopeScheme s : schemes) {
            List<ScopeSchemeItem> items = scopeSchemeItemMapper.selectList(
                    new LambdaQueryWrapper<ScopeSchemeItem>().eq(ScopeSchemeItem::getSchemeId, s.getId()));
            s.setItems(items);
        }
        return schemes;
    }

    @Override
    public ScopeScheme getSchemeDetail(Long id) {
        ScopeScheme scheme = scopeSchemeMapper.selectById(id);
        if (scheme == null) throw new BusinessException("方案不存在");
        List<ScopeSchemeItem> items = scopeSchemeItemMapper.selectList(
                new LambdaQueryWrapper<ScopeSchemeItem>().eq(ScopeSchemeItem::getSchemeId, id));
        scheme.setItems(items);
        return scheme;
    }

    @Override
    @Transactional
    public void addScheme(ScopeScheme scheme) {
        if (scheme.getName() == null || scheme.getName().isEmpty()) {
            throw new BusinessException("方案名称不能为空");
        }
        scopeSchemeMapper.insert(scheme);
        saveItems(scheme);
        log.info("新增数据范围方案: id={}, name={}", scheme.getId(), scheme.getName());
    }

    @Override
    @Transactional
    public void updateScheme(ScopeScheme scheme) {
        scopeSchemeMapper.updateById(scheme);
        scopeSchemeItemMapper.delete(
                new LambdaQueryWrapper<ScopeSchemeItem>().eq(ScopeSchemeItem::getSchemeId, scheme.getId()));
        saveItems(scheme);
        log.info("更新数据范围方案: id={}", scheme.getId());
    }

    @Override
    @Transactional
    public void deleteScheme(Long id) {
        scopeSchemeItemMapper.delete(
                new LambdaQueryWrapper<ScopeSchemeItem>().eq(ScopeSchemeItem::getSchemeId, id));
        scopeSchemeMapper.deleteById(id);
        log.info("删除数据范围方案: id={}", id);
    }

    private void saveItems(ScopeScheme scheme) {
        if (scheme.getItems() != null) {
            for (ScopeSchemeItem item : scheme.getItems()) {
                item.setSchemeId(scheme.getId());
                scopeSchemeItemMapper.insert(item);
            }
        }
    }
}
