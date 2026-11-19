import { onRequest } from "firebase-functions/v2/https";
import { buildHealthResponse } from "./health.js";

export const health = onRequest({ region: "asia-northeast3" }, (_req, res) => {
  res.json(buildHealthResponse());
});
