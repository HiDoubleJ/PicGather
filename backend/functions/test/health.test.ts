import { describe, expect, it } from "vitest";
import { buildHealthResponse } from "../src/health.js";

describe("health", () => {
  it("returns ok status", () => {
    expect(buildHealthResponse()).toEqual({ status: "ok", service: "picgather-functions" });
  });
});
