# Dream Mulk Java Service

Standalone Spring Boot microservice for Dream Mulk — handles Feed, Property Search, Impression Tracking, Sitemap, and Version Check.

**Port:** 9090  
**Context path:** `/api/v1`  
**Auth:** API key via `X-API-Key` header (except public endpoints)

---

## Quick Start

### 1. Prerequisites
- Java 17+
- MySQL (Dream Mulk DB already running)
- Redis (install: `sudo apt install redis-server`)

### 2. Configure
Edit `src/main/resources/application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/dream_haven   # your DB name
    username: your_db_user
    password: your_db_password

app:
  internal-api-key: dm-internal-service-key-change-this  # change this!
  base-url: https://dreammulk.com
```

### 3. Run
```bash
./mvnw spring-boot:run
```

### 4. Health check
```
GET http://localhost:9090/api/v1/actuator/health
```

---

## Authentication

All endpoints except `/sitemap/**` and `/version/**` require:
```
X-API-Key: dm-internal-service-key-change-this
```

Laravel calls this service using this key. Flutter calls version/sitemap directly (public).

---

## Endpoints

### Feed
| Method | URL | Description |
|--------|-----|-------------|
| GET | `/feed?page=0&size=20` | Paginated feed, newest first |
| GET | `/feed?postType=question` | Filter by type: general, question, pro_tip, market_update, milestone |
| GET | `/feed/owner/{ownerId}?ownerType=Agent` | Posts by agent or office |
| GET | `/feed/{postId}/comments?page=0` | Comments on a post |
| POST | `/feed/{postId}/comments` | Add a comment |
| POST | `/feed/{postId}/like` | Like a post |
| POST | `/feed/{postId}/unlike` | Unlike a post |
| POST | `/feed/{postId}/view` | Track a view (async) |

**Add comment body:**
```json
{
  "userId": 42,
  "userType": "Agent",
  "body": {
    "en": "Great property!",
    "ar": "عقار رائع!",
    "ku": "خانووی باشە!"
  }
}
```

---

### Property Search
| Method | URL | Description |
|--------|-----|-------------|
| GET | `/properties/search` | Dynamic search with filters |
| GET | `/properties/featured?page=0` | Featured properties |
| GET | `/properties/city/Erbil?page=0` | Properties by city |
| GET | `/properties/map/bbox?minLat=...&maxLat=...&minLng=...&maxLng=...` | Draw-to-search |
| GET | `/properties/{id}` | Single property detail |
| POST | `/properties/{id}/impression` | Track a view |
| GET | `/properties/{id}/stats` | View stats (7d, 30d) |
| GET | `/properties/trending?limit=10` | Top viewed last 30 days |

**Search filters (all optional):**
```
city=Erbil
propertyType=apartment       # house | apartment | land | villa | commercial
listingType=sale             # sale | rent
minPrice=50000
maxPrice=200000
minBedrooms=2
minBathrooms=1
minArea=100
maxArea=500
featured=true
page=0
size=20
sortBy=createdAt             # createdAt | price_asc | price_desc | views
```

**Track impression body:**
```json
{
  "userId": 42,
  "userType": "User",
  "sessionId": "abc123",
  "source": "search"
}
```

---

### Version Check (PUBLIC — no API key)
```
GET /version/check?currentVersion=1.2.0&platform=android
GET /version/check?currentVersion=1.2.0&platform=ios
```

**Response:**
```json
{
  "forceUpdate": false,
  "softUpdate": true,
  "latestVersion": "1.3.0",
  "currentVersion": "1.2.0",
  "platform": "android",
  "updateMessage": {
    "en": "A new version of Dream Mulk is available. Please update.",
    "ar": "إصدار جديد من دريم ملك متاح. يرجى التحديث.",
    "ku": "وەرزێنەکەی نوێی دریم مولک بەردەستە. تکایە نوێبکەوە."
  }
}
```

Update version numbers in `application.yml` — no code changes needed.

---

### Sitemap (PUBLIC — no API key)
```
GET /sitemap        → Full XML sitemap for Google
GET /sitemap/index  → Sitemap index
```

Submit `https://dreammulk.com/api/v1/sitemap` to Google Search Console.

---

## Nginx Config

Add to `/etc/nginx/sites-available/dreammulk.com`:

```nginx
# Proxy Java service endpoints
location /api/v1/sitemap {
    proxy_pass http://localhost:9090/api/v1/sitemap;
    proxy_set_header Host $host;
}

location /api/v1/version {
    proxy_pass http://localhost:9090/api/v1/version;
    proxy_set_header Host $host;
}

# Sitemap shortcut for Google
location = /sitemap.xml {
    proxy_pass http://localhost:9090/api/v1/sitemap;
    proxy_set_header Host $host;
}
```

---

## Laravel Integration

Call this service from your Laravel controllers:

```php
// In config/services.php
'java_service' => [
    'url'     => env('JAVA_SERVICE_URL', 'http://localhost:9090/api/v1'),
    'api_key' => env('JAVA_SERVICE_API_KEY', 'dm-internal-service-key-change-this'),
],

// In a Laravel service class
$response = Http::withHeaders([
    'X-API-Key' => config('services.java_service.api_key'),
])->get(config('services.java_service.url') . '/properties/search', [
    'city' => 'Erbil',
    'page' => 0,
]);

return $response->json();
```

---

## Flutter Integration

Version check (call on app start):
```dart
final response = await dio.get(
  'https://dreammulk.com/api/v1/version/check',
  queryParameters: {
    'currentVersion': '1.2.0',
    'platform': Platform.isAndroid ? 'android' : 'ios',
  },
);

final data = response.data;
if (data['forceUpdate'] == true) {
  // show blocking update dialog
} else if (data['softUpdate'] == true) {
  // show banner
}
```

---

## Redis Cache Keys

| Cache | TTL | Key pattern |
|-------|-----|-------------|
| feed-posts | 2 min | `feed_page_{page}_{size}_{type}` |
| property-search | 5 min | filter hash |
| app-version | 60 min | `{platform}_{version}` |
| sitemap | 6 hours | `main_sitemap` |

---

## Running as a Service (Contabo VPS)

```bash
# Build
./mvnw clean package -DskipTests

# Copy jar
cp target/dreammulk-service-1.0.0.jar /opt/dreammulk/

# Create systemd service
sudo nano /etc/systemd/system/dreammulk-java.service
```

```ini
[Unit]
Description=Dream Mulk Java Service
After=network.target mysql.service redis.service

[Service]
User=www-data
WorkingDirectory=/opt/dreammulk
ExecStart=/usr/bin/java -jar /opt/dreammulk/dreammulk-service-1.0.0.jar
Restart=always
RestartSec=10
StandardOutput=append:/var/log/dreammulk-java.log
StandardError=append:/var/log/dreammulk-java.log

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload
sudo systemctl enable dreammulk-java
sudo systemctl start dreammulk-java
sudo systemctl status dreammulk-java
```
