# Interview Deck — Spring Boot Edition

AI interview practice app: role/resume-tailored questions, structured LLM
feedback, per-user accounts (email/password + Google), voice input/output,
and session history — built on Spring Boot 3, Spring Security 6, and Groq.

## Stack

- Java 17, Spring Boot 3.2.5, Maven
- Spring Security 6 — JWT for email/password, OAuth2 for Google sign-in
- Spring Data JPA + H2 (file-based; swappable to Postgres via `DATABASE_URL`)
- Groq API (`openai/gpt-oss-20b`) for question generation + evaluation
- Apache PDFBox for resume parsing
- Vanilla HTML/CSS/JS frontend (no build step), served directly by Spring Boot

## Required environment variables

| Variable | Required? | Notes |
|---|---|---|
| `GROQ_API_KEY` | **Yes** | Core feature won't work without it. Get one free at console.groq.com |
| `JWT_SECRET` | Recommended | Has a fallback default, but set your own random 32+ char string for real use |
| `GOOGLE_CLIENT_SECRET` | Optional | Only needed for "Continue with Google". App works fine without it (email/password still works) |
| `GOOGLE_CLIENT_ID` | Optional | Already has a working default baked in (Client IDs are safe to be public) |
| `FRONTEND_URL` | Recommended in prod | Defaults to `localhost:8080`. Set to your deployed URL so Google's OAuth redirect works correctly |
| `DATABASE_URL` | Optional | Defaults to local H2 file. Set to a Postgres URL for persistent production storage |
| `PORT` | Auto-set by Render | Don't set manually in production |

## Run locally

```bash
mvn clean compile
mvn spring-boot:run
```
Open http://localhost:8080.

## Deploy to Render

### 1. Push to GitHub
```bash
git init
git add .
git commit -m "Interview Deck"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/interview-deck-spring.git
git push -u origin main
```

### 2. Create the Render service
1. https://render.com → **New +** → **Web Service** → select your repo
2. Render auto-detects the `Dockerfile` — confirm Environment = Docker
3. Create the service; note the URL it assigns (e.g. `https://interview-deck.onrender.com`)

### 3. Set environment variables (Render dashboard → Environment tab)
```
GROQ_API_KEY=your_real_groq_key
JWT_SECRET=a_new_random_32+_character_string
GOOGLE_CLIENT_SECRET=your_google_client_secret   # optional
FRONTEND_URL=https://interview-deck.onrender.com  # match your actual URL
```

### 4. If using Google login: update the redirect URI
Google Cloud Console → your OAuth client → **Authorized redirect URIs** → add:
```
https://interview-deck.onrender.com/login/oauth2/code/google
```
(Keep the existing `localhost:8080` one too, for local dev.)

### 5. Redeploy
Render usually redeploys automatically after saving env vars. If not, trigger a manual deploy.

### 6. Verify
Visit your Render URL, register or sign in, start a session, generate a
question, submit an answer — confirm the full flow works in production.

## Known limitation: database persistence

The default H2 database is a file on Render's local disk, which is wiped on
every redeploy/restart on the free tier. Fine for a demo. For persistent
history across restarts, provision a free Render PostgreSQL instance and set
`DATABASE_URL` to its connection string — the Postgres driver is already in
`pom.xml`, so this is a config change, not a code change.

## Project structure

```
src/main/java/com/interviewdeck/
  InterviewDeckApplication.java
  config/SecurityConfig.java        # JWT + Google OAuth2, CORS
  security/
    JwtService.java
    JwtAuthFilter.java
    OAuth2LoginSuccessHandler.java
  model/            User, InterviewSession, QAPair, AuthProvider
  repository/       Spring Data JPA repositories
  dto/              request/response records
  service/
    AuthService.java
    GroqService.java          # LLM calls + structured JSON parsing
    ResumeParsingService.java # PDF -> text via PDFBox
    InterviewService.java     # core business logic (all @Transactional)
  controller/
    AuthController.java
    InterviewController.java
    HistoryController.java
src/main/resources/
  application.yml
  static/index.html, style.css, app.js
Dockerfile
```
