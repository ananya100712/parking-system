# Parking Management System

A beginner-friendly Java Web Application using **Servlets + JDBC + MySQL**.
Deployable on Apache Tomcat. No JSP used — all dynamic HTML is generated
via `PrintWriter` in servlets.

---

## Tech Stack

- **Frontend:** HTML5, modern CSS (card layouts, color-coded slots)
- **Backend:** Java Servlets (`javax.servlet` API)
- **Database:** MySQL 5.7+/8.0 via JDBC (`PreparedStatement` everywhere)
- **Server:** Apache Tomcat **9.x** (IMPORTANT — see note below)

> ⚠️ **Tomcat version matters.** This project uses the `javax.servlet.*` API.
> Tomcat 10+ switched to `jakarta.servlet.*`. **Use Tomcat 9.x** or
> replace all `javax.servlet` imports with `jakarta.servlet`.

---

## Folder Structure

```
ParkingSystem/
├── index.html               # home page
├── login.html               # combined login + register
├── dashboard.html           # static layout reference
├── park.html                # park vehicle form
├── exit.html                # exit vehicle form
├── viewSlots.html           # slot layout reference
├── search.html              # search vehicle form
├── booking.html             # reserve slot form
├── database.sql             # MySQL schema + sample data
├── README.md                # this file
├── css/
│   └── style.css            # all styling
├── src/                     # Java source (compile these)
│   ├── DBConnection.java
│   ├── AuthServlet.java
│   ├── DashboardServlet.java
│   ├── ParkVehicleServlet.java
│   ├── ExitVehicleServlet.java
│   ├── ViewSlotsServlet.java
│   ├── SearchServlet.java
│   ├── BookingServlet.java
│   └── LogoutServlet.java
└── WEB-INF/
    ├── web.xml              # servlet URL mappings
    ├── classes/             # compiled .class files go here
    └── lib/
        └── mysql-connector-j-8.x.x.jar  # you add this
```

---

## Step-by-Step Setup

### 1) Prerequisites

Install:

- **JDK 8 or newer** — `java -version` and `javac -version` should both work
- **MySQL 5.7+ or 8.0**
- **Apache Tomcat 9.x** — download from tomcat.apache.org
- **MySQL Connector/J** — download `mysql-connector-j-8.x.x.jar` from
  dev.mysql.com/downloads/connector/j/

Set the `CATALINA_HOME` environment variable to your Tomcat install folder
(for example `/opt/tomcat` on Linux, `C:\apache-tomcat-9.0.xx` on Windows).

### 2) Create the database

```bash
mysql -u root -p < database.sql
```

This creates the `parking_system` database with 4 tables and sample data:

- 2 users: `admin` / `admin123` and `pramod` / `pass123`
- 10 parking slots: `S01` – `S10` (all Available)

### 3) Configure DB credentials

Open `src/DBConnection.java` and set the `PASSWORD` constant to match your
MySQL root password. Defaults:

```java
private static final String URL      = "jdbc:mysql://localhost:3306/parking_system?useSSL=false&serverTimezone=UTC";
private static final String USER     = "root";
private static final String PASSWORD = "root";   // <-- CHANGE THIS
```

### 4) Drop the JDBC driver

Copy `mysql-connector-j-8.x.x.jar` into `WEB-INF/lib/`.

### 5) Compile the servlets

From inside the `ParkingSystem/` folder:

**Linux / macOS:**
```bash
javac -cp "$CATALINA_HOME/lib/servlet-api.jar:WEB-INF/lib/*" \
      -d WEB-INF/classes src/*.java
```

**Windows (cmd):**
```bat
javac -cp "%CATALINA_HOME%\lib\servlet-api.jar;WEB-INF\lib\*" ^
      -d WEB-INF\classes src\*.java
```

You should now see `.class` files under `WEB-INF/classes/`.

### 6) Deploy to Tomcat

Copy the entire `ParkingSystem/` folder into `$CATALINA_HOME/webapps/`:

```bash
cp -r ParkingSystem $CATALINA_HOME/webapps/
```

### 7) Start Tomcat

```bash
# Linux/Mac
$CATALINA_HOME/bin/startup.sh

# Windows
%CATALINA_HOME%\bin\startup.bat
```

### 8) Open the app

Visit: **http://localhost:8080/ParkingSystem/**

Log in with:
- `admin` / `admin123`  (admin role)
- `pramod` / `pass123`  (user role)

Or register a new account from the Register tab.

---

## Feature Walkthrough

| Page / Servlet | What it does |
|---|---|
| `index.html` | Landing page with CTA |
| `login.html` → `AuthServlet` | Login + register in one card, toggle tabs. `AuthServlet` routes via hidden `action` field. |
| `DashboardServlet` | Live stats: total vehicles, revenue, slots by status |
| `park.html` → `ParkVehicleServlet` | Transactional: inserts vehicle, picks first Available slot, creates record, marks slot Occupied |
| `exit.html` → `ExitVehicleServlet` | Finds open record, calculates fee (₹30/hr, min 1hr), marks slot Available |
| `ViewSlotsServlet` | Color-coded live grid (Green/Red/Yellow) |
| `search.html` → `SearchServlet` | Full parking history table for a vehicle number |
| `booking.html` → `BookingServlet` | Reserves an Available slot, marks it Reserved |
| `LogoutServlet` | Invalidates session, redirects to login |

---

## Security Notes (for learning)

- All queries use `PreparedStatement` → **SQL-injection safe**
- All protected servlets check `HttpSession` before serving
- Park and Exit wrap multiple DB writes in a transaction (`setAutoCommit(false)` + `commit()` / `rollback()`)
- User input is HTML-escaped before rendering (see `DashboardServlet.escape()`)
- Passwords are stored in plain text — **fine for learning**, but in a real
  app you would hash with BCrypt (`org.mindrot.jbcrypt`).

---

## Common Errors and Fixes

| Error | Cause | Fix |
|---|---|---|
| `HTTP Status 404 – Not Found` on servlet URL | Servlet not compiled, or Tomcat not restarted | Re-run the `javac` command, restart Tomcat |
| `ClassNotFoundException: com.mysql.cj.jdbc.Driver` | JDBC jar missing | Put `mysql-connector-j-*.jar` in `WEB-INF/lib/` |
| `Access denied for user 'root'@'localhost'` | Wrong password | Update `DBConnection.java` password |
| `javax.servlet does not exist` when compiling | `servlet-api.jar` not on classpath | Make sure `CATALINA_HOME` points to a Tomcat 9 install |
| `NoClassDefFoundError: javax/servlet/http/HttpServlet` at runtime | You're on Tomcat 10+ | Downgrade to Tomcat 9, or rename all `javax.servlet` → `jakarta.servlet` and re-compile |
| Blank page after login | Session cookies blocked / wrong context path | Access via `http://localhost:8080/ParkingSystem/` (case-sensitive) |

---

## Extending This Project

Good next exercises:

1. **Hash passwords** with BCrypt before storing
2. **Add a Users list page** (admin-only)
3. **Add pagination** to the search results
4. **Switch fee calculation** to minute-level billing
5. **Add slot type** (Compact / SUV / Bike) and match by vehicle type
6. **Dockerize** — write a `Dockerfile` that builds a WAR and runs on Tomcat
   (good DevOps practice!)

---

Enjoy building. 🅿️
