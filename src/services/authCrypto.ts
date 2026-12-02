// ===== CRYPTOGRAPHY & VALIDATION UTILITIES =====
// Uses browser-native Web Crypto API: PBKDF2 with SHA-256, 100,000 iterations & secure salts.

import type { PasswordStrength } from '../types/auth';

const PBKDF2_ITERATIONS = 100000;
const SALT_BYTES = 16;
const TOKEN_BYTES = 32;

/** Convert byte array to hexadecimal string */
function bytesToHex(bytes: Uint8Array): string {
  return Array.from(bytes)
    .map(b => b.toString(16).padStart(2, '0'))
    .join('');
}

/** Convert hexadecimal string to byte array */
function hexToBytes(hex: string): Uint8Array {
  const bytes = new Uint8Array(hex.length / 2);
  for (let i = 0; i < hex.length; i += 2) {
    bytes[i / 2] = parseInt(hex.substring(i, i + 2), 16);
  }
  return bytes;
}

/** Generate a cryptographically secure random salt */
export function generateSalt(): string {
  const salt = new Uint8Array(SALT_BYTES);
  window.crypto.getRandomValues(salt);
  return bytesToHex(salt);
}

/** Generate a cryptographically secure random session token */
export function generateSessionToken(): string {
  const token = new Uint8Array(TOKEN_BYTES);
  window.crypto.getRandomValues(token);
  return bytesToHex(token);
}

/**
 * Derives a cryptographic hash using PBKDF2 with SHA-256 and 100,000 iterations.
 * Never stores or returns plaintext passwords.
 */
export async function hashPasswordWithPBKDF2(password: string, saltHex: string): Promise<string> {
  const enc = new TextEncoder();
  const passwordKey = await window.crypto.subtle.importKey(
    'raw',
    enc.encode(password),
    { name: 'PBKDF2' },
    false,
    ['deriveBits']
  );

  const saltBytes = hexToBytes(saltHex);
  const derivedBits = await window.crypto.subtle.deriveBits(
    {
      name: 'PBKDF2',
      salt: saltBytes.buffer as ArrayBuffer,
      iterations: PBKDF2_ITERATIONS,
      hash: 'SHA-256',
    },
    passwordKey,
    256 // 256 bits = 32 bytes
  );

  return bytesToHex(new Uint8Array(derivedBits));
}

/**
 * Timing-safe password verification against the stored PBKDF2-SHA256 hash.
 */
export async function verifyPassword(password: string, saltHex: string, expectedHashHex: string): Promise<boolean> {
  const computedHashHex = await hashPasswordWithPBKDF2(password, saltHex);
  if (computedHashHex.length !== expectedHashHex.length) return false;
  
  // Timing-safe comparison loop
  let diff = 0;
  for (let i = 0; i < computedHashHex.length; i++) {
    diff |= computedHashHex.charCodeAt(i) ^ expectedHashHex.charCodeAt(i);
  }
  return diff === 0;
}

/**
 * Evaluates password strength against standard security criteria.
 */
export function evaluatePasswordStrength(password: string): PasswordStrength {
  const hasMinLength = password.length >= 8;
  const hasUppercase = /[A-Z]/.test(password);
  const hasLowercase = /[a-z]/.test(password);
  const hasNumber = /[0-9]/.test(password);
  const hasSpecial = /[^A-Za-z0-9]/.test(password);

  let score = 0;
  if (hasMinLength) score++;
  if (hasUppercase && hasLowercase) score++;
  if (hasNumber) score++;
  if (hasSpecial) score++;
  if (password.length >= 12 && score >= 3) score = 4;

  const labels: PasswordStrength['label'][] = ['Very Weak', 'Weak', 'Fair', 'Good', 'Strong'];
  const colors = ['#E58D8D', '#E9B95B', '#F4D99D', '#B9D8C5', '#69B990'];

  return {
    score,
    label: labels[score] || 'Very Weak',
    color: colors[score] || '#E58D8D',
    hasMinLength,
    hasUppercase,
    hasLowercase,
    hasNumber,
    hasSpecial,
  };
}

/** Validates email format with standard RFC pattern */
export function isValidEmail(email: string): boolean {
  const pattern = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;
  return pattern.test(email.trim());
}

/** Validates username (3-20 chars, alphanumeric + underscores / hyphens) */
export function isValidUsername(username: string): boolean {
  const pattern = /^[a-zA-Z0-9_-]{3,20}$/;
  return pattern.test(username.trim());
}
