# MitraAI (Java)
gateway (Nginx) -> auth-service and chat-service (Spring Boot, Java 21) -> PostgreSQL; chat-service -> Ollama.

## Start on Windows
1. Install Docker Desktop and Ollama, then run `ollama pull llama3.2:3b`. Java and Maven are not needed; Docker builds the code.
2. In this folder, create a file `.env` with two long values of your own:
   DB_PASSWORD=...
   TOKEN_SECRET=...   (32+ random characters)
3. Run `docker compose up --build`
4. Open http://localhost:3000

## Troubleshooting
- Build errors or a service restarting: `docker compose logs auth chat`
- AI unavailable: check that Ollama is running.
- Changed DB_PASSWORD: `docker compose down -v` (deletes all data).

## Not done yet
Compile and run verification, automated tests, payments, account verification, rate limiting, HTTPS, Redis, Next.js frontend.
The "reply still in progress" lock is per chat-service instance; move it to Redis or the database before running several instances.
