# 🏥 Patient Report Management System

A full-stack web application where **doctors upload patient medical reports** and **patients view them digitally** — no more physical file carrying.

---

## 🧱 Tech Stack

| Layer     | Technology       |
|-----------|-----------------|
| Frontend  | React + Tailwind CSS |
| Backend   | Spring Boot 3.x  |
| Database  | MySQL            |
| Cloud     | DriveHQ (FTP)    |
| Auth      | JWT + OTP (Email) |
| Email     | SMTP (Gmail)     |

---

## 📁 Project Structure

```
patient-report-management/
├── backend/                     ← Spring Boot
│   └── src/main/java/com/patientreport/
│       ├── controller/          ← REST API endpoints
│       │   ├── AuthController   ← /api/auth/**
│       │   ├── DoctorController ← /api/doctor/**
│       │   └── PatientController← /api/patient/**
│       ├── service/             ← Business logic
│       │   ├── AuthService
│       │   ├── OtpService       ← Generate + email OTP
│       │   ├── ReportService    ← Upload / fetch reports
│       │   └── DriveHQService   ← FTP upload to cloud
│       ├── model/               ← JPA Entities
│       │   ├── User             ← user_registrations table
│       │   ├── OtpVerification  ← otp_verification table
│       │   └── Report           ← reports table
│       ├── repository/          ← Spring Data JPA
│       ├── security/            ← JWT filter + util
│       └── config/              ← Security config, CORS
│
└── frontend/                    ← React App
    └── src/
        ├── context/AuthContext  ← Global user state
        ├── services/api.js      ← Axios API calls
        └── pages/
            ├── LoginPage        ← Password + OTP login
            ├── RegisterPage     ← Doctor/Patient signup
            ├── DoctorDashboard  ← Upload + manage reports
            └── PatientDashboard ← View own reports
```

---

## 🗄️ Database Tables

### 1. `user_registrations`
| Column          | Type         | Description             |
|-----------------|--------------|-------------------------|
| id              | BIGINT (PK)  | Auto-increment          |
| name            | VARCHAR      | Full name               |
| email           | VARCHAR (UQ) | Login email             |
| password        | VARCHAR      | BCrypt hashed           |
| role            | ENUM         | DOCTOR / PATIENT        |
| phone           | VARCHAR      |                         |
| specialization  | VARCHAR      | Doctors only            |
| is_verified     | BOOLEAN      | Email OTP verified      |
| created_at      | DATETIME     |                         |

### 2. `otp_verification`
| Column     | Type        | Description            |
|------------|-------------|------------------------|
| id         | BIGINT (PK) |                        |
| email      | VARCHAR     | Recipient email        |
| otp        | VARCHAR(6)  | 6-digit code           |
| expires_at | DATETIME    | OTP valid until        |
| is_used    | BOOLEAN     | Consumed flag          |
| created_at | DATETIME    |                        |

### 3. `reports`
| Column      | Type         | Description              |
|-------------|--------------|--------------------------|
| id          | BIGINT (PK)  |                          |
| report_name | VARCHAR      | e.g. "Blood Test Mar"    |
| report_type | VARCHAR      | Blood Test, MRI, etc.    |
| file_name   | VARCHAR      | Original file name       |
| file_url    | VARCHAR(1000)| DriveHQ public URL       |
| drivehq_path| VARCHAR      | Path for deletion        |
| file_size   | BIGINT       | Bytes                    |
| description | TEXT         | Optional notes           |
| patient_id  | FK → users   |                          |
| doctor_id   | FK → users   |                          |
| uploaded_at | DATETIME     |                          |

---

## 🔗 API Endpoints

### Auth (Public)
| Method | URL                    | Description             |
|--------|------------------------|-------------------------|
| POST   | /api/auth/register     | Register doctor/patient |
| POST   | /api/auth/login        | Password login → JWT    |
| POST   | /api/auth/send-otp     | Send OTP to email       |
| POST   | /api/auth/verify-otp   | Verify OTP → JWT        |

### Doctor (JWT Required, DOCTOR role)
| Method | URL                             | Description           |
|--------|---------------------------------|-----------------------|
| POST   | /api/doctor/upload-report       | Upload report file    |
| GET    | /api/doctor/{id}/reports        | View uploaded reports |
| GET    | /api/doctor/patients/search     | Search patients       |
| DELETE | /api/doctor/reports/{id}        | Delete a report       |

### Patient (JWT Required, PATIENT role)
| Method | URL                             | Description           |
|--------|---------------------------------|-----------------------|
| GET    | /api/patient/{id}/reports       | View my reports       |
| GET    | /api/patient/reports/{id}       | View single report    |

---

## ⚙️ How OTP Works (Step-by-Step)

```
1. Patient enters email → POST /api/auth/send-otp
2. Backend generates 6-digit OTP (e.g. 458921)
3. OTP saved to otp_verification table with 10-min expiry
4. Backend sends OTP via Gmail SMTP
5. Patient enters OTP → POST /api/auth/verify-otp
6. Backend checks: is OTP valid? not expired? not used?
7. If correct → mark OTP as used → return JWT token
8. Frontend stores JWT in localStorage for future requests
```

---

## 🚀 Setup & Run

### Prerequisites
- Java 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8+
- DriveHQ account (free at drivehq.com)
- Gmail account with App Password

---

### Backend Setup

**Step 1: Create MySQL database**
```sql
CREATE DATABASE patient_report_db;
```

**Step 2: Configure `application.properties`**
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/patient_report_db
spring.datasource.username=root
spring.datasource.password=YOUR_MYSQL_PASSWORD

spring.mail.username=YOUR_GMAIL@gmail.com
spring.mail.password=YOUR_GMAIL_APP_PASSWORD   ← not your real password!

drivehq.ftp.username=YOUR_DRIVEHQ_USERNAME
drivehq.ftp.password=YOUR_DRIVEHQ_PASSWORD

jwt.secret=your_32_char_minimum_secret_key_here
```

> **Gmail App Password**: Go to Google Account → Security → 2FA → App Passwords → Generate one for "Mail".

**Step 3: Run backend**
```bash
cd backend
mvn spring-boot:run
```
Backend starts at: `http://localhost:8080`

---

### Frontend Setup

**Step 1: Install dependencies**
```bash
cd frontend
npm install
```

**Step 2: Install Tailwind CSS**
```bash
npm install -D tailwindcss postcss autoprefixer
npx tailwindcss init -p
```

**Step 3: Start frontend**
```bash
npm start
```
Frontend starts at: `http://localhost:3000`

---

## 🔒 DriveHQ Setup

1. Sign up free at [drivehq.com](https://www.drivehq.com)
2. Go to **File Manager** → Create a folder called `patient-reports`
3. Make the folder **public** so files can be linked
4. Note your FTP username and password
5. Add to `application.properties`

The FTP host is: `ftp.drivehq.com`

---

## 🌐 Frontend Pages

| Route               | Page              | Who Can Access |
|---------------------|-------------------|----------------|
| /login              | Login             | Everyone       |
| /register           | Register          | Everyone       |
| /doctor/dashboard   | Doctor Dashboard  | DOCTOR only    |
| /patient/dashboard  | Patient Dashboard | PATIENT only   |

---

## 📦 Features Summary

- ✅ Doctor & Patient registration with role separation
- ✅ Password login + OTP-based login (email)
- ✅ JWT-based authentication (stateless)
- ✅ Doctor uploads PDF/image reports via FTP to DriveHQ
- ✅ Patient views reports stored in cloud
- ✅ Report filtering by type (Blood Test, MRI, etc.)
- ✅ Doctor can search patients and delete reports
- ✅ Auto-cleanup of expired OTPs (scheduled task)
- ✅ CORS configured for local development

---

## 🔜 Suggested Next Features

- 📧 Report upload email notification to patient
- 📊 Admin dashboard
- 📱 Mobile responsive improvements
- 🔍 Full-text report search
- 📅 Report date range filter
- 🔔 Push notifications
