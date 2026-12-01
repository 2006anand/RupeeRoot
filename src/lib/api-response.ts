import { NextResponse } from "next/server";
import { ZodError } from "zod";
import { UnauthorizedError } from "@/lib/auth";
import { AuthConfigError } from "@/lib/jwt";
import { getConfiguredDatabaseUrl } from "@/lib/db";

export class AppError extends Error {
  status: number;
  code: string;

  constructor(message: string, status = 400, code = "BAD_REQUEST") {
    super(message);
    this.name = "AppError";
    this.status = status;
    this.code = code;
  }
}

export function ok<T>(data: T, status = 200) {
  return NextResponse.json({ success: true, data }, { status });
}

export function created<T>(data: T) {
  return NextResponse.json({ success: true, data }, { status: 201 });
}

export function errorResponse(message: string, status: number, code: string, details?: unknown) {
  return NextResponse.json(
    {
      success: false,
      error: {
        code,
        message,
        ...(details !== undefined ? { details } : {}),
      },
    },
    { status }
  );
}

export function handleApiError(err: unknown) {
  if (err instanceof UnauthorizedError) {
    return errorResponse(err.message, 401, "UNAUTHORIZED");
  }
  if (err instanceof AuthConfigError) {
    return errorResponse(err.message, 503, "AUTH_NOT_CONFIGURED");
  }
  if (err instanceof ZodError) {
    return errorResponse("Validation failed", 422, "VALIDATION_ERROR", err.flatten());
  }
  if (err instanceof AppError) {
    return errorResponse(err.message, err.status, err.code);
  }
  if (!getConfiguredDatabaseUrl()) {
    return errorResponse(
      "Database is not configured. Add DATABASE_URL in Vercel Environment Variables and redeploy.",
      503,
      "DATABASE_NOT_CONFIGURED"
    );
  }
  if (err && typeof err === "object") {
    const errName = "name" in err ? String((err as { name?: unknown }).name) : "";
    const prismaErr = err as { code?: string; errorCode?: string };
    const code = prismaErr.code ?? prismaErr.errorCode;

    if (prismaErr.code === "P2002") {
      return errorResponse("A matching record already exists", 409, "CONFLICT");
    }
    if (prismaErr.code === "P2025") {
      return errorResponse("Record not found", 404, "NOT_FOUND");
    }
    if (prismaErr.code === "P2021" || prismaErr.code === "P2022") {
      return errorResponse(
        "Database tables are not initialized. Run prisma migrate deploy against your database and redeploy.",
        503,
        "SCHEMA_NOT_READY"
      );
    }
    if (
      errName === "PrismaClientInitializationError" ||
      (typeof code === "string" && /^P10\d\d$/.test(code))
    ) {
      return errorResponse(
        "Database connection failed. Check DATABASE_URL in your deployment environment variables.",
        503,
        "DATABASE_UNAVAILABLE"
      );
    }
  }
  console.error("[API Error]", err);
  return errorResponse("An unexpected server error occurred", 500, "INTERNAL_SERVER_ERROR");
}
