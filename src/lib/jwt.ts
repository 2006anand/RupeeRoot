import { SignJWT, jwtVerify } from "jose";

export const SESSION_COOKIE_NAME = "spendwise_session";
export const SESSION_TTL_SECONDS = 60 * 60 * 24 * 7; // 7 days

export class AuthConfigError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "AuthConfigError";
  }
}

export function getConfiguredAuthSecret(): string | undefined {
  const secret = process.env.AUTH_SECRET || process.env.NEXTAUTH_SECRET;
  return secret && secret.trim().length >= 16 ? secret.trim() : undefined;
}

export function isAuthSecretConfigured(): boolean {
  return Boolean(getConfiguredAuthSecret()) || process.env.NODE_ENV !== "production";
}

function getJwtSecret(): Uint8Array {
  const secret = getConfiguredAuthSecret();
  if (!secret) {
    if (process.env.NODE_ENV === "production") {
      throw new AuthConfigError(
        "Server authentication is not configured. Set AUTH_SECRET (min 16 characters) in Vercel Environment Variables."
      );
    }
    return new TextEncoder().encode("spendwise-dev-fallback-secret-key-2026");
  }
  return new TextEncoder().encode(secret);
}

export async function signSessionToken(payload: { userId: string; email: string }): Promise<string> {
  return new SignJWT(payload)
    .setProtectedHeader({ alg: "HS256" })
    .setIssuedAt()
    .setExpirationTime(`${SESSION_TTL_SECONDS}s`)
    .sign(getJwtSecret());
}

export async function verifySessionToken(
  token: string
): Promise<{ userId: string; email: string } | null> {
  try {
    const { payload } = await jwtVerify(token, getJwtSecret());
    if (typeof payload.userId !== "string" || typeof payload.email !== "string") {
      return null;
    }
    return { userId: payload.userId, email: payload.email };
  } catch {
    return null;
  }
}
