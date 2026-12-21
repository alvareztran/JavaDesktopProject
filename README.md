# Pharmio Pharmacy Management System

Pharmio is a JavaFX desktop application for managing internal retail pharmacy operations.

## Technology Stack

- **Language:** Java 21
- **UI Framework:** JavaFX 21 (FXML + CSS)
- **Icons:** Lucide Icons (SVG vector outline)
- **Database:** Microsoft SQL Server (Local, via JDBC)
- **Build Tool:** Maven
- **Architecture:** Three-Layer Architecture (Controller – Service – DAO)

## Development Status

**Implemented Modules (Connected to SQL Server `PharmioDB`):**
Login, Main Layout (Sidebar & Top Bar), Dashboard & Reports, User Account Management, Medicine Management, Medicine Category Management, Supplier Management, and Customer Information Management.

## Project Structure

```text
PharmioPharmacy/
├── database/
│   └── db.sql
├── src/
│   └── main/
│       ├── java/com/pharmio/
│       │   ├── Main.java
│       │   ├── config/
│       │   │   └── DatabaseConnection.java
│       │   ├── controller/
│       │   ├── dao/
│       │   ├── model/
│       │   │   └── entity/
│       │   └── util/
│       │       ├── LucideIcon.java
│       │       └── SceneNavigator.java
│       └── resources/
│           ├── css/
│           │   └── theme.css
│           ├── fxml/
│           └── images/
│               └── pharmio-logo.png
├── pom.xml
├── PROJECT.md
└── README.md
```

## How to Run

1. Ensure **JDK 21** and **Maven** are installed.
2. Compile and run the application:

```powershell
mvn javafx:run
```

3. On the Login screen, sign in with an account from `database/seed.sql` (e.g., `admin` / `admin123`).

### Development Hot Reload (CSS & FXML)

To enable automatic CSS & FXML hot reload during UI development (and `F5` manual reload):

```powershell
mvn javafx:run "-Dpharmio.dev=true"
```

In production mode (`mvn javafx:run`), hot reload and file watchers are disabled.
