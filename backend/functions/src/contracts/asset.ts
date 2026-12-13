// contracts/schemas/asset.schema.json (schemaVersion 2) 의 TypeScript 표현 (ADR-0006: 스키마가 단일 출처)
import { DEVICE_ID } from "./device.js";
import { ContractError } from "./errors.js";

export type MediaType = "image" | "video";
export type MimeType = "image/jpeg" | "image/heic" | "image/png" | "image/webp" | "video/mp4" | "video/quicktime";

export interface Asset {
  schemaVersion: typeof SCHEMA_VERSION;
  sha256: string;
  sourceDeviceId: string;
  mediaType: MediaType;
  mimeType: MimeType;
  byteSize: number;
  capturedAt: string;
}

// v1은 받지 않는다 (운영 데이터 없음, refined-prd OOS-12)
const SCHEMA_VERSION = 2;
const SHA256 = /^[a-f0-9]{64}$/;
const MEDIA_TYPES: readonly unknown[] = ["image", "video"] satisfies MediaType[];
const MIME_TYPES: readonly unknown[] = [
  "image/jpeg",
  "image/heic",
  "image/png",
  "image/webp",
  "video/mp4",
  "video/quicktime",
] satisfies MimeType[];
const KEYS = new Set(["schemaVersion", "sha256", "sourceDeviceId", "mediaType", "mimeType", "byteSize", "capturedAt"]);

// SHARED-CANDIDATE: 검증(date-time). 사유: Device.createdAt도 같은 형식이지만 Device 동작은 이번 범위에서 바꾸지 않는다 (OOS-2).
// RFC 3339 date-time: 구분자 T, 시간대(Z 또는 ±hh:mm) 필수, 소수점 초 허용. 대소문자 t/z 허용 (RFC 3339 5.6 NOTE).
const RFC3339_DATE_TIME = /^(\d{4})-(\d{2})-(\d{2})[Tt](\d{2}):(\d{2}):(\d{2})(\.\d+)?([Zz]|[+-](\d{2}):(\d{2}))$/;

const isMediaType = (v: unknown): v is MediaType => MEDIA_TYPES.includes(v);
const isMimeType = (v: unknown): v is MimeType => MIME_TYPES.includes(v);

function isLeapYear(year: number): boolean {
  return (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0;
}

function daysInMonth(year: number, month: number): number {
  if (month === 2) return isLeapYear(year) ? 29 : 28;
  return [4, 6, 9, 11].includes(month) ? 30 : 31;
}

function isRfc3339DateTime(value: string): boolean {
  const m = RFC3339_DATE_TIME.exec(value);
  if (m === null) return false;
  const [year, month, day, hour, minute, second] = m.slice(1, 7).map(Number) as [
    number,
    number,
    number,
    number,
    number,
    number,
  ];
  if (month < 1 || month > 12 || day < 1 || day > daysInMonth(year, month)) return false;
  // 초 60은 윤초 (RFC 3339 5.7)
  if (hour > 23 || minute > 59 || second > 60) return false;
  const offsetHour = m[9] === undefined ? 0 : Number(m[9]);
  const offsetMinute = m[10] === undefined ? 0 : Number(m[10]);
  return offsetHour <= 23 && offsetMinute <= 59;
}

export function parseAsset(input: unknown): Asset {
  if (typeof input !== "object" || input === null) throw new ContractError("asset must be an object");
  const o = input as Record<string, unknown>;
  for (const k of Object.keys(o)) if (!KEYS.has(k)) throw new ContractError(`unknown field: ${k}`);
  if (o.schemaVersion !== SCHEMA_VERSION) throw new ContractError("unsupported schemaVersion");
  if (typeof o.sha256 !== "string" || !SHA256.test(o.sha256)) throw new ContractError("invalid sha256");
  if (typeof o.sourceDeviceId !== "string" || !DEVICE_ID.test(o.sourceDeviceId)) {
    throw new ContractError("invalid sourceDeviceId");
  }
  if (!isMediaType(o.mediaType)) throw new ContractError("invalid mediaType");
  if (!isMimeType(o.mimeType)) throw new ContractError("invalid mimeType");
  if (typeof o.byteSize !== "number" || !Number.isSafeInteger(o.byteSize) || o.byteSize < 1) {
    throw new ContractError("invalid byteSize");
  }
  if (typeof o.capturedAt !== "string" || !isRfc3339DateTime(o.capturedAt)) {
    throw new ContractError("invalid capturedAt");
  }
  return {
    schemaVersion: SCHEMA_VERSION,
    sha256: o.sha256,
    sourceDeviceId: o.sourceDeviceId,
    mediaType: o.mediaType,
    mimeType: o.mimeType,
    byteSize: o.byteSize,
    capturedAt: o.capturedAt,
  };
}
