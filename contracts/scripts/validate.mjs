// contracts/schemas/<name>.schema.json 으로 contracts/fixtures/<name>/*.json 을 검증한다.
import { readdirSync, readFileSync, existsSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import Ajv2020 from "ajv/dist/2020.js";
import addFormats from "ajv-formats";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const ajv = new Ajv2020({ allErrors: true, strict: true });
addFormats(ajv);

let failures = 0;
let checked = 0;
for (const file of readdirSync(join(root, "schemas")).filter((f) => f.endsWith(".schema.json"))) {
  const name = file.replace(".schema.json", "");
  const validate = ajv.compile(JSON.parse(readFileSync(join(root, "schemas", file), "utf8")));
  const dir = join(root, "fixtures", name);
  if (!existsSync(dir) || readdirSync(dir).filter((f) => f.endsWith(".json")).length === 0) {
    console.error(`FAIL ${name}: fixture가 없습니다 (contracts/fixtures/${name}/)`);
    failures++;
    continue;
  }
  for (const fx of readdirSync(dir).filter((f) => f.endsWith(".json"))) {
    checked++;
    const ok = validate(JSON.parse(readFileSync(join(dir, fx), "utf8")));
    if (ok) console.log(`ok   ${name}/${fx}`);
    else {
      failures++;
      console.error(`FAIL ${name}/${fx}`, JSON.stringify(validate.errors));
    }
  }
}
console.log(`${checked} fixture(s) checked, ${failures} failure(s)`);
process.exit(failures === 0 ? 0 : 1);
