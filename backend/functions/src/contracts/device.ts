// contracts/schemas/device.schema.json 의 TypeScript 표현 (ADR-0006: 스키마가 단일 출처)
export type Platform = "android" | "ios";

export interface Device {
  schemaVersion: 1;
  deviceId: string;
  platform: Platform;
  displayName: string;
  appVersion?: string;
  createdAt: string;
}

const DEVICE_ID = /^[A-Za-z0-9_-]{8,64}$/;
const KEYS = new Set(["schemaVersion", "deviceId", "platform", "displayName", "appVersion", "createdAt"]);

export class ContractError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "ContractError";
  }
}

export function parseDevice(input: unknown): Device {
  if (typeof input !== "object" || input === null) throw new ContractError("device must be an object");
  const o = input as Record<string, unknown>;
  for (const k of Object.keys(o)) if (!KEYS.has(k)) throw new ContractError(`unknown field: ${k}`);
  if (o.schemaVersion !== 1) throw new ContractError("unsupported schemaVersion");
  if (typeof o.deviceId !== "string" || !DEVICE_ID.test(o.deviceId)) throw new ContractError("invalid deviceId");
  if (o.platform !== "android" && o.platform !== "ios") throw new ContractError("invalid platform");
  if (typeof o.displayName !== "string" || o.displayName.length < 1 || o.displayName.length > 64) {
    throw new ContractError("invalid displayName");
  }
  if (o.appVersion !== undefined && (typeof o.appVersion !== "string" || o.appVersion.length > 32)) {
    throw new ContractError("invalid appVersion");
  }
  if (typeof o.createdAt !== "string" || Number.isNaN(Date.parse(o.createdAt))) {
    throw new ContractError("invalid createdAt");
  }
  const device: Device = {
    schemaVersion: 1,
    deviceId: o.deviceId,
    platform: o.platform,
    displayName: o.displayName,
    createdAt: o.createdAt,
  };
  if (o.appVersion !== undefined) device.appVersion = o.appVersion;
  return device;
}
