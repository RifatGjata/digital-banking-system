# Run this script after installing Git to initialize the repo and make the first commit.
# https://git-scm.com/download/win

git init
git add .
git commit -m "feat: initial commit - Digital Banking System

- JWT authentication (access + refresh tokens)
- Role-based access control (ADMIN / USER)
- Account management (CHECKING / SAVINGS)
- Money transfer, deposit, and withdrawal
- Paginated transaction history
- Fraud detection engine (large tx, rapid tx, repeated recipient)
- Admin dashboard with stats and fraud alert management
- Input validation, structured error responses, logging
- Docker Compose setup for PostgreSQL"

Write-Host ""
Write-Host "Git repo initialized. Next steps:"
Write-Host "  1. Create a repo on GitHub"
Write-Host "  2. git remote add origin https://github.com/YOUR_USERNAME/digital-banking-system.git"
Write-Host "  3. git push -u origin main"
