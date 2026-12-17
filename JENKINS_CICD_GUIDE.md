# Jenkins CI/CD Pipeline Guide — Online Student Feedback Management System

Complete guide for setting up Jenkins on Windows, connecting your GitHub repository, and running automated Maven builds, JUnit 5 tests, and JAR artifact archiving using the root [`Jenkinsfile`](Jenkinsfile).

---

## 1. Prerequisites & Requirements
- **Jenkins**: Jenkins LTS for Windows (`https://www.jenkins.io/download/`)
- **Java**: JDK 17 or newer (`pom.xml` targets `--release 17`)
- **Maven**: Apache Maven 3.9+
- **Git**: Git for Windows (`git --version`)
- **GitHub Repository**: Your pushed repository containing `Jenkinsfile` at the root on branch `main`

---

## 2. Installing & Starting Jenkins on Windows
1. Download the **Windows MSI installer** for Jenkins LTS from `https://www.jenkins.io/download/`.
2. Run the installer, choose **Run service as LocalSystem** (or a local service account with access to Java/Maven/Git), and keep the default port **8080** (note: stop any local Spring Boot app on port `8080` before starting Jenkins, or run Spring Boot on `--server.port=8081`).
3. Open your browser to:
   ```text
   http://localhost:8080
   ```
4. **Initial Administrator Password**:
   - Read the unlock password from:
     `C:\ProgramData\Jenkins\.jenkins\secrets\initialAdminPassword`
   - Paste it into the **Unlock Jenkins** screen.
5. **Recommended Plugins**:
   - Click **Install suggested plugins** (installs **Git**, **Pipeline**, **JUnit**, **Credentials Binding**, **GitHub**, and **Workspace Cleanup**).
   - Create your first Admin user and finish the setup wizard.

---

## 3. Configure Java & Maven in Jenkins
Open **Dashboard -> Manage Jenkins -> Tools**:
1. **JDK installations**:
   - Click **Add JDK**, uncheck *Install automatically*.
   - **Name**: `JDK-17` *(must match `jdk 'JDK-17'` in `Jenkinsfile`)*
   - **JAVA_HOME**: `C:\Program Files\Java\jdk-17` (or your local JDK path, e.g. `C:\Program Files\Java\jdk-26.0.2`).
2. **Maven installations**:
   - Click **Add Maven**, uncheck *Install automatically* (or select Maven 3.9.x auto-install).
   - **Name**: `Maven-3.9` *(must match `maven 'Maven-3.9'` in `Jenkinsfile`)*
   - **MAVEN_HOME**: Path to your extracted Apache Maven 3.9 folder.
3. Click **Save**.

---

## 4. Connect GitHub & Credentials Securely
**Never store GitHub tokens or database passwords in `Jenkinsfile` or source code.**

### For Private Repositories (or Webhook Access):
1. On GitHub: **Settings -> Developer settings -> Personal access tokens (Fine-grained or Classic `repo` scope)** -> generate a token.
2. In Jenkins: **Manage Jenkins -> Credentials -> System -> Global credentials -> Add Credentials**:
   - **Kind**: *Username with password*
   - **Username**: `<YOUR_GITHUB_USERNAME>`
   - **Password**: `<YOUR_GITHUB_PAT>`
   - **ID**: `github-credentials`

### Create the Jenkins Pipeline Job:
1. On Jenkins Dashboard (`http://localhost:8080`), click **New Item**.
2. Enter name: `student-feedback-cicd`, choose **Pipeline**, and click **OK**.
3. Under **Pipeline**:
   - **Definition**: `Pipeline script from SCM`
   - **SCM**: `Git`
   - **Repository URL**: `https://github.com/<YOUR_GITHUB_USERNAME>/<YOUR_REPOSITORY_NAME>.git`
   - **Credentials**: Select `github-credentials` (if private) or `- none -` (if public).
   - **Branch Specifier**: `*/main`
   - **Script Path**: `Jenkinsfile`
4. Click **Save**.

---

## 5. Triggering Builds (Webhook, Polling & Manual)
- **GitHub Webhook (when Jenkins has a public URL / ngrok / tunnel)**:
  1. In Jenkins job **Configure -> Build Triggers**, check **GitHub hook trigger for GITScm polling**.
  2. In GitHub repo **Settings -> Webhooks -> Add webhook**:
     - **Payload URL**: `http://<PUBLIC_JENKINS_HOST>/github-webhook/`
     - **Content type**: `application/json`
     - **Event**: *Just the push event*
- **Local Alternative — Poll SCM (no public URL needed)**:
  1. Check **Poll SCM** under **Build Triggers**.
  2. Enter schedule: `H/5 * * * *` (checks GitHub `main` every 5 minutes and builds automatically when new commits arrive).
- **Manual Trigger**:
  - Click **Build Now** in the Jenkins job sidebar anytime.

---

## 6. Pipeline Stages & Database Isolation
The root [`Jenkinsfile`](Jenkinsfile) executes Declarative stages:
1. **Checkout**: Pulls the latest `main` branch from GitHub (`checkout scm`).
2. **Environment Check**: Runs `java -version`, `mvn -version`, and `docker --version` (`bat` on Windows, `sh` on Linux).
3. **Build**: Runs `mvn -B clean test-compile` inside `StudentFeedbackSystem/backend`.
4. **Test**: Runs `mvn -B test` using `SPRING_PROFILES_ACTIVE=test` (**H2 in-memory MySQL-mode database** configured in `src/test/resources/application-test.properties`). **No local MySQL installation or production credentials are required during CI.** Publishes JUnit XML reports (`StudentFeedbackSystem/backend/target/surefire-reports/*.xml`) and fails the build if any test fails.
5. **Package**: Runs `mvn -B package -DskipTests` to build the executable Spring Boot JAR (`student-feedback-system-1.0.0.jar`).
6. **Archive**: Archives `StudentFeedbackSystem/backend/target/*.jar` with fingerprinting.
7. **Docker Image Build**: Runs `docker build` for `student-feedback-system-backend` and `student-feedback-system-frontend` images.
8. **Deployment Config Validation**: Validates `docker-compose.yml`, `docker-compose.prod.yml` (`docker compose -f ... config -q` using non-secret CI validation placeholders), `application-prod.properties`, and `prod-setup.sql`.
9. **Deploy (Gated)**: Runs only on `main` when `DEPLOY_TO_PROD=true` (parameterized build), requires manual `input` confirmation, and calls Secret Text credential `deploy-hook-url` from **Manage Jenkins -> Credentials** (never auto-deploys unprompted).
10. **Report**: Prints build summary, test report path, archived JAR path, built Docker image tags, and deployment status, followed by `post { success / failure }` status messages.

---

## 7. Build & Test Commands (Local Verification)
Run these in VS Code terminal inside `StudentFeedbackSystem\backend`:
```powershell
mvn clean test
mvn clean package
```

---

## 8. Viewing Test Reports & Downloading the JAR in Jenkins
- **Test Reports**: Open a build (e.g., `#1`) -> click **Test Result** in the left menu to inspect passed/failed counts and stack traces for `LiveWebServerIntegrationTest` and `StudentFeedbackIntegrationTest`.
- **Download Generated JAR**: Open the build summary page -> under **Build Artifacts**, click `student-feedback-system-1.0.0.jar` to download it directly.

---

## 9. Common Errors & Solutions
| Error | Cause | Solution |
|---|---|---|
| `Tool type "jdk" does not have an install of "JDK-17"` | Missing tool name in Jenkins | Add `JDK-17` and `Maven-3.9` under **Manage Jenkins -> Tools**, or remove the `tools` block if on PATH. |
| `Address already in use: 8080` | Spring Boot or another app occupies port 8080 | Stop local Spring Boot before running Jenkins on `8080`, or change Jenkins port in `jenkins.xml`. |
| `No test report files were found` | Maven failed before `surefire` ran | Check **Console Output** in the `Build` or `Test` stage for compilation or dependency errors. |
| `ByteBuddy` / Mockito warning or attach failure on newer JDKs | Newer JDK dynamic agent rules | Already configured via `<argLine>-Dnet.bytebuddy.experimental=true</argLine>` in `pom.xml`. |
| `Authentication failed for git` | Private GitHub repo without credentials | Add a GitHub Personal Access Token in **Manage Jenkins -> Credentials** and select it in the job SCM settings. |
