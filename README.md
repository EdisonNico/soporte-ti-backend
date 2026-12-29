# Sistema de Tickets de Soporte TI

Requisitos: Java 21, Maven y Docker Desktop.

## Backend
1. Copia `.env.example` como `.env` y complétalo (nunca lo subas a GitHub).
2. Genera JWT_SECRET en PowerShell:
   `$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)`
3. En la carpeta raíz: `docker compose up -d`
4. `cd backend` y `mvn spring-boot:run`

## Frontend
`cd frontend`, `npm install` y `npm run dev` (http://localhost:5173).

## Convertir tu cuenta en administrador
`docker compose exec db psql -U tickets -d tickets -c "UPDATE tickets.usuarios SET rol='ADMIN' WHERE email='tu@correo.com';"`
Luego cierra sesión y vuelve a entrar.
