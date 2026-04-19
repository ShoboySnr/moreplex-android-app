# MoreplexPlus Native Android App - Complete Rebuild Plan

## 📋 Executive Summary

Transform MoreplexPlus from a WebView wrapper into a **fully native Android application** using Jetpack Compose, following the exact architecture and design of the moreplex-frontend (Next.js) web application.

---

## 🎯 Project Overview

### Current State
- **Type**: WebView wrapper loading moreplex.com
- **Technology**: Single WebView with pull-to-refresh
- **Limitations**: No native features, poor performance, limited offline support

### Target State
- **Type**: Fully native Android application
- **Technology**: Kotlin + Jetpack Compose + MVVM Architecture
- **Features**: Native UI, offline support, better performance, device integration

---

## 🏗️ Technical Architecture

### Frontend Architecture (Reference: moreplex-frontend)
```
Next.js 14.2.5 (App Router)
├── React 18
├── TypeScript
├── Tailwind CSS
├── SWR (Data Fetching)
└── Axios (HTTP Client)
```

### Android Architecture (Target)
```
Kotlin + Jetpack Compose
├── MVVM Pattern
├── Retrofit (HTTP Client)
├── Room (Local Database)
├── Hilt (Dependency Injection)
├── Coil (Image Loading)
├── ExoPlayer (Video Streaming)
└── Coroutines + Flow (Async)
```

---

## 🌐 API Integration

### Base Configuration
```
Base URL: https://ott-admin.moreplextv.com/api/moreplex/v1
CloudFront CDN: https://dddb03ejvo98e.cloudfront.net
AWS CDN: https://d3bdxi8qd6jxuk.cloudfront.net
```

### Authentication
- **Token Storage**: Cookies (token, XSRF-TOKEN)
- **Headers**: 
  - `Authorization: Bearer {token}`
  - `X-XSRF-TOKEN: {csrf_token}`
  - `X-Device-Type: mobile`
  - `Content-Type: application/json`

### Core API Endpoints

#### Authentication & User Management
```
POST   /login                          - User login
POST   /register                       - User registration
POST   /logout                         - User logout
POST   /verify-email                   - Email verification
POST   /forgot-password                - Password reset request
POST   /reset-password                 - Password reset
GET    /user                           - Get current user
```

#### Movies & Content
```
GET    /movies/featured                - Featured movies
GET    /movies/recommended             - Recommended movies
GET    /movies/trending                - Trending movies
GET    /movies/recent                  - Recently added movies
GET    /movies/coming-soon             - Coming soon movies
GET    /movies/most-watched            - Most watched movies
GET    /movies/all?page={page}         - All movies (paginated)
GET    /movies/{slug}                  - Movie details
GET    /movies/{slug}/series           - Series seasons
GET    /movies/search/{query}          - Search movies
POST   /movies/{slug}/download         - Request download
GET    /movies/{slug}/download         - Check download status
GET    /movies/{slug}/likes            - Get movie likes
```

#### Categories & Genres
```
GET    /categories                     - All categories
GET    /category/{slug}/movies         - Movies by category
GET    /genres                         - All genres
GET    /genre/{id}/movies?page={page}  - Movies by genre
```

#### User Profiles & Interactions
```
GET    /accounts/{profileId}/movies/my-list           - User's movie list
POST   /accounts/{profileId}/movies/{slug}/add-to-list - Add to list
POST   /accounts/{profileId}/movies/{slug}/remove-from-list - Remove from list
POST   /accounts/{profileId}/movies/{slug}/like       - Like movie
POST   /accounts/{profileId}/movies/{slug}/rate       - Rate movie
POST   /accounts/{profileId}/movies/interact          - Track watch progress
GET    /accounts/{profileId}/movies/trending          - Profile trending
GET    /accounts/{profileId}/movies/most-watched      - Profile most watched
```

#### Live TV & Channels
```
GET    /channels                       - All channels
GET    /channels/{id}                  - Single channel
GET    /channel-categories             - Channel categories
```

#### Subscriptions & Payments
```
GET    /subscriptions                  - Available plans
POST   /subscriptions/create-payment   - Create payment
POST   /subscriptions/verify-payment   - Verify payment
GET    /user/subscription              - Current subscription
```

#### Additional Features
```
GET    /banners                        - Homepage banners
GET    /ad-banners                     - Advertisement banners
GET    /notifications                  - User notifications
POST   /contact                        - Contact form
GET    /devices                        - User devices
GET    /device-keys                    - Device keys
```

---

## 📱 Screen-by-Screen Breakdown

### Phase 1: Core Authentication & Navigation (Week 1-2)

#### 1.1 Splash Screen ✅ (Already exists)
- **Current**: 2-second delay → MainActivity
- **Update**: Add version check, initialize app dependencies

#### 1.2 Onboarding/Landing Page (Unauthenticated)
- **Reference**: `components/templates/LandingPage`
- **Components**:
  - Hero banner with featured content
  - Browse categories preview
  - Subscription plans teaser
  - Login/Register CTAs
- **API**: 
  - `GET /banners`
  - `GET /movies/featured`

#### 1.3 Login Screen
- **Reference**: `components/templates/LoginPage`
- **Fields**: Email, Password
- **Features**: 
  - Remember me
  - Forgot password link
  - Social login (if applicable)
- **API**: `POST /login`
- **Navigation**: → Home (authenticated) or Register

#### 1.4 Register Screen
- **Reference**: `components/templates/RegiserPage`
- **Fields**: Name, Email, Password, Confirm Password, Country
- **API**: `POST /register`
- **Navigation**: → Email Verification

#### 1.5 Email Verification
- **Reference**: `components/templates/VerifyEmail`
- **API**: `POST /verify-email`
- **Navigation**: → Profile Selection

#### 1.6 Forgot/Reset Password
- **Reference**: `components/templates/ForgotPasswordPage`, `ResetPasswordPage`
- **API**: 
  - `POST /forgot-password`
  - `POST /reset-password`

---

### Phase 2: Profile Management (Week 2-3)

#### 2.1 Profile Selection
- **Reference**: `components/templates/BrowseProfilesPage`
- **Features**:
  - Display all profiles
  - Create new profile
  - Edit profile
  - Delete profile
- **API**: 
  - `GET /profiles`
  - `POST /profiles`
  - `PUT /profiles/{id}`
  - `DELETE /profiles/{id}`

#### 2.2 Create/Edit Profile
- **Reference**: `components/templates/EditProfilePage`
- **Fields**: Name, Avatar, Age restriction
- **API**: `POST /profiles` or `PUT /profiles/{id}`

---

### Phase 3: Main App Navigation (Week 3-4)

#### 3.1 Bottom Navigation Bar
- **Tabs**:
  1. **Home** 🏠
  2. **Browse** 🔍
  3. **Live TV** 📺
  4. **My List** ❤️
  5. **Profile** 👤

#### 3.2 Home Screen (Authenticated Landing)
- **Reference**: `components/templates/AuthLanding`
- **Sections**:
  - Featured/Hero banner (auto-play trailer)
  - Continue Watching
  - Trending Now
  - Recommended for You
  - Recently Added
  - Coming Soon
  - Categories (horizontal scrolls)
- **APIs**:
  - `GET /movies/featured`
  - `GET /accounts/{profileId}/movies/trending`
  - `GET /movies/recommended`
  - `GET /movies/recent`
  - `GET /movies/coming-soon`
  - `GET /categories`

---

### Phase 4: Browse & Discovery (Week 4-5)

#### 4.1 Browse/All Movies Screen
- **Reference**: `components/templates/AllMoviesPage`
- **Features**:
  - Grid layout
  - Infinite scroll/pagination
  - Filter by type (Movies/Series)
  - Sort options
- **API**: `GET /movies/all?page={page}`

#### 4.2 Search Screen
- **Reference**: `components/templates/SearchPage`
- **Features**:
  - Search bar
  - Search suggestions
  - Recent searches
  - Results grid
- **API**: `GET /movies/search/{query}`

#### 4.3 Categories Screen
- **Reference**: `components/templates/CategoryPage`
- **Features**:
  - List of all categories
  - Movies per category
- **API**: 
  - `GET /categories`
  - `GET /category/{slug}/movies`

#### 4.4 Genre Screen
- **Reference**: `components/templates/GenrePage`
- **Features**:
  - List of all genres
  - Movies per genre
- **API**: 
  - `GET /genres`
  - `GET /genre/{id}/movies?page={page}`

---

### Phase 5: Movie Details & Playback (Week 5-7)

#### 5.1 Movie Detail Screen
- **Reference**: `components/templates/MovieDetailPage`
- **Sections**:
  - Hero image/trailer
  - Title, year, rating, duration
  - Play button
  - Add to List button
  - Like/Rate buttons
  - Synopsis
  - Cast & Crew
  - Related movies
  - Episodes (for series)
- **APIs**:
  - `GET /movies/{slug}`
  - `GET /movies/{slug}/series` (if series)
  - `GET /movies/{slug}/likes`
  - `POST /accounts/{profileId}/movies/{slug}/add-to-list`
  - `POST /accounts/{profileId}/movies/{slug}/like`
  - `POST /accounts/{profileId}/movies/{slug}/rate`

#### 5.2 Video Player Screen
- **Reference**: `components/templates/VideoPlayer`
- **Features**:
  - ExoPlayer integration
  - HLS/DASH streaming
  - DRM support (Widevine)
  - Playback controls
  - Quality selector
  - Subtitles/Audio tracks
  - Picture-in-Picture
  - Continue watching tracking
- **Technology**:
  - ExoPlayer
  - Widevine DRM
  - CloudFront CDN
- **API**: 
  - `POST /accounts/{profileId}/movies/interact` (track progress)

#### 5.3 Series Episodes Screen
- **Features**:
  - Season selector
  - Episode list
  - Episode thumbnails
  - Play episode
- **API**: 
  - `GET /movies/{slug}/series`
  - Episodes data from series response

---

### Phase 6: Live TV (Week 7-8)

#### 6.1 Live TV Screen
- **Reference**: `components/templates/LiveTVPage`
- **Features**:
  - Channel grid
  - Channel categories
  - EPG (Electronic Program Guide)
  - Live streaming
- **API**: 
  - `GET /channels`
  - `GET /channel-categories`
  - `GET /channels/{id}`

---

### Phase 7: User Features (Week 8-9)

#### 7.1 My List Screen
- **Reference**: `components/templates/MyListPage`
- **Features**:
  - User's saved movies
  - Remove from list
  - Grid layout
- **API**: `GET /accounts/{profileId}/movies/my-list`

#### 7.2 Continue Watching
- **Features**:
  - Resume playback
  - Progress indicator
  - Remove from continue watching
- **API**: Tracked via watch progress

#### 7.3 Downloads Screen (Offline)
- **Reference**: `components/templates/DownloadsPage`
- **Features**:
  - Downloaded movies
  - Download progress
  - Manage downloads
- **API**: 
  - `POST /movies/{slug}/download`
  - `GET /movies/{slug}/download`
- **Storage**: Local Room database

---

### Phase 8: Account Settings (Week 9-10)

#### 8.1 Profile/Account Screen
- **Reference**: `components/templates/ProfileInformation`
- **Sections**:
  - Personal Information
  - Subscription Details
  - Devices
  - Security
  - Notifications
  - Downloads
  - Help & Support

#### 8.2 Personal Information
- **Reference**: `components/templates/PersonalInformation`
- **Fields**: Name, Email, Phone, Country
- **API**: 
  - `GET /user`
  - `PUT /user`

#### 8.3 Subscription Management
- **Reference**: `components/templates/Subscriptions`
- **Features**:
  - Current plan
  - Upgrade/Downgrade
  - Payment history
  - Cancel subscription
- **API**: 
  - `GET /user/subscription`
  - `GET /subscriptions`

#### 8.4 Select Plan Screen
- **Reference**: `components/templates/SelectPlanPage`
- **Features**:
  - Plan comparison
  - Payment integration (Stripe, PayPal, PawaPay)
- **API**: 
  - `GET /subscriptions`
  - `POST /subscriptions/create-payment`
  - `POST /subscriptions/verify-payment`

#### 8.5 Devices Management
- **Reference**: `components/templates/DevicesPage`
- **Features**:
  - List active devices
  - Remove device
  - Device limit warning
- **API**: 
  - `GET /devices`
  - `DELETE /devices/{id}`

#### 8.6 Security Settings
- **Reference**: `components/templates/SecurityPage`
- **Features**:
  - Change password
  - Two-factor authentication
  - Device keys
- **API**: 
  - `POST /change-password`
  - `GET /device-keys`

#### 8.7 Notifications Settings
- **Reference**: `components/templates/NotificationPage`
- **Features**:
  - Email notifications
  - Push notifications
  - Notification preferences
- **API**: 
  - `GET /notifications`
  - `POST /notifications/enable`
  - `POST /notifications/disable`

---

### Phase 9: Additional Screens (Week 10-11)

#### 9.1 Notifications List
- **Reference**: `components/templates/NotificationsListPage`
- **Features**:
  - List all notifications
  - Mark as read
  - Delete notification
- **API**: `GET /notifications`

#### 9.2 About Us
- **Reference**: `components/templates/AboutUsPage`
- **Content**: Static page

#### 9.3 Contact Us
- **Reference**: `components/templates/ContactPage`
- **Features**: Contact form
- **API**: `POST /contact`

#### 9.4 Legal Pages
- **Reference**: 
  - `PrivacyPolicyPage`
  - `TermsAndConditionsPage`
  - `CookiePolicyPage`
  - `LegalDisclaimerPage`
- **Content**: Static pages

---

## 🛠️ Technology Stack

### Core Technologies
```kotlin
// UI Framework
Jetpack Compose 1.5+
Material Design 3

// Architecture
MVVM Pattern
Clean Architecture
Repository Pattern

// Dependency Injection
Hilt / Dagger

// Networking
Retrofit 2.9+
OkHttp 4.x
Gson / Moshi

// Async Programming
Kotlin Coroutines
Kotlin Flow
StateFlow / SharedFlow

// Local Storage
Room Database
DataStore (Preferences)
SharedPreferences (legacy support)

// Image Loading
Coil Compose

// Video Playback
ExoPlayer 2.19+
Widevine DRM

// Navigation
Jetpack Navigation Compose

// State Management
ViewModel
LiveData / StateFlow

// Additional Libraries
SWR-like caching (custom or library)
Paging 3 (pagination)
WorkManager (background tasks)
```

---

## 📦 Project Structure

```
app/
├── data/
│   ├── local/
│   │   ├── dao/
│   │   ├── database/
│   │   └── entities/
│   ├── remote/
│   │   ├── api/
│   │   ├── dto/
│   │   └── interceptors/
│   └── repository/
├── domain/
│   ├── model/
│   ├── repository/
│   └── usecase/
├── presentation/
│   ├── auth/
│   │   ├── login/
│   │   ├── register/
│   │   └── forgot_password/
│   ├── home/
│   ├── browse/
│   ├── movie_detail/
│   ├── player/
│   ├── profile/
│   ├── settings/
│   └── common/
│       ├── components/
│       └── theme/
├── di/
│   ├── AppModule.kt
│   ├── NetworkModule.kt
│   └── DatabaseModule.kt
└── utils/
    ├── Constants.kt
    ├── Extensions.kt
    └── NetworkUtils.kt
```

---

## 🎨 UI/UX Guidelines

### Design System
- **Colors**: Match moreplex-frontend theme (black background, accent colors)
- **Typography**: Use Material Design 3 typography
- **Spacing**: 8dp grid system
- **Components**: Reusable Composables matching web components

### Key UI Components to Build
1. **MovieCard** - Horizontal/Vertical movie cards
2. **HeroSection** - Featured content banner
3. **CategoryRow** - Horizontal scrolling movie rows
4. **VideoPlayer** - Custom ExoPlayer UI
5. **BottomNavigation** - Main navigation bar
6. **SearchBar** - Search input with suggestions
7. **ProfileAvatar** - User profile display
8. **LoadingStates** - Shimmer effects, spinners
9. **ErrorStates** - Error messages, retry buttons
10. **EmptyStates** - No content placeholders

---

## 🔐 Security & Authentication

### Token Management
```kotlin
// Store tokens securely
- Use EncryptedSharedPreferences for tokens
- Implement token refresh mechanism
- Handle token expiration
- Secure cookie storage equivalent
```

### DRM Implementation
```kotlin
// Widevine DRM for protected content
- ExoPlayer DRM configuration
- License server integration
- Offline license support
```

---

## 📊 Data Flow Architecture

```
UI Layer (Compose)
    ↓
ViewModel (StateFlow)
    ↓
UseCase (Business Logic)
    ↓
Repository (Data Source Abstraction)
    ↓
┌─────────────┬─────────────┐
│             │             │
Remote API    Local DB    Cache
(Retrofit)    (Room)      (Memory)
```

---

## 🚀 Development Phases & Timeline

### Phase 1: Foundation (Week 1-2)
- [ ] Project setup with Jetpack Compose
- [ ] Dependency injection (Hilt)
- [ ] Network layer (Retrofit + OkHttp)
- [ ] Base architecture (MVVM)
- [ ] Authentication flow
- [ ] Splash screen enhancement

### Phase 2: Core Features (Week 3-5)
- [ ] Home screen with content sections
- [ ] Movie detail screen
- [ ] Browse/All movies
- [ ] Search functionality
- [ ] Categories & Genres

### Phase 3: Playback (Week 5-7)
- [ ] ExoPlayer integration
- [ ] HLS/DASH streaming
- [ ] DRM implementation
- [ ] Player controls
- [ ] Continue watching tracking

### Phase 4: User Features (Week 7-9)
- [ ] Profile management
- [ ] My List
- [ ] Downloads (offline)
- [ ] Live TV
- [ ] Notifications

### Phase 5: Account & Settings (Week 9-10)
- [ ] Account settings
- [ ] Subscription management
- [ ] Payment integration
- [ ] Device management
- [ ] Security settings

### Phase 6: Polish & Testing (Week 11-12)
- [ ] UI/UX refinements
- [ ] Performance optimization
- [ ] Bug fixes
- [ ] Testing (Unit, Integration, UI)
- [ ] Beta release

---

## 📝 API Response Models (Examples)

### Movie Response
```kotlin
data class Movie(
    val id: Int,
    val title: String,
    val slug: String,
    val description: String,
    val release_date: String,
    val duration: String,
    val type: String, // "movie" or "series"
    val cover_image_path: String,
    val thumbnail_path: String,
    val trailer_url: VideoUrl?,
    val movie_url: VideoUrl?,
    val genres: List<Genre>,
    val categories: List<Category>,
    val rating: Float?,
    val is_featured: Boolean,
    val is_trending: Boolean,
    val is_coming_soon: Boolean
)

data class VideoUrl(
    val hls: List<String>,
    val dash: List<String>?
)
```

### User Response
```kotlin
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val country: String,
    val subscription: Subscription?,
    val profiles: List<Profile>
)

data class Profile(
    val id: Int,
    val name: String,
    val avatar: String?,
    val is_kids: Boolean
)
```

---

## 🧪 Testing Strategy

### Unit Tests
- ViewModels
- UseCases
- Repositories
- Utilities

### Integration Tests
- API calls
- Database operations
- Repository implementations

### UI Tests
- Compose UI tests
- Navigation flows
- User interactions

---

## 📈 Performance Optimization

### Image Loading
- Coil with disk/memory caching
- Lazy loading
- Placeholder images

### Video Streaming
- Adaptive bitrate streaming
- Preloading
- Cache management

### Data Caching
- SWR-like caching strategy
- Stale-while-revalidate pattern
- Offline-first approach

### Pagination
- Paging 3 library
- Infinite scroll
- Efficient data loading

---

## 🔄 Migration Strategy

### Gradual Rollout
1. **Phase 1**: Release alongside WebView version
2. **Phase 2**: A/B testing with select users
3. **Phase 3**: Full migration with feature parity
4. **Phase 4**: Deprecate WebView version

### Feature Flags
- Enable/disable features remotely
- Gradual feature rollout
- Quick rollback capability

---

## 📚 Resources & References

### Documentation
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [ExoPlayer](https://exoplayer.dev/)
- [Retrofit](https://square.github.io/retrofit/)
- [Hilt](https://dagger.dev/hilt/)

### Design Reference
- moreplex-frontend codebase
- Material Design 3 guidelines
- Android design patterns

---

## ✅ Success Criteria

### Functional Requirements
- ✅ All screens from web app implemented
- ✅ All API endpoints integrated
- ✅ Video playback with DRM
- ✅ Offline downloads
- ✅ User authentication
- ✅ Profile management
- ✅ Subscription handling

### Non-Functional Requirements
- ✅ App size < 50MB
- ✅ Startup time < 2 seconds
- ✅ Smooth 60fps UI
- ✅ Crash-free rate > 99.5%
- ✅ API response time < 1 second

---

## 🎯 Next Steps

1. **Review and approve this plan**
2. **Set up development environment**
3. **Create project structure**
4. **Implement Phase 1 (Foundation)**
5. **Iterate and build screen by screen**

---

**Last Updated**: April 17, 2026
**Version**: 1.0
**Status**: Planning Phase
