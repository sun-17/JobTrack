# JobTrack - Enterprise Job Application & AI Prep Planner

JobTrack is a modern, enterprise-standard web application designed for job seekers and candidates preparing for corporate placements (e.g. TCS Ninja/Digital, Infosys, Wipro, Product Companies). It provides real-time job searching, application status tracking, automated date-based reminders, secure email password resets, and personalized AI preparation roadmaps powered by **Google Gemini 2.5 Flash**.

---

## Key Features

1. **Location-Aware Live Job Search**:
   * Integrated with **Adzuna REST API** (`what` keywords & `where` location parameters).
   * Masked API keys on backend with location-relevant search results across Indian cities (Hyderabad, Mumbai, Visakhapatnam, etc.).

2. **Job Application Tracker**:
   * Complete CRUD operations (Wishlist, Applied, Assessment / Exam, Interviewing, Offer Received, Rejected).
   * Assessment date and Interview date tracking.

3. **Automated Scheduled Reminder Engine**:
   * Spring `@Scheduled` background worker evaluating 7-day, 3-day, 1-day, and same-day offsets.
   * Header navigation bell icon with dynamic red unread counter badge and popover dropdown.

4. **Secure BCrypt User Authentication**:
   * User Signup, Login, Session Management, and Logout (`/api/auth/*`).
   * BCrypt password hashing (`BCryptPasswordEncoder`).
   * Legacy application data preservation (`user_id = NULL` support).

5. **Email-Ready Password Reset Flow**:
   * Single-use 128-bit UUID reset tokens with 1-hour expiration.
   * Integrated with **Brevo REST API v3** for transactional email delivery.
   * Privacy-preserving API design (never discloses account presence or reset tokens in HTTP JSON).

6. **AI-Assisted Job Prep Planner (Google Gemini 2.5 Flash)**:
   * Analyzes target role, company, location, and assessment/interview dates.
   * Generates structured day-by-day practice roadmaps and actionable task checklists.
   * MySQL persistence (`prep_plans` and `prep_tasks` tables).
   * Interactive task completion checkboxes with real-time progress percentage bar.
   * Single active plan replacement policy on plan regeneration.

---

## Technology Stack

* **Backend**: Java 21, Spring Boot 3.3.2, Spring Data JPA, Spring Security Crypto (BCrypt).
* **Database**: MySQL 8.0 (`jobtrack_db`).
* **External APIs**: Adzuna Job Search API, Brevo Email API v3, Google Gemini 2.5 Flash Generative AI API.
* **Frontend**: HTML5, Modern Vanilla CSS (Glassmorphism & Micro-animations), Vanilla JavaScript (ES6 Modules/Fetch API).

---

## Quick Start & Setup

### 1. Database Setup
Create MySQL database:
```sql
CREATE DATABASE jobtrack_db;
```

### 2. Configuration
Copy `application.properties.example` to `application.properties`:
```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```
Update your credentials in `src/main/resources/application.properties`:
* MySQL Username & Password
* Adzuna App ID & App Key
* Brevo API Key & Sender Email
* Google Gemini API Key

### 3. Build & Run
Run with Maven Wrapper:
```bash
./mvnw spring-boot:run
```
Access the application in your browser at `http://localhost:8080`.
