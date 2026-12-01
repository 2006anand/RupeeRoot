import { execSync } from "node:child_process";

function run(command, extraEnv = {}) {
  execSync(command, {
    stdio: "inherit",
    env: { ...process.env, ...extraEnv },
  });
}

run("npx prisma generate");

const migrationUrl =
  process.env.POSTGRES_URL_NON_POOLING ||
  process.env.DATABASE_URL ||
  process.env.POSTGRES_PRISMA_URL ||
  process.env.POSTGRES_URL;

if (process.env.VERCEL === "1" || process.env.RUN_MIGRATIONS_ON_BUILD === "1") {
  if (migrationUrl && !migrationUrl.includes("localhost") && !migrationUrl.includes("127.0.0.1")) {
    console.log("[build] Running Prisma database migrations for deployment...");
    run("npx prisma migrate deploy", { DATABASE_URL: migrationUrl });
  } else {
    console.warn(
      "[build] Cloud DATABASE_URL is not configured; skipping prisma migrate deploy. Configure DATABASE_URL and AUTH_SECRET in Vercel Environment Variables."
    );
  }
}

run("npx next build");
