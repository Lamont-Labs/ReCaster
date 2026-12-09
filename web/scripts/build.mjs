import { copyFile, cp, mkdir, rm, stat, writeFile } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import path from "node:path";
import { SPELLS } from "../src/spell-catalog.js";

const webRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(webRoot, "..");
const output = path.join(webRoot, "dist");
const movementGuideSource = path.join(repoRoot, "app", "src", "main", "assets", "movement-guides");
const androidArtSource = path.join(repoRoot, "app", "src", "main", "res", "drawable-nodpi");
const androidArtOutput = path.join(output, "assets", "android-art");
const androidArtCommit = "b6815dfdacc9e69a4e1dd1cf4fe5b0af02971cdc";
const slug = (name) => name.toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "");
const androidArtFiles = [
  ...SPELLS.map((spell) => `art_${slug(spell.name)}.webp`),
  "art_hd_lumos.webp",
  "art_hd_expelliarmus.webp",
];

async function copyAndroidArt(fileName) {
  const destination = path.join(androidArtOutput, fileName);
  const source = path.join(androidArtSource, fileName);
  try {
    await copyFile(source, destination);
    return;
  } catch (error) {
    if (error.code !== "ENOENT") throw error;
  }

  const url = `https://raw.githubusercontent.com/Lamont-Labs/ReCaster/${androidArtCommit}/app/src/main/res/drawable-nodpi/${fileName}`;
  const response = await fetch(url);
  if (!response.ok) throw new Error(`Could not retrieve required Android artwork ${fileName}: HTTP ${response.status}`);
  const contentType = response.headers.get("content-type") || "";
  if (!contentType.includes("image/webp")) throw new Error(`Unexpected response for Android artwork ${fileName}: ${contentType || "missing content type"}`);
  const bytes = Buffer.from(await response.arrayBuffer());
  if (bytes.length < 100 || bytes.length > 2_000_000) throw new Error(`Invalid Android artwork size for ${fileName}: ${bytes.length}`);
  await writeFile(destination, bytes);
}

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
await mkdir(androidArtOutput, { recursive: true });
await Promise.all([
  cp(path.join(webRoot, "index.html"), path.join(output, "index.html")),
  cp(path.join(webRoot, "styles.css"), path.join(output, "styles.css")),
  cp(path.join(webRoot, "recaster-mark.svg"), path.join(output, "recaster-mark.svg")),
  cp(path.join(webRoot, "src"), path.join(output, "src"), { recursive: true }),
  cp(movementGuideSource, path.join(output, "assets", "movement-guides"), { recursive: true }),
  ...androidArtFiles.map(copyAndroidArt),
]);
console.log(`Built ReCaster Web into ${path.relative(process.cwd(), output)}`);
