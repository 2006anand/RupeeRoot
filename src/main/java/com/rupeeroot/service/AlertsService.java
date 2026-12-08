package com.rupeeroot.service;

import com.rupeeroot.dto.analytics.AlertItemDto;

import java.util.List;

public interface AlertsService {
    List<AlertItemDto> listAlerts(Long userId);
}
