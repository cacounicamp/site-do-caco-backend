package com.caco.sitedocaco.features.home.dto.response;

import com.caco.sitedocaco.features.bulletins.dto.response.BulletinSummaryDTO;

import java.util.List;

public record DashboardDTO(
        List<BannerDTO> banners,
        List<WarningDTO> warnings,
        List<BulletinSummaryDTO> latestBulletins
) {}
