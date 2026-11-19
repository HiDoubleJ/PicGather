import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { ContractError, parseDevice } from "../../src/contracts/device.js";

const fixtureDir = join(import.meta.dirname, "../../../../contracts/fixtures/device");
const fixtures = readdirSync(fixtureDir).filter((f) => f.endsWith(".json"));

describe("Device contract", () => {
  it("has fixtures", () => {
    expect(fixtures.length).toBeGreaterThan(0);
  });

  it.each(fixtures)("round-trips %s", (file) => {
    const raw: unknown = JSON.parse(readFileSync(join(fixtureDir, file), "utf8"));
    expect(JSON.parse(JSON.stringify(parseDevice(raw)))).toEqual(raw);
  });

  it("rejects unknown fields", () => {
    const raw: unknown = JSON.parse(readFileSync(join(fixtureDir, fixtures[0] ?? ""), "utf8"));
    expect(() => parseDevice({ ...(raw as object), extra: true })).toThrow(ContractError);
  });
});
