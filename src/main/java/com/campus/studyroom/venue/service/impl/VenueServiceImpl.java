package com.campus.studyroom.venue.service.impl;

import com.campus.studyroom.common.BizException;
import com.campus.studyroom.venue.dto.CalendarVO;
import com.campus.studyroom.venue.dto.VenueQueryDTO;
import com.campus.studyroom.venue.entity.Venue;
import com.campus.studyroom.venue.service.VenueService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VenueServiceImpl implements VenueService {

    @Override
    public List<Venue> list(VenueQueryDTO query) {
        throw new BizException("场地列表逻辑待实现");
    }

    @Override
    public Venue getById(Long id) {
        throw new BizException("场地详情逻辑待实现");
    }

    @Override
    public CalendarVO getCalendar(Long venueId, String date) {
        throw new BizException("可预约日历逻辑待实现");
    }
}
