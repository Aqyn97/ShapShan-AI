// Preserve upstream notices for the locked frontend production dependency graph.
import { readFile, readdir, writeFile } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import path from "node:path";
const root = fileURLToPath(new URL("../", import.meta.url));
const lock = JSON.parse(
  await readFile(path.join(root, "package-lock.json"), "utf8"),
);
const sections = [
  "ShapShan AI — third-party frontend notices",
  "These notices apply only to the named third-party components. No license for original ShapShan code or editorial content is granted by this file.",
  "Inventory: non-development entries in frontend/package-lock.json. Some entries provide types only and are included for completeness. Upstream notice text is preserved verbatim.",
];
for (const [relative, entry] of Object.entries(lock.packages).sort(
  ([a], [b]) => (a < b ? -1 : a > b ? 1 : 0),
)) {
  if (!relative || entry.dev) continue;
  if (
    !relative.startsWith("node_modules/") ||
    relative.split("/").includes("..")
  )
    throw new Error("Unexpected dependency path");
  const folder = path.join(root, relative);
  const pkg = JSON.parse(
    await readFile(path.join(folder, "package.json"), "utf8"),
  );
  if (pkg.version !== entry.version)
    throw new Error("Installed dependency differs from lock: " + relative);
  const notices = (await readdir(folder))
    .filter((name) => /^(licen[sc]e|notice|copying)(\.|$)/i.test(name))
    .sort();
  if (!notices.length) throw new Error("Missing upstream notice: " + relative);
  sections.push(
    `${pkg.name}@${entry.version} (${entry.license ?? pkg.license ?? "see upstream notice"})`,
  );
  for (const name of notices)
    sections.push(
      name + "\n\n" + (await readFile(path.join(folder, name), "utf8")),
    );
}
const expected =
  sections.join("\n\n" + "=".repeat(72) + "\n\n") +
  "\n" +
  "=".repeat(72) +
  "\nEnd of third-party frontend notices.\n";
const destination = path.join(root, "public", "THIRD_PARTY_LICENSES.txt");
if (process.argv.slice(2).includes("--write")) {
  await writeFile(destination, expected);
  console.log(
    "Frontend upstream notices written; review the diff before publication.",
  );
} else {
  const actual = await readFile(destination, "utf8");
  if (actual !== expected)
    throw new Error(
      "Frontend notices differ from locked dependencies. Run npm run notices:write, then review the diff.",
    );
  console.log("Locked frontend upstream notices verified.");
}
