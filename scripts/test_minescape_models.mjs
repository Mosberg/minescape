import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const repoRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const assetsRoot = path.resolve(
  process.argv[2] ?? path.join(repoRoot, "common", "src", "main", "resources", "assets", "minescape")
);
const contentSource = fs.readFileSync(
  path.join(repoRoot, "common", "src", "main", "java", "dev", "mosberg", "minescape", "minescape",
    "content", "ModContent.java"),
  "utf8"
);
const missing = [];

function registeredIds(listName) {
  const match = contentSource.match(new RegExp(`${listName}\\s*=\\s*List\\.of\\(([\\s\\S]*?)\\);`));
  assert.ok(match, `Could not find ${listName} in ModContent.java`);
  return [...match[1].matchAll(/"([a-z0-9_]+)"/g)].map(([, id]) => id);
}

function readJson(relativePath) {
  const absolutePath = path.join(assetsRoot, relativePath);
  try {
    return JSON.parse(fs.readFileSync(absolutePath, "utf8"));
  } catch (error) {
    missing.push(`${relativePath}: ${error.message}`);
    return null;
  }
}

function modelReferences(value, references = new Set()) {
  if (!value || typeof value !== "object") return references;
  if (typeof value.model === "string") {
    references.add(value.model);
  }
  for (const child of Object.values(value)) modelReferences(child, references);
  return references;
}

function modelFile(resourceLocation) {
  const [namespace, modelPath] = resourceLocation.split(":");
  if (namespace !== "minescape" || !modelPath) return null;
  return `models/${modelPath}.json`;
}

function checkModel(resourceLocation) {
  const relativePath = modelFile(resourceLocation);
  if (!relativePath) return;
  const model = readJson(relativePath);
  if (!model) return;
  if (!Array.isArray(model.elements) || model.elements.length === 0) {
    missing.push(`${relativePath}: model has no custom geometry`);
  }
  if (!model.display || typeof model.display !== "object") {
    missing.push(`${relativePath}: model has no display transforms`);
  }
}

const blockIds = registeredIds("ALL_BLOCK_IDS");
const itemIds = registeredIds("ALL_ITEM_IDS");
const blockIdSet = new Set(blockIds);
const referencedBlockModels = new Set();
const referencedItemModels = new Set();

for (const blockId of blockIds) {
  const statePath = `blockstates/${blockId}.json`;
  const state = readJson(statePath);
  if (state) {
    for (const model of modelReferences(state)) {
      referencedBlockModels.add(model);
      checkModel(model);
    }
    if (blockId === "farming_patch") {
      for (let age = 0; age <= 7; age++) {
        if (!state.variants?.[`age=${age}`]) {
          missing.push(`${statePath}: missing age=${age} variant`);
        }
      }
    }
  }
}

for (const itemId of itemIds) {
  const definition = readJson(`items/${itemId}.json`);
  if (!definition) continue;
  for (const model of modelReferences(definition)) {
    referencedItemModels.add(model);
    checkModel(model);
  }
  if (!blockIdSet.has(itemId) && !fs.existsSync(path.join(assetsRoot, `models/item/${itemId}.json`))) {
    missing.push(`models/item/${itemId}.json: no base model for registered item`);
  }
}

if (missing.length > 0) {
  console.error(`Model validation failed (${missing.length} issue(s)):`);
  for (const issue of missing) console.error(`- ${issue}`);
  process.exitCode = 1;
} else {
  console.log(
    `Validated ${itemIds.length} registered items, ${blockIds.length} blocks, ` +
      `${referencedItemModels.size} item models, and ${referencedBlockModels.size} block models.`
  );
}
