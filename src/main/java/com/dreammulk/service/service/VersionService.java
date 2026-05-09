package com.dreammulk.service.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class VersionService {

    // Android version config from application.yml
    @Value("${app.version.android.latest}")
    private String androidLatest;

    @Value("${app.version.android.min-supported}")
    private String androidMinSupported;

    @Value("${app.version.android.force-update}")
    private boolean androidForceUpdate;

    // iOS version config
    @Value("${app.version.ios.latest}")
    private String iosLatest;

    @Value("${app.version.ios.min-supported}")
    private String iosMinSupported;

    @Value("${app.version.ios.force-update}")
    private boolean iosForceUpdate;

    /**
     * Check if the app needs an update.
     *
     * Logic:
     * - forceUpdate = true → user MUST update, show blocking dialog
     * - softUpdate  = true → user CAN skip, show banner
     * - neither     = app is up to date
     *
     * Version comparison is done numerically: "1.2.3" → [1, 2, 3]
     */
    @Cacheable(value = "app-version", key = "#platform + '_' + #currentVersion")
    public Map<String, Object> checkVersion(String currentVersion, String platform) {
        boolean isAndroid = "android".equalsIgnoreCase(platform);

        String latestVersion  = isAndroid ? androidLatest       : iosLatest;
        String minSupported   = isAndroid ? androidMinSupported  : iosMinSupported;
        boolean configForce   = isAndroid ? androidForceUpdate   : iosForceUpdate;

        boolean belowMin     = compareVersions(currentVersion, minSupported) < 0;
        boolean belowLatest  = compareVersions(currentVersion, latestVersion) < 0;

        boolean forceUpdate = configForce || belowMin;
        boolean softUpdate  = !forceUpdate && belowLatest;

        Map<String, String> updateMessage = new LinkedHashMap<>();
        updateMessage.put("en", "A new version of Dream Mulk is available. Please update.");
        updateMessage.put("ar", "إصدار جديد من دريم ملك متاح. يرجى التحديث.");
        updateMessage.put("ku", "وەرزێنەکەی نوێی دریم مولک بەردەستە. تکایە نوێبکەوە.");

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("forceUpdate", Optional.of(forceUpdate));
        response.put("softUpdate", Optional.of(softUpdate));
        response.put("latestVersion", latestVersion);
        response.put("currentVersion", currentVersion);
        response.put("platform", platform);

        if (forceUpdate || softUpdate) {
            response.put("updateMessage", updateMessage);
        }

        return response;
    }

    /**
     * Compare semantic versions.
     * Returns: negative if v1 < v2, 0 if equal, positive if v1 > v2
     * Example: compareVersions("1.2.0", "1.3.0") → -1
     */
    private int compareVersions(String v1, String v2) {
        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");

        int length = Math.max(parts1.length, parts2.length);

        for (int i = 0; i < length; i++) {
            int p1 = i < parts1.length ? parseVersionPart(parts1[i]) : 0;
            int p2 = i < parts2.length ? parseVersionPart(parts2[i]) : 0;

            if (p1 != p2) return Integer.compare(p1, p2);
        }
        return 0;
    }

    private int parseVersionPart(String part) {
        try {
            return Integer.parseInt(part.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
