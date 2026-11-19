export interface HealthResponse {
  status: "ok";
  service: "picgather-functions";
}

export function buildHealthResponse(): HealthResponse {
  return { status: "ok", service: "picgather-functions" };
}
