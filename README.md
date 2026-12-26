# FixIt: Repair & Service Discovery Platform
Spring Boot 4, Java 17+, MySQL 8, React (Vite).

1. Set your MySQL password in backend/src/main/resources/application.properties.
2. Eclipse: Import > Existing Maven Projects > backend. Run FixitApplication.
3. In frontend: npm install, then npm run dev.

Local admin: admin@fixit.local / admin12345 (change before deploying).

## Checks
- Unit tests: in Eclipse, Run As > Maven test.
- Full flow (app running, local data only): powershell -ExecutionPolicy Bypass -File .\test-flow.ps1
