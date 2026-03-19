# 🤖 Nexora AI — Multi-Tenant AI SaaS Platform

Nexora AI is a full-stack, multi-tenant AI SaaS platform that provides an intelligent assistant dashboard, user authentication, document processing, and AI-powered chat features.

---

## 📁 Project Structure

```
AI-Projects/
├── nexora-ai-backend/       # Java Spring Boot REST API
│   ├── src/
│   │   └── main/java/com/nexora/ai/
│   │       ├── config/      # Security & app configuration
│   │       ├── controller/  # REST API controllers
│   │       ├── dto/         # Data Transfer Objects
│   │       ├── entity/      # JPA Entities (DB models)
│   │       ├── exception/   # Global exception handling
│   │       ├── repository/  # Spring Data JPA repositories
│   │       ├── security/    # JWT & auth logic
│   │       └── service/     # Business logic services
│   ├── pom.xml
│   └── run.bat
│
└── nexora-ai-fronted/       # Vanilla HTML/CSS/JS Frontend
    ├── index.html           # Landing / Login page
    ├── register.html        # User registration
    ├── dashboard.html       # Main AI chat dashboard
    ├── setting1.html        # Settings - Profile
    └── setting5.html        # Settings - Preferences
```

---

## 🛠️ Tech Stack

### Backend
| Technology | Purpose |
|---|---|
| Java 17 | Core language |
| Spring Boot 3.2.2 | Web framework |
| Spring Security | Authentication & authorization |
| Spring Data JPA | ORM / database access |
| MySQL | Relational database |
| JWT (jjwt 0.12.3) | Token-based authentication |
| Stripe Java SDK | Payment processing |
| Apache PDFBox | PDF file processing |
| Apache POI | DOC/DOCX file processing |
| Lombok | Boilerplate reduction |

### Frontend
| Technology | Purpose |
|---|---|
| HTML5 / CSS3 | Structure & styling |
| Vanilla JavaScript | Client-side logic |
| REST API (Fetch) | Communication with backend |

---

## ⚙️ Prerequisites

Make sure you have the following installed:

- **Java 17+** → [Download](https://adoptium.net/)
- **Maven 3.8+** → [Download](https://maven.apache.org/)
- **MySQL 8+** → via [XAMPP](https://www.apachefriends.org/) or standalone
- **Git** → [Download](https://git-scm.com/)

---

## 🚀 Getting Started

### 1. Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/nexora-ai.git
cd nexora-ai
```

### 2. Configure the Database

Create a MySQL database:

```sql
CREATE DATABASE nexora_ai;
```

Update `nexora-ai-backend/src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/nexora_ai
spring.datasource.username=your_db_username
spring.datasource.password=your_db_password

jwt.secret=your_jwt_secret_key
```

### 3. Run the Backend

```bash
cd nexora-ai-backend

# Option A: Using the batch script (Windows)
run.bat

# Option B: Using Maven directly
mvn spring-boot:run
```

The backend API will start at: `http://localhost:8080`

### 4. Run the Frontend

Since the frontend is plain HTML, just open it via XAMPP or your browser:

- Place the `nexora-ai-fronted/` folder inside your XAMPP `htdocs/` directory
- Open: `http://localhost/nexora-ai-fronted/index.html`

Or simply open `index.html` directly in your browser.

---

## 🔑 Key Features

- ✅ **JWT Authentication** — Secure login & registration with token-based auth
- ✅ **AI Chat Dashboard** — Conversational AI interface with follow-up suggestions
- ✅ **Document Processing** — Upload and analyze PDF, DOC, and DOCX files
- ✅ **Multi-Tenant Support** — Isolated user environments
- ✅ **Stripe Integration** — Subscription & payment handling
- ✅ **Settings Panel** — User profile & preferences management
- ✅ **Compact View Mode** — Dynamic, responsive UI toggle

---

## 📡 API Overview

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/auth/login` | User login |
| `POST` | `/api/auth/register` | User registration |
| `GET` | `/api/user/profile` | Get user profile |
| `POST` | `/api/chat` | Send message to AI |
| `POST` | `/api/upload` | Upload document |

> Full API documentation coming soon.

---

## 🔒 Security Notes

- All API endpoints (except `/api/auth/**`) require a valid JWT Bearer token
- Passwords are hashed using BCrypt
- JWT tokens expire and must be refreshed
- **Never commit** `application.properties` with real credentials to GitHub

---

## 🤝 Contributing

1. Fork this repository
2. Create a feature branch: `git checkout -b feature/your-feature`
3. Commit your changes: `git commit -m "Add your feature"`
4. Push to the branch: `git push origin feature/your-feature`
5. Open a Pull Request

---

## 📄 License

This project is licensed under the **MIT License**.

---

## 👤 Author

**Vitthal Khavatagoppa**  
Built with ❤️ using Spring Boot & Vanilla JS
