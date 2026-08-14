package com.oa.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.oa.common.exception.BusinessException;
import com.oa.user.entity.Position;
import com.oa.user.mapper.PositionMapper;
import com.oa.user.service.PositionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PositionServiceImpl implements PositionService {

    private final PositionMapper positionMapper;

    @Override
    public List<Position> listPositions(Long companyId) {
        LambdaQueryWrapper<Position> wrapper = new LambdaQueryWrapper<>();
        if (companyId != null) {
            wrapper.and(w -> w.isNull(Position::getCompanyId).or().eq(Position::getCompanyId, companyId));
        }
        wrapper.orderByAsc(Position::getSortOrder);
        return positionMapper.selectList(wrapper);
    }

    @Override
    public void addPosition(Position position) {
        if (position.getCode() == null || position.getCode().isEmpty()) {
            throw new BusinessException("职位编码不能为空");
        }
        positionMapper.insert(position);
        log.info("新增职位: id={}, code={}, name={}", position.getId(), position.getCode(), position.getName());
    }

    @Override
    public void updatePosition(Position position) {
        positionMapper.updateById(position);
        log.info("更新职位: id={}", position.getId());
    }

    @Override
    public void deletePosition(Long id) {
        // 系统内置职位(id 1-4)不可删除
        if (id != null && id <= 4) {
            throw new BusinessException("系统内置职位不可删除");
        }
        positionMapper.deleteById(id);
        log.info("删除职位: id={}", id);
    }
}
