import { readFileSync } from "node:fs";
import { join } from "node:path";
import {
  assertFails,
  initializeTestEnvironment,
  type RulesTestEnvironment,
} from "@firebase/rules-unit-testing";
import { doc, getDoc, setDoc, deleteDoc } from "firebase/firestore";
import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";

// M0 규칙: 모든 읽기·쓰기 거부. 컬렉션별 허용 규칙은 M2에서 이 파일에 테스트와 함께 추가한다.
const PROJECT_ID = "demo-picgather";
const rulesPath = join(import.meta.dirname, "../../firestore.rules");

let env: RulesTestEnvironment;

beforeAll(async () => {
  // emulators:exec가 FIRESTORE_EMULATOR_HOST를 설정하므로 host/port는 자동으로 찾는다.
  env = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules: readFileSync(rulesPath, "utf8") },
  });
});

beforeEach(async () => {
  await env.clearFirestore();
});

afterAll(async () => {
  await env.cleanup();
});

describe("firestore.rules (M0 deny-all)", () => {
  const paths = ["users/u1", "users/u1/devices/dev_android_0001", "anything/else"];

  it.each(paths)("denies unauthenticated read of %s", async (path) => {
    const db = env.unauthenticatedContext().firestore();
    await assertFails(getDoc(doc(db, path)));
  });

  it.each(paths)("denies unauthenticated write of %s", async (path) => {
    const db = env.unauthenticatedContext().firestore();
    await assertFails(setDoc(doc(db, path), { x: 1 }));
  });

  it.each(paths)("denies authenticated owner read of %s", async (path) => {
    const db = env.authenticatedContext("u1").firestore();
    await assertFails(getDoc(doc(db, path)));
  });

  it.each(paths)("denies authenticated owner write of %s", async (path) => {
    const db = env.authenticatedContext("u1").firestore();
    await assertFails(setDoc(doc(db, path), { x: 1 }));
  });

  it("denies authenticated delete of an existing document", async () => {
    await env.withSecurityRulesDisabled(async (ctx) => {
      await setDoc(doc(ctx.firestore(), "users/u1"), { seeded: true });
    });
    const db = env.authenticatedContext("u1").firestore();
    await assertFails(deleteDoc(doc(db, "users/u1")));
  });
});
