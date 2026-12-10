# React Frontend

PeopleDesk is a responsive React application built with Vite. It uses Axios to call the Spring Boot API and stores the short-lived access token in `sessionStorage`.

## Run Locally

1. Start MySQL and the backend using the instructions in the root README.
2. From this directory, install dependencies and start Vite:

   ```sh
   npm install
   npm run dev
   ```

3. Open the Vite URL printed in the terminal (normally `http://localhost:5173`).

The API base URL defaults to `http://localhost:8080/api`. To override it, copy `.env.example` to `.env` and set `VITE_API_URL`. `VITE_ATTENDANCE_ZONE` should match the backend `ATTENDANCE_ZONE`.

## Useful Commands

```sh
npm run lint
npm run build
npm run preview
```

The current UI includes login, registration, an ADMIN dashboard, employee and department management, employee self-attendance, ADMIN attendance reports, and account profile details. Dashboard and management routes require an ADMIN token; attendance views follow the signed-in role.