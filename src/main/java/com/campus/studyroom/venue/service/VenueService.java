package com.campus.studyroom.venue.service;

import com.campus.studyroom.venue.dto.CalendarVO;
import com.campus.studyroom.venue.dto.VenueQueryDTO;
import com.campus.studyroom.venue.entity.Venue;

import java.util.List;

public interface VenueService {

    List<Venue> list(VenueQueryDTO query);

    Venue getById(Long id);

    CalendarVO getCalendar(Long venueId, String date);
}
