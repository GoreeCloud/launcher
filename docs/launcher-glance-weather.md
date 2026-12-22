# Launcher Glance weather — automatic provider candidate

Owner feedback, December 20, 2026 CST. The previous manually configured server and coordinates are superseded. Default display remains visible without network access.

## Consent and provider

The fixed HTTPS endpoint is https://api.open-meteo.com/v1/forecast. The service is free for non-commercial use subject to provider limits; data is CC BY 4.0, and the widget credits Open-Meteo.com. The settings link opens the provider only on explicit action. See https://open-meteo.com/en/docs and https://open-meteo.com/en/pricing. No API key, manual coordinates or server configuration is required. The previous manual-provider settings do not authorize this new endpoint; enabling automatic weather establishes new explicit consent, then requests Android ACCESS_COARSE_LOCATION only. Legacy origin and coordinate values are removed when the settings are saved or disabled. No background or fine location permissions, fallback provider, IP geolocation or persistent location records. Android network/fused providers may be unavailable on devices without a network location service; show unavailable rather than guess.

## Data and reliability

Only while the standard primary Home is visible and resumed: obtain an approximate location through platform/AndroidX APIs, reuse a last-known location up to 30 minutes old, otherwise request a new one and finally accept one up to 12 hours old; bound the request, round coordinates to 0.1 degrees before network access, and use the existing bounded TLS transport. Normal network metadata is visible to the provider. No redirects, 32 KiB response ceiling, validated units/codes/time, 20-second transport deadline, cancellation with best-effort disconnect. One request worker, no queue. Refresh interval 15 minutes; retain the last successful reading for the same approximate location in activity memory for up to one hour, labeling cached data after the refresh interval. A canceled or failed request keeps the cache and may be retried after 60 seconds instead of holding the full refresh interval. While the current approximate location is unresolved, only that bounded in-memory reading is shown, labeled cached; without one, show unavailable. Clear on explicit disable/revocation or configuration change; do not persist forecast or coordinates. Portable backups exclude weather keys. An already transmitted request cannot be recalled.

## Release permission policy

The release APK gate admits and requires ACCESS_COARSE_LOCATION for the automatic weather feature. Precise/background location, location foreground services and every other undeclared permission remain rejected. The Android runtime permission and provider consent are separate requirements; the packaging gate is not evidence of runtime consent.

## Qualification

Unit fixtures must verify fixed origin, coarse quantization, consent and legacy migration denial, cache expiration, cancellation, malformed responses, and backup exclusion. Synthetic motion verifies fresh display, no manual fields, and cancel without writes. Live permission grant/denial, physical location acquisition, actual provider data, attribution readability and device acceptance require further qualification. No production release claim.
