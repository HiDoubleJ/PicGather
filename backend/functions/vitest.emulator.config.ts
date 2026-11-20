import { defineConfig } from "vitest/config";

// Firebase Emulator가 필요한 테스트. `npm run test:emulator`로만 실행한다.
export default defineConfig({
  test: {
    include: ["test-emulator/**/*.test.ts"],
    testTimeout: 20_000,
    hookTimeout: 30_000,
    fileParallelism: false,
  },
});
