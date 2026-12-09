import { cp, mkdir, rm, stat } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import path from "node:path";

const webRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(webRoot, "..");
const output = path.join(webRoot, "dist");
const movementGuideSource = path.join(repoRoot, "app", "src", "main", "assets", "movement-guides");

async function requireFile(filePath) {
  try {
    await stat(filePath);
  } catch {
    throw new Error(`Required web app file is missing: ${path.relative(webRoot, filePath)}`);
  }
}

await Promise.all([
  requireFile(path.join(webRoot, "index.html")),
  requireFile(path.join(webRoot, "styles.css")),
  requireFile(path.join(webRoot, "recaster-mark.svg")),
  requireFile(path.join(webRoot, "src", "app.js")),
  requireFile(path.join(webRoot, "src", "ui.js")),
]);
await rm(output, { recursive: true, force: true });
await mkdir(output, { recursive: true });
await Promise.all([
  cp(path.join(webRoot, "index.html"), path.join(output, "index.html")),
  cp(path.join(webRoot, "styles.css"), path.join(output, "styles.css")),
  cp(path.join(webRoot, "recaster-mark.svg"), path.join(output, "recaster-mark.svg")),
  cp(path.join(webRoot, "src"), path.join(output, "src"), { recursive: true }),
  cp(movementGuideSource, path.join(output, "assets", "movement-guides"), { recursive: true }),
]);
console.log(`Built ReCaster Web into ${path.relative(process.cwd(), output)}`);
