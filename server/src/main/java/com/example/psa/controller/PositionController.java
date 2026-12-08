package com.example.psa.controller;

import com.example.psa.dto.request.CreatePositionRequest;
import com.example.psa.dto.response.position.PositionOption;
import com.example.psa.dto.response.position.PositionRow;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.PositionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/positions")
@RequiredArgsConstructor
public class PositionController {
    private final PositionService positionService;

    // options for the position picker (Add Employee form)
    @GetMapping
    public List<PositionOption> getPositions() {
        return positionService.listPositions();
    }

    // Settings > Positions, with usage counts
    @GetMapping("/masterlist")
    public List<PositionRow> getMasterlist() {
        return positionService.masterlist();
    }

    // "+ Add position"; returns the existing one if the name is taken
    @PostMapping
    public PositionOption createPosition(@Valid @RequestBody CreatePositionRequest request,
                                         @AuthenticationPrincipal TokenClaims claims) {
        return positionService.createPosition(claims.userId(), request.name());
    }

    @PutMapping("/{id}")
    public PositionRow renamePosition(@PathVariable UUID id,
                                      @Valid @RequestBody CreatePositionRequest request,
                                      @AuthenticationPrincipal TokenClaims claims) {
        return positionService.rename(claims.userId(), id, request.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePosition(@PathVariable UUID id, @AuthenticationPrincipal TokenClaims claims) {
        positionService.delete(claims.userId(), id);
    }
}
