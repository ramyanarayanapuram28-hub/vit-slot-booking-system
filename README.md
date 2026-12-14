# VIT Slot & Resource Booking System

End-to-end slot and resource booking application built with an HTML/JS frontend, a Java HTTP/JDBC backend (`com.sun.net.httpserver`), and **Oracle 26ai (`FREEPDB1`)**.

## Architecture
- **Frontend (`frontend-web/index.html`)**: Lists resources, creates slot bookings, filters bookings by resource/status/search text, and cancels confirmed bookings.
- **Backend API (`backend-java/src/com/vit/booking/api/BookingApiServer.java`)**: Exposes REST-like JSON endpoints on `http://localhost:8080` (`/api/health`, `/api/resources`, `/api/bookings`, `/api/bookings/cancel`) with server-side overlap validation (`409 Conflict`).
- **Persistence (`OracleConnectionConfig`, `OracleBookingRepository`)**: Connects to Oracle 26ai (`localhost:1521/FREEPDB1`) via JDBC (`ojdbc11`) using environment variables (`ORACLE_JDBC_URL`, `ORACLE_DB_USER`, `ORACLE_DB_PASSWORD`).
- **Database (`sql/`)**: Schema creation (`01_schema_oracle.sql`), seed data (`02_seed_data.sql`), and verification queries (`03_queries_and_checks.sql`).

## Run Locally (PowerShell)

1. Set environment variables and start the API server:
   ```powershell
   $env:ORACLE_JDBC_URL = "jdbc:oracle:thin:@localhost:1521/FREEPDB1"
   $env:ORACLE_DB_USER = "ramya"
   $env:ORACLE_DB_PASSWORD = "<your-oracle-password>"

   javac -cp "backend-java\lib\*" -d backend-java\out (Get-ChildItem -Path backend-java\src -Recurse -Filter *.java).FullName
   java -cp "backend-java\out;backend-java\lib\*" com.vit.booking.api.BookingApiServer