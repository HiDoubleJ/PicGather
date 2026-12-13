import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { parseAsset } from "../../src/contracts/asset.js";
import { ContractError } from "../../src/contracts/errors.js";

const fixtureDir = join(import.meta.dirname, "../../../../contracts/fixtures/asset");
const fixtures = readdirSync(fixtureDir).filter((f) => f.endsWith(".json"));
const load = (file: string): Record<string, unknown> =>
  JSON.parse(readFileSync(join(fixtureDir, file), "utf8")) as Record<string, unknown>;
const valid = (): Record<string, unknown> => load(fixtures[0] ?? "");

describe("Asset contract", () => {
  it("has fixtures", () => {
    expect(fixtures.length).toBeGreaterThan(0);
  });

  it.each(fixtures)("round-trips %s", (file) => {
    const raw = load(file);
    expect(JSON.parse(JSON.stringify(parseAsset(raw)))).toEqual(raw);
  });

  it.each([
    ["the input is not an object", null],
    ["a field is unknown", { ...valid(), extra: true }],
    ["a required field is missing", { ...valid(), sha256: undefined }],
    ["schemaVersion is 1 (v1 is no longer accepted)", { ...valid(), schemaVersion: 1 }],
    ["schemaVersion is 3", { ...valid(), schemaVersion: 3 }],
    ["sha256 has upper-case hex", { ...valid(), sha256: "A".repeat(64) }],
    ["sha256 is too short", { ...valid(), sha256: "a".repeat(63) }],
    ["sourceDeviceId is too short", { ...valid(), sourceDeviceId: "dev_01" }],
    ["sourceDeviceId has a forbidden character", { ...valid(), sourceDeviceId: "dev android 01" }],
    ["mediaType is outside the enum", { ...valid(), mediaType: "audio" }],
    ["mimeType is outside the enum", { ...valid(), mimeType: "image/gif" }],
    ["byteSize is not an integer", { ...valid(), byteSize: 1.5 }],
    ["byteSize is a string", { ...valid(), byteSize: "100" }],
    ["byteSize is less than 1", { ...valid(), byteSize: 0 }],
    ["byteSize exceeds the safe integer range", { ...valid(), byteSize: Number.MAX_SAFE_INTEGER + 1 }],
    ["capturedAt has no time zone", { ...valid(), capturedAt: "2026-11-18T23:41:07" }],
    ["capturedAt is a date only", { ...valid(), capturedAt: "2026-11-18" }],
    ["capturedAt uses a space separator", { ...valid(), capturedAt: "2026-11-18 23:41:07Z" }],
    ["capturedAt has an impossible date", { ...valid(), capturedAt: "2026-02-30T10:00:00Z" }],
    ["capturedAt has an impossible hour", { ...valid(), capturedAt: "2026-11-18T24:00:00Z" }],
    ["capturedAt has an impossible offset", { ...valid(), capturedAt: "2026-11-18T10:00:00+24:00" }],
  ])("rejects input when %s", (_case, input) => {
    expect(() => parseAsset(input)).toThrow(ContractError);
  });

  it("accepts image/webp (v2)", () => {
    expect(parseAsset({ ...valid(), mimeType: "image/webp" }).mimeType).toBe("image/webp");
  });

  it.each([
    ["a fractional second and offset", "2026-11-18T23:41:07.123456-05:30"],
    ["lower-case separators", "2026-11-18t23:41:07z"],
    ["a leap day", "2028-02-29T00:00:00Z"],
  ])("accepts capturedAt with %s", (_case, capturedAt) => {
    expect(parseAsset({ ...valid(), capturedAt }).capturedAt).toBe(capturedAt);
  });
});
