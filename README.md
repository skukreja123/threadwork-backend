# Threadwork API (Spring Boot 3, Java 21, PostgreSQL)

## Run it
```bash
cp .env.example .env                 # then open .env and set your own passwords and secret
docker compose up -d                 # PostgreSQL 16, reads DB_PASSWORD from .env (or use your own and set DB_URL)
set -a; . ./.env; set +a             # load .env into this terminal (PowerShell: see below)
mvn spring-boot:run                  # http://localhost:4000
```
PowerShell: `Get-Content .env | ? { $_ -match '^[A-Z_]+=' } | % { $k,$v = $_ -split '=',2; Set-Item "env:$k" $v }`

`.env` holds your passwords and is ignored by git. Never put real passwords in `docker-compose.yml`,
`application.yml` or any other committed file.
Flyway creates the tables on first start. Add your products with `queries.sql` (or from the admin portal).
Environment: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGIN` (default http://localhost:5173), `PORT`.

## Structure (one job per layer)
```
com.threadwork
├── controller/   routes: HTTP in, HTTP out, no business logic
├── service/      business rules: pricing, plan limits, roles
├── repository/   database access (Spring Data JPA)
├── model/        entities (tables)
├── dto/          request and response shapes, with validation
├── security/     JWT creation and checking
├── config/       SecurityConfig (the route access table), AdminSeeder
└── exception/    ApiException and one handler for every error
```
Request flow: `controller → service → repository → model`. Controllers never touch repositories.

## Routes
| Method | Path | Who |
|---|---|---|
| POST | /api/auth/signup, /api/auth/login | public |
| GET | /api/auth/me | logged in |
| GET | /api/products | public |
| POST | /api/messages | public |
| POST | /api/ai/generate | logged in (402 over the plan limit) |
| POST | /api/orders, GET /api/orders/mine | logged in |
| GET | /api/admin/orders, PATCH /api/admin/orders/{id}/status | staff, admin |
| GET/POST | /api/admin/products, PUT/DELETE /api/admin/products/{id} | admin |
| GET | /api/admin/users, PATCH /api/admin/users/{id}/role | admin |
| GET | /api/admin/messages | admin |

Admin product create/update requests accept optional `imageUrl` and `backImageUrl` values. Upload each photo through `/api/admin/uploads`; the returned URL can then be saved with the product.

## Before going live
Rate-limit login, move uploaded images to file storage (S3 or Cloudinary), use HTTPS, and set a real JWT_SECRET.
A changed role takes effect when the user logs in again (the role is stored in the token).
# threadwork-backend


## AI pictures (free, Cloudflare Workers AI)
The "Generate" button in the studio draws pictures with Cloudflare Workers AI (FLUX.1 schnell).
The free Cloudflare plan covers roughly 170 pictures a day.

1. Make a free account at https://dash.cloudflare.com/sign-up
2. Open **AI → Workers AI**, select **Use REST API**, and copy the **Account ID**.
3. On the same page select **Create a Workers AI API Token**, then **Create API Token**, and copy it.
4. Start the backend with these set (PowerShell shown; never commit the values):

```powershell
$env:AI_ENABLED    = "true"
$env:CF_ACCOUNT_ID = "your-account-id"
$env:CF_API_TOKEN  = "your-api-token"
mvn spring-boot:run
```

Pictures are saved to the uploads folder and served at `/uploads/...`. A drawing that fails is not counted
against the user's plan. Optional: `CF_IMAGE_MODEL` picks another Workers AI image model.

## Sign in with Google
Customers can log in or sign up with their Google account. The server checks every Google sign-in itself
(Google's signature, our client ID, expiry, and that Google verified the email). A Google sign-in with the same
email as an existing account logs into that account.

1. Open the **Clients** page of the Google Cloud console: https://console.cloud.google.com/auth/clients
   (create a project first if it asks, and fill in the app name and support email when it asks for branding).
2. Select **Create client**, choose **Web application**.
3. Under **Authorized JavaScript origins** add `http://localhost`, `http://localhost:5173`, and later your real
   website address (for example `https://skthread.com`). No redirect URI is needed.
4. Select **Create** and copy the **Client ID** (it ends in `.apps.googleusercontent.com`). No client secret is needed.
5. Put the same Client ID in both places:
   - backend `.env`: `GOOGLE_CLIENT_ID=...`
   - frontend `.env`: `VITE_GOOGLE_CLIENT_ID=...`

Leave them empty and the Google button simply doesn't show.
