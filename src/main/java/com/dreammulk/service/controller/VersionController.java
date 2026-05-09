package com.dreammulk.service.controller;

import com.dreammulk.service.service.VersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Version Check Controller — PUBLIC (no API key needed)
 *
 * GET /api/v1/version/check?currentVersion=1.2.0&platform=android
 * GET /api/v1/version/check?currentVersion=1.2.0&platform=ios
 *
 * Response:
 * {
 *   "forceUpdate": false,
 *   "softUpdate": true,
 *   "latestVersion": "1.3.0",
 *   "updateMessage": {"en": "...", "ar": "...", "ku": "..."}
 * }
 */
@RestController
@RequestMapping("/version")
@RequiredArgsConstructor
public class VersionController {

    private final VersionService versionService;

    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> checkVersion(
            @RequestParam String currentVersion,
            @RequestParam String platform) {
        return ResponseEntity.ok(versionService.checkVersion(currentVersion, platform));
    }
}
