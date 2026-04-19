# Moreplex API Endpoints - Quick Reference

## Base Configuration
```
Base URL: https://ott-admin.moreplextv.com/api/moreplex/v1
Production: https://ott-admin.moreplextv.com/api/moreplex/v1
```

## Authentication Headers
```http
Authorization: Bearer {token}
X-XSRF-TOKEN: {csrf_token}
X-Device-Type: mobile
Content-Type: application/json
Accept: application/json
```

---

## 🔐 Authentication

### Login
```http
POST /login?locale={locale}
Body: {
  "email": "user@example.com",
  "password": "password123",
  "locale": "en"
}
Response: {
  "token": "...",
  "user": {...}
}
```

### Register
```http
POST /register?locale={locale}
Body: {
  "name": "John Doe",
  "email": "user@example.com",
  "password": "password123",
  "password_confirmation": "password123",
  "country": "US",
  "locale": "en"
}
```

### Logout
```http
POST /logout?locale={locale}
```

### Verify Email
```http
POST /verify-email?locale={locale}
Body: {
  "email": "user@example.com",
  "token": "verification_token"
}
```

### Forgot Password
```http
POST /forgot-password?locale={locale}
Body: {
  "email": "user@example.com"
}
```

### Reset Password
```http
POST /reset-password?locale={locale}
Body: {
  "email": "user@example.com",
  "token": "reset_token",
  "password": "newpassword123",
  "password_confirmation": "newpassword123"
}
```

---

## 🎬 Movies

### Featured Movies
```http
GET /movies/featured?locale={locale}
```

### Recommended Movies
```http
GET /movies/recommended?locale={locale}
```

### Trending Movies
```http
GET /accounts/{profileId}/movies/trending?locale={locale}
```

### Recent Movies
```http
GET /movies/recent?locale={locale}
```

### Coming Soon
```http
GET /movies/coming-soon?locale={locale}
```

### Most Watched
```http
GET /accounts/{profileId}/movies/most-watched?locale={locale}
```

### All Movies (Paginated)
```http
GET /movies/all?locale={locale}&page={page}
```

### Movie Details
```http
GET /movies/{slug}?locale={locale}
Response: {
  "data": {
    "id": 1,
    "title": "Movie Title",
    "slug": "movie-title",
    "description": "...",
    "type": "movie", // or "series"
    "movie_url": {
      "hls": ["https://..."],
      "dash": ["https://..."]
    },
    "trailer_url": {
      "hls": ["https://..."]
    },
    "cover_image_path": "...",
    "thumbnail_path": "...",
    "genres": [...],
    "categories": [...]
  }
}
```

### Series Seasons & Episodes
```http
GET /movies/{slug}/series?locale={locale}
Response: {
  "data": [
    {
      "id": 1,
      "season_number": 1,
      "episodes": [
        {
          "id": 1,
          "title": "Episode 1",
          "episode_number": 1,
          "movie_url": {...}
        }
      ]
    }
  ]
}
```

### Search Movies
```http
GET /movies/search/{query}?locale={locale}
```

### Movie Likes
```http
GET /movies/{slug}/likes
```

---

## 📂 Categories & Genres

### All Categories
```http
GET /categories?locale={locale}
```

### Movies by Category
```http
GET /category/{slug}/movies?locale={locale}&page={page}&per_page=20
```

### All Genres
```http
GET /genres?locale={locale}
```

### Movies by Genre
```http
GET /genre/{id}/movies?locale={locale}&page={page}
```

---

## 👤 User Profile & Interactions

### My List
```http
GET /accounts/{profileId}/movies/my-list?locale={locale}
```

### Add to List
```http
POST /accounts/{profileId}/movies/{slug}/add-to-list?locale={locale}
```

### Remove from List
```http
POST /accounts/{profileId}/movies/{slug}/remove-from-list?locale={locale}
```

### Like Movie
```http
POST /accounts/{profileId}/movies/{slug}/like?locale={locale}
Body: {
  "locale": "en"
}
```

### Rate Movie
```http
POST /accounts/{profileId}/movies/{slug}/rate?locale={locale}
Body: {
  "rating": 4.5
}
```

### Track Watch Progress
```http
POST /accounts/{profileId}/movies/interact?locale={locale}
Body: {
  "profileId": "123",
  "movieId": 456,
  "currentTime": 1200,
  "duration": 3600,
  "completed": false
}
```

---

## 📺 Live TV & Channels

### All Channels
```http
GET /channels?locale={locale}
```

### Single Channel
```http
GET /channels/{id}?locale={locale}
```

### Channel Categories
```http
GET /channel-categories?locale={locale}
```

---

## 💳 Subscriptions & Payments

### Available Plans
```http
GET /subscriptions?locale={locale}
```

### Current Subscription
```http
GET /user/subscription?locale={locale}
```

### Create Payment
```http
POST /subscriptions/create-payment?locale={locale}
Body: {
  "plan_id": 1,
  "payment_method": "stripe" // or "paypal", "pawapay"
}
```

### Verify Payment
```http
POST /subscriptions/verify-payment?locale={locale}
Body: {
  "payment_id": "...",
  "transaction_id": "..."
}
```

---

## 📥 Downloads (Offline)

### Request Download
```http
POST /movies/{slug}/download
Response: {
  "status": "success",
  "data": {
    "status": "processing",
    "progress": 0
  }
}
```

### Check Download Status
```http
GET /movies/{slug}/download
Response: {
  "status": "success",
  "data": {
    "status": "completed", // or "processing", "failed"
    "progress": 100,
    "download_url": "https://..."
  }
}
```

---

## 🔔 Notifications

### Get Notifications
```http
GET /notifications?locale={locale}
```

### Enable Push Notifications
```http
POST /notifications/enable?locale={locale}
Body: {
  "device_token": "fcm_token",
  "device_type": "android"
}
```

### Disable Push Notifications
```http
POST /notifications/disable?locale={locale}
```

---

## 🖥️ Devices

### List Devices
```http
GET /devices?locale={locale}
```

### Remove Device
```http
DELETE /devices/{id}?locale={locale}
```

### Device Keys
```http
GET /device-keys?locale={locale}
```

---

## 🎨 Banners & Ads

### Homepage Banners
```http
GET /banners?locale={locale}
```

### Ad Banners
```http
GET /ad-banners?locale={locale}
```

---

## 👥 User Management

### Get Current User
```http
GET /user?locale={locale}
```

### Update User
```http
PUT /user?locale={locale}
Body: {
  "name": "John Doe",
  "email": "newemail@example.com",
  "phone": "+1234567890",
  "country": "US"
}
```

### Change Password
```http
POST /change-password?locale={locale}
Body: {
  "current_password": "oldpass",
  "password": "newpass",
  "password_confirmation": "newpass"
}
```

---

## 📞 Contact

### Contact Form
```http
POST /contact?locale={locale}
Body: {
  "name": "John Doe",
  "email": "user@example.com",
  "subject": "Support Request",
  "message": "..."
}
```

---

## 🔄 Common Response Patterns

### Success Response
```json
{
  "status": "success",
  "data": {...},
  "message": "Operation successful"
}
```

### Error Response
```json
{
  "status": "error",
  "message": "Error description",
  "errors": {
    "field": ["Validation error message"]
  }
}
```

### Paginated Response
```json
{
  "data": [...],
  "current_page": 1,
  "last_page": 10,
  "per_page": 20,
  "total": 200
}
```

---

## 🛠️ Retrofit Implementation Example

```kotlin
interface MoreplexApiService {
    
    @POST("login")
    suspend fun login(
        @Query("locale") locale: String,
        @Body request: LoginRequest
    ): Response<AuthResponse>
    
    @GET("movies/featured")
    suspend fun getFeaturedMovies(
        @Query("locale") locale: String
    ): Response<MoviesResponse>
    
    @GET("movies/{slug}")
    suspend fun getMovieDetails(
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<MovieDetailResponse>
    
    @POST("accounts/{profileId}/movies/{slug}/add-to-list")
    suspend fun addToList(
        @Path("profileId") profileId: String,
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<BaseResponse>
}
```

---

**Note**: All endpoints require authentication except:
- `/login`
- `/register`
- `/forgot-password`
- `/reset-password`
- `/verify-email`

**Locale**: Default is `en`, supports multiple languages
**Device Type**: Should always be `mobile` for Android app
