package com.rupeeroot.service;

import com.rupeeroot.dto.split.SplitOverviewDto;
import com.rupeeroot.dto.split.SplitRequest;
import com.rupeeroot.dto.split.SplitResponse;
import com.rupeeroot.dto.split.SplitSettleRequest;

public interface SplitService {
    SplitOverviewDto list(Long userId);
    SplitResponse create(Long userId, SplitRequest request);
    SplitResponse settle(Long userId, Long id, SplitSettleRequest request);
    void delete(Long userId, Long id);
}
