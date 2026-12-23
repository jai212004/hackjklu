# hackjklu

A Spring Boot web app that reads a PDF resume, asks Google Gemini to turn it
into a job search query, and shows matching jobs from SerpAPI's Google Jobs
search. Users sign up, log in, and can reset a forgotten password with an
OTP sent by email.

## What you need

- **Java 17 or newer** (`java -version`)
- **MongoDB** running locally, or a MongoDB Atlas connection string
- **Google Cloud project with Vertex AI enabled**, for Gemini
- **SerpAPI account** for the job search API key
- **Gmail account with an App Password**, to send OTP emails

Maven is not needed: the project includes the Maven wrapper (`./mvnw`).

## Setup (macOS)

1. Install and start MongoDB:

   ```bash
   brew tap mongodb/brew
   brew install mongodb-community
   brew services start mongodb-community
   ```

2. Log in to Google Cloud so Gemini calls work. The project id and region
   are in `src/main/resources/application.properties`
   (`spring.ai.vertex.ai.gemini.project-id` and `.location`); change them to
   your own project.

   ```bash
   gcloud auth application-default login
   ```

3. Create your `.env` file from the example and fill in real values:

   ```bash
   cp .env.example .env
   openssl rand -base64 48   # paste the output as JWT_SECRET
   ```

   `.env` is in `.gitignore`. Never commit it.

4. Load the variables into your terminal and start the app:

   ```bash
   set -a; source .env; set +a
   ./mvnw spring-boot:run
   ```

5. Open http://localhost:8080/login.html

## Environment variables

| Variable | Required | What it is |
|---|---|---|
| `MAIL_PASSWORD` | yes | Gmail App Password for the sending account (Google Account > Security > App passwords) |
| `SERPAPI_KEY` | yes | Your key from https://serpapi.com/manage-api-key |
| `JWT_SECRET` | yes | Random string of at least 32 characters used to sign login tokens. The app refuses to start if it is shorter |
| `MAIL_USERNAME` | no | Gmail address that sends OTP mails (default is the one in `application.properties`) |
| `JWT_EXPIRATION_MINUTES` | no | How long a login lasts, default `60` |
| `JWT_COOKIE_SECURE` | no | Default `true` (cookie only over HTTPS or localhost). Set `false` only if your browser drops the login cookie on plain `http://localhost` |
| `MONGODB_URI` | no | Default `mongodb://localhost:27017/jaimade` |
| `MAIL_DEBUG` | no | `true` prints the SMTP conversation to the console, default `false` |

If a required variable is missing, Spring stops at startup with
`Could not resolve placeholder ...`, naming the variable.

## How login works

- Passwords are stored as BCrypt hashes, never as plain text.
- A correct login sets an HttpOnly cookie named `jwt` holding a signed token
  that expires after `JWT_EXPIRATION_MINUTES`.
- `JwtAuthFilter` checks that cookie before these paths and sends you to
  `/login.html` if it is missing, changed or expired:
  `/uploadresume.html`, `/user/resumeret`, `/user/getUserByEmail/*`.
- `/user/logout` deletes the cookie.

**Users created before BCrypt was added** still have plain-text passwords in
MongoDB, so they can't log in any more. Either reset the password through
"Forgot password", or delete them from the `usercred` collection and sign up
again.

## Project layout

```
src/main/java/com/hackjklu/hackjklu/
  controller/UserController.java     sign-up, login, logout, OTP and password reset
  controller/ResumeController.java   resume upload -> Gemini -> job results page
  service/UserService.java           users, passwords, OTP mail, Gemini, PDF text
  service/JobSearchService.java      SerpAPI Google Jobs call
  service/JwtService.java            make and check login tokens
  security/JwtAuthFilter.java        blocks protected pages without a valid token
  config/PasswordConfig.java         BCrypt password encoder
  entity/, repository/               MongoDB documents and Spring Data repositories
src/main/resources/
  static/       plain HTML pages (login, register, upload, ...)
  templates/    Thymeleaf templates (jobs.html, the results page)
```

## Tests

```bash
./mvnw test
```

The tests use dummy secrets and a fake user repository, so they run without
MongoDB, Gemini, SerpAPI or Gmail.
