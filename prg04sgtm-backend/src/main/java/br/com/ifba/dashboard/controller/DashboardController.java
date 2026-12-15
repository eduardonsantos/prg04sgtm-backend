package br.com.ifba.dashboard.controller;

import br.com.ifba.dashboard.dto.DashboardResumoDto;
import br.com.ifba.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints do painel administrativo.
 */
@RestController
@RequestMapping(path = "/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL')")
    @GetMapping(path = "/resumo", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<DashboardResumoDto> resumo() {
        return ResponseEntity.status(HttpStatus.OK).body(dashboardService.resumo());
    }
}
