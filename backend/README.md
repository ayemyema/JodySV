# Backend image storage

Uploaded event photos are stored as PostgreSQL `BYTEA` data by the backend.
The public pages load them from the backend's `/api/images/{category}/{filename}`
endpoint, so closing the admin page does not affect published images.

Configure a persistent PostgreSQL database for the backend and set these
environment variables on the backend service:

- `SPRING_DATASOURCE_URL`: JDBC URL, for example
  `jdbc:postgresql://HOST:5432/DATABASE?sslmode=require`.
- `SPRING_DATASOURCE_USERNAME`: database username.
- `SPRING_DATASOURCE_PASSWORD`: database password.
- `PUBLIC_API_URL`: public backend base URL; defaults to
  `https://jodysv1.onrender.com`.

The backend creates the `uploaded_images` table and its index at startup.
No database configuration or storage credentials are needed in the frontend.
Keep database credentials only in the backend's environment settings.

Use a persistent, backed-up database with enough space for the photos. Storing
images in SQL grows the database and its backups; the upload limit is 10 MB per
image. Existing photos still in Supabase Storage are not copied automatically.
Export them from Supabase and re-upload them through the admin page after the
backend is configured with PostgreSQL.

The admin page sends a lightweight health request as soon as it opens to start
the backend before login. This can reduce the wait after inactivity, but it
cannot prevent cold starts on a hosting plan that sleeps; use an always-on
backend instance for consistently fast access.

## Admin login

The default credentials are `admin` / `MOnIyBkkW_b7b6EnF8LA_huSRkgYzVe7`.
The admin page checks them before showing its controls, and the backend also
requires them for uploads and deletes. These credentials are hardcoded in
`AdminSecurityConfig.java`, so anyone with access to the source can read them.
Change the constants there before publishing the source if that matters to you.
Serve the frontend and backend over HTTPS so credentials are protected in
transit.
