import { NextResponse } from "next/server";
import { getConfiguredDatabaseUrl, prisma } from "@/lib/db";
import { isAuthSecretConfigured } from "@/lib/jwt";

export const dynamic = "force-dynamic";

export async function GET() {
  const databaseConfigured = Boolean(getConfiguredDatabaseUrl());
  const authSecretConfigured = isAuthSecretConfigured();

  if (!databaseConfigured) {
    return NextResponse.json(
      {
        success: false,
        data: {
          status: "unhealthy",
          database: "not_configured",
          authSecretConfigured,
        },
      },
      { status: 503 }
    );
  }

  try {
    await prisma.$queryRaw`SELECT 1`;
  } catch (err) {
    const code =
      err && typeof err === "object" && "errorCode" in err
        ? String((err as { errorCode?: unknown }).errorCode)
        : err && typeof err === "object" && "code" in err
          ? String((err as { code?: unknown }).code)
          : "CONNECTION_FAILED";
    console.error("[Health Check DB Connection Error]", err);
    return NextResponse.json(
      {
        success: false,
        data: {
          status: "unhealthy",
          database: "unreachable",
          code,
          authSecretConfigured,
        },
      },
      { status: 503 }
    );
  }

  try {
    await prisma.user.count();
  } catch (err) {
    const code =
      err && typeof err === "object" && "code" in err
        ? String((err as { code?: unknown }).code)
        : "SCHEMA_ERROR";
    console.error("[Health Check Schema Error]", err);
    return NextResponse.json(
      {
        success: false,
        data: {
          status: "unhealthy",
          database: code === "P2021" || code === "P2022" ? "migrations_pending" : "schema_error",
          code,
          authSecretConfigured,
        },
      },
      { status: 503 }
    );
  }

  if (!authSecretConfigured) {
    return NextResponse.json(
      {
        success: false,
        data: {
          status: "unhealthy",
          database: "connected",
          authSecretConfigured: false,
        },
      },
      { status: 503 }
    );
  }

  return NextResponse.json(
    {
      success: true,
      data: {
        status: "healthy",
        database: "connected",
        authSecretConfigured: true,
      },
    },
    { status: 200 }
  );
}
