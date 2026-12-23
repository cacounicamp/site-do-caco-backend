package com.caco.sitedocaco.features.home.controller.publicapi;

import com.caco.sitedocaco.features.home.dto.response.BannerDTO;
import com.caco.sitedocaco.features.home.dto.response.DashboardDTO;
import com.caco.sitedocaco.features.bulletins.dto.response.BulletinSummaryDTO;
import com.caco.sitedocaco.features.home.dto.response.WarningDTO;
import com.caco.sitedocaco.features.bulletins.service.BulletinService;
import com.caco.sitedocaco.shared.security.ratelimit.RateLimit;
import com.caco.sitedocaco.features.home.service.BannerService;
import com.caco.sitedocaco.features.home.service.WarningService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/public/home")
@RequiredArgsConstructor
// Por IP para quem não fez login: a rede da Unicamp inteira pode aparecer como um IP só.
@RateLimit(capacity = 300, refillTokens = 300)
public class HomeController {

    private final BannerService bannerService;
    private final WarningService warningService;
    private final BulletinService bulletinService;

    @GetMapping
    public ResponseEntity<DashboardDTO> getHomeDashboard() {
        // 1. Busca banners ativos (ordenados por prioridade)
        List<BannerDTO> banners = bannerService.getActiveBanners();

        // 2. Busca avisos urgentes (que não expiraram)
        List<WarningDTO> warnings = warningService.getActiveWarnings();

        // 3. Busca apenas os 3 últimos informes para a capa
        List<BulletinSummaryDTO> latestBulletins = bulletinService.getLatestBulletins(3);

        // 4. Monta o objeto de resposta agregado
        DashboardDTO dashboard = new DashboardDTO(
                banners,
                warnings,
                latestBulletins
        );

        return ResponseEntity.ok(dashboard);
    }
}
