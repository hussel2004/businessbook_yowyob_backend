package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.AgencySearchResponse;
import com.businessbook.backend.adapter.in.web.support.AgencyMapSearch;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;

/**
 * Controller for searching agencies (branches) for map display.
 */
@RestController
@RequestMapping("/api/agencies")
@RequiredArgsConstructor
@Tag(name = "Agency Search", description = "Search agencies for map display")
public class AgencySearchController {

    private final AgencyMapSearch agencyMapSearch;

    @GetMapping("/search")
    @Operation(summary = "Search agencies", description = "Same matching as the organization search; around a point, nearest first")
    public Flux<AgencySearchResponse> searchAgencies(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) BigDecimal lat,
            @RequestParam(required = false) BigDecimal lon,
            @RequestParam(required = false, defaultValue = "10.0") Double radius,
            @RequestParam(required = false) Boolean verified,
            @RequestParam(required = false) Boolean online,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return agencyMapSearch.chercher(new AgencyMapSearch.Critere(q, category, city, lat, lon, radius, verified, online,
                Math.max(page, 0), Math.min(Math.max(size, 1), 200)));
    }
}
