# Git & GitHub Workflow Guide

A quick reference for managing the **Online Student Feedback Management System** repository with Git and GitHub.

---

## Essential Git Commands

### 1. `git init`
Initializes a new local Git repository in the current folder (creates the hidden `.git/` directory).
```powershell
git init -b main
```
*Why it is used:* Starts version tracking on a project that is not yet under Git control and sets `main` as the default branch.

### 2. `git status`
Shows modified, staged, untracked, and ignored files in the working tree.
```powershell
git status
```
*Why it is used:* Lets you inspect what will be included in your next commit and confirm secrets or build outputs (`target/`, `.env`) are not tracked.

### 3. `git add .`
Stages all new, modified, and deleted tracked files (respecting `.gitignore`) for the next commit.
```powershell
git add .
```
*Why it is used:* Prepares your changes in the staging area before committing. You can also stage a single file with `git add path/to/file`.

### 4. `git commit`
Records a permanent snapshot of staged changes with a descriptive message.
```powershell
git commit -m "Initialize Online Student Feedback Management System"
```
*Why it is used:* Saves meaningful milestones in project history so changes can be reviewed, audited, or reverted.

### 5. `git log`
Displays commit history (commit hash, author, date, and message).
```powershell
git log --oneline --graph --decorate
```
*Why it is used:* Helps inspect past commits, verify what is on the branch, and track project progress.

### 6. `git branch`
Lists local branches, creates new branches, or renames branches.
```powershell
git branch                 # List branches
git branch feature/reports # Create a new branch
git branch -M main         # Rename current branch to main
```
*Why it is used:* Keeps new features or bug fixes isolated from the stable `main` branch.

### 7. `git checkout`
Switches branches or restores working tree files (legacy command, still widely used).
```powershell
git checkout main
git checkout -b feature/teacher-charts
```
*Why it is used:* Moves between branches or creates and switches to a new branch in one step.

### 8. `git switch`
Modern, clearer command dedicated specifically to switching or creating branches.
```powershell
git switch main
git switch -c feature/jenkins-pipeline
```
*Why it is used:* Safer and more explicit than `git checkout` when changing branches (`-c` creates a new branch).

### 9. `git pull`
Fetches changes from a remote repository and merges them into your current local branch.
```powershell
git pull origin main
```
*Why it is used:* Keeps your local copy up to date with teammates' commits or changes made on GitHub.

### 10. `git push`
Uploads your local branch commits to the remote GitHub repository.
```powershell
git push -u origin main
```
*Why it is used:* Publishes committed code to GitHub (`-u` sets `origin/main` as the default upstream branch for future `git push` / `git pull` calls).

### 11. `git remote`
Manages links to remote repositories such as GitHub.
```powershell
git remote -v
git remote add origin https://github.com/<YOUR_USERNAME>/<YOUR_REPO>.git
```
*Why it is used:* Connects your local repository to a hosted GitHub repository URL.

### 12. `git clone`
Downloads an existing remote repository and its full history to a new local directory.
```powershell
git clone https://github.com/<YOUR_USERNAME>/<YOUR_REPO>.git
```
*Why it is used:* Sets up a fresh working copy on another computer, CI/CD agent (such as Jenkins), or teammate's machine.

---

## Recommended Feature Commit Strategy (For Future Development)
When building future features on branches, group commits logically by module:
1. Initial project structure and `.gitignore`
2. Frontend role selection and authentication pages
3. Student dashboard and interactive feedback form
4. Teacher dashboard and read-only analytics
5. Admin dashboard, CRUD management, and CSV reports
6. Feedback synchronization and validation rules
7. Spring Boot backend REST APIs and security
8. MySQL schema, entities, and repeatable initialization
9. Automated JUnit tests, DevOps pipeline, and documentation
