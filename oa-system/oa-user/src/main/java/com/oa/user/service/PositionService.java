package com.oa.user.service;

import com.oa.user.entity.Position;
import java.util.List;

public interface PositionService {
    List<Position> listPositions(Long companyId);
    void addPosition(Position position);
    void updatePosition(Position position);
    void deletePosition(Long id);
}
