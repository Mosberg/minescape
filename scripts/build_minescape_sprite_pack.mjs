import { spawnSync } from "node:child_process";
import {
  copyFile,
  mkdir,
  mkdtemp,
  readFile,
  readdir,
  realpath,
  rename,
  rm,
  stat,
  writeFile,
} from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

const projectRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const IMAGE_EXTENSIONS = new Set([".png", ".gif"]);
const RESOURCE_PACK_FORMAT = [97, 1];
const CANONICAL_ITEM_ASSETS = new Map([
  ["copper_ore", { id: 436, category: "resources" }],
  ["tin_ore", { id: 438, category: "resources" }],
  ["mithril_ore", { id: 447, category: "resources" }],
  ["adamantite_ore", { id: 449, category: "resources" }],
  ["runite_ore", { id: 451, category: "resources" }],
  ["bronze_bar", { id: 2349, category: "resources" }],
  ["mithril_bar", { id: 2359, category: "resources" }],
  ["adamantite_bar", { id: 2361, category: "resources" }],
  ["runite_bar", { id: 2363, category: "resources" }],
  ["gold_coins", { id: 995, category: "currency" }],
  ["bones", { id: 526, category: "tradeables" }],
  ["big_bones", { id: 532, category: "tradeables" }],
  ["dragon_bones", { id: 536, category: "tradeables" }],
  ["air_rune", { id: 556, category: "runes" }],
  ["fire_rune", { id: 554, category: "runes" }],
  ["mind_rune", { id: 558, category: "runes" }],
  ["nature_rune", { id: 561, category: "runes" }],
  ["law_rune", { id: 563, category: "runes" }],
  ["rune_essence", { id: 1436, category: "resources" }],
  ["guam_seed", { id: 5291, category: "seeds" }],
  ["guam_leaf", { id: 249, category: "tradeables" }],
  ["staff_of_fire", { id: 1387, category: "weapons" }],
  ["raw_shrimp", { id: 317, category: "food" }],
  ["cooked_shrimp", { id: 315, category: "food" }],
  ["raw_lobster", { id: 377, category: "food" }],
  ["cooked_lobster", { id: 379, category: "food" }],
  ["raw_shark", { id: 383, category: "food" }],
  ["cooked_shark", { id: 385, category: "food" }],
  ["bronze_scimitar", { id: 1321, category: "weapons" }],
  ["iron_scimitar", { id: 1323, category: "weapons" }],
  ["steel_scimitar", { id: 1325, category: "weapons" }],
  ["mithril_scimitar", { id: 1329, category: "weapons" }],
  ["adamant_scimitar", { id: 1331, category: "weapons" }],
  ["rune_scimitar", { id: 1333, category: "weapons" }],
  ["dragon_scimitar", { id: 4587, category: "weapons" }],
  ["abyssal_whip", { id: 4151, category: "weapons" }],
  ["bronze_pickaxe", { id: 1265, category: "weapons" }],
  ["rune_pickaxe", { id: 1275, category: "weapons" }],
  ["dragon_pickaxe", { id: 11920, category: "weapons" }],
  ["rune_helmet", { id: 1163, category: "armour" }],
  ["rune_platebody", { id: 1127, category: "armour" }],
  ["rune_platelegs", { id: 1079, category: "armour" }],
  ["rune_boots", { id: 4131, category: "armour" }],
  ["logs", { id: 1511, category: "resources" }],
  ["oak_logs", { id: 1521, category: "resources" }],
  ["willow_logs", { id: 1519, category: "resources" }],
  ["maple_logs", { id: 1517, category: "resources" }],
  ["yew_logs", { id: 1515, category: "resources" }],
  ["magic_logs", { id: 1513, category: "resources" }],
  ["shortbow", { id: 841, category: "weapons" }],
  ["oak_shortbow", { id: 843, category: "weapons" }],
  ["willow_shortbow", { id: 849, category: "weapons" }],
  ["maple_shortbow", { id: 853, category: "weapons" }],
  ["yew_shortbow", { id: 857, category: "weapons" }],
  ["magic_shortbow", { id: 861, category: "weapons" }],
  ["longbow", { id: 839, category: "weapons" }],
  ["oak_longbow", { id: 845, category: "weapons" }],
  ["willow_longbow", { id: 847, category: "weapons" }],
  ["maple_longbow", { id: 851, category: "weapons" }],
  ["yew_longbow", { id: 855, category: "weapons" }],
  ["magic_longbow", { id: 859, category: "weapons" }],
  ["arrow_shafts", { id: 52, category: "ammo" }],
  ["feathers", { id: 314, category: "tradeables" }],
  ["bronze_arrows", { id: 882, category: "ammo" }],
  ["iron_arrows", { id: 884, category: "ammo" }],
  ["steel_arrows", { id: 886, category: "ammo" }],
  ["mithril_arrows", { id: 888, category: "ammo" }],
  ["adamant_arrows", { id: 890, category: "ammo" }],
  ["rune_arrows", { id: 892, category: "ammo" }],
  ["bow_string", { id: 1777, category: "jewellery" }],
]);
const BOW_ITEM_IDS = new Set([
  "shortbow", "oak_shortbow", "willow_shortbow", "maple_shortbow", "yew_shortbow", "magic_shortbow",
  "longbow", "oak_longbow", "willow_longbow", "maple_longbow", "yew_longbow", "magic_longbow",
]);
const HANDHELD_ITEM_IDS = new Set([
  "bronze_scimitar", "iron_scimitar", "steel_scimitar", "mithril_scimitar",
  "adamant_scimitar", "rune_scimitar", "dragon_scimitar", "abyssal_whip",
  "bronze_pickaxe", "rune_pickaxe", "dragon_pickaxe", "staff_of_fire",
]);

function parseArguments(args) {
  const options = {
    assets: null,
    alignedItems: path.join(projectRoot, "assets", "canvas_resized_aligned_item"),
    alignedGui: path.join(projectRoot, "assets", "canvas_resized_aligned_gui"),
    output: null,
  };
  for (let index = 0; index < args.length; index += 1) {
    const option = args[index];
    if (!["--assets", "--aligned-items", "--aligned-gui", "--output"].includes(option)) {
      throw new Error(`Unknown option: ${option}`);
    }

    const value = args[index + 1];
    if (!value || value.startsWith("--")) {
      throw new Error(`Expected a path after ${option}.`);
    }
    const optionKey = {
      "--assets": "assets",
      "--aligned-items": "alignedItems",
      "--aligned-gui": "alignedGui",
      "--output": "output",
    }[option];
    options[optionKey] = path.resolve(value);
    index += 1;
  }

  if (!options.output) {
    throw new Error("Specify an external output folder with --output.");
  }
  return options;
}

function isWithin(parent, candidate) {
  const relative = path.relative(parent, candidate);
  return relative === "" || (!relative.startsWith(`..${path.sep}`) && relative !== ".." && !path.isAbsolute(relative));
}

function normalizeName(value) {
  return value
    .normalize("NFKD")
    .replace(/\p{Diacritic}/gu, "")
    .toLowerCase()
    .replace(/[^a-z0-9]/g, "");
}

function safePathPart(value) {
  const part = value.toLowerCase().replace(/[^a-z0-9_-]+/g, "-").replace(/^-+|-+$/g, "");
  if (!part) {
    throw new Error(`Cannot make a safe resource path from "${value}".`);
  }
  return part;
}

function safeResourceName(value) {
  const name = value.toLowerCase().replace(/[^a-z0-9_.-]+/g, "-").replace(/^-+|-+$/g, "");
  if (!name) {
    throw new Error(`Cannot make a safe Minecraft resource name from "${value}".`);
  }
  return name;
}

function imageStem(filename) {
  return path.basename(filename, path.extname(filename));
}

async function loadAssetEntries(assetRoot) {
  const folders = await readdir(assetRoot, { withFileTypes: true });
  const manifests = [];
  for (const folder of folders.filter((entry) => entry.isDirectory()).sort((a, b) => a.name.localeCompare(b.name))) {
    const manifestPath = path.join(assetRoot, folder.name, "_manifest.json");
    let manifest;
    try {
      manifest = JSON.parse(await readFile(manifestPath, "utf8"));
    } catch (error) {
      if (error.code === "ENOENT") {
        continue;
      }
      throw new Error(`Could not read ${manifestPath}: ${error.message}`);
    }

    if (!Array.isArray(manifest)) {
      throw new Error(`${manifestPath} must contain a JSON array.`);
    }

    const files = (await readdir(path.dirname(manifestPath), { withFileTypes: true }))
      .filter((entry) => entry.isFile() && IMAGE_EXTENSIONS.has(path.extname(entry.name).toLowerCase()))
      .map((entry) => entry.name)
      .sort((a, b) => a.localeCompare(b));
    const usedFiles = new Set();

    for (const item of manifest) {
      if (typeof item.name !== "string" || typeof item.key !== "string") {
        throw new Error(`Invalid manifest entry in ${manifestPath}: each entry needs a name and key.`);
      }

      const expectedName = normalizeName(item.name);
      const idPrefix = item.id == null ? null : `${item.id}-`;
      const matches = files.filter((filename) => {
        const stem = imageStem(filename);
        if (idPrefix !== null && !stem.startsWith(idPrefix)) {
          return false;
        }
        return normalizeName(idPrefix === null ? stem : stem.slice(idPrefix.length)) === expectedName;
      });

      if (matches.length !== 1) {
        throw new Error(
          `${manifestPath}: expected one local image for "${item.name}" (${item.key}), found ${matches.length}.`,
        );
      }
      if (usedFiles.has(matches[0])) {
        throw new Error(`${manifestPath}: multiple entries resolve to ${matches[0]}.`);
      }
      usedFiles.add(matches[0]);

      const key = safePathPart(item.key);
      manifests.push({
        key: item.key,
        id: item.id ?? null,
        name: item.name,
        category: item.category || folder.name,
        categoryId: folder.name,
        tags: Array.isArray(item.tags) ? item.tags : [],
        sourcePath: path.join(assetRoot, folder.name, matches[0]),
        sourceName: matches[0],
        texturePath: `sprites/${safePathPart(folder.name)}/${key}`,
      });
    }

    const unused = files.filter((filename) => !usedFiles.has(filename));
    if (unused.length > 0) {
      throw new Error(`${manifestPath}: ${unused.length} local image(s) are not represented in the manifest.`);
    }
  }

  if (manifests.length === 0) {
    throw new Error(`No image manifests were found under ${assetRoot}.`);
  }

  const texturePaths = new Set();
  for (const entry of manifests) {
    if (texturePaths.has(entry.texturePath)) {
      throw new Error(`Duplicate resource path: ${entry.texturePath}`);
    }
    texturePaths.add(entry.texturePath);
  }

  return manifests.sort((a, b) =>
    a.category.localeCompare(b.category) || a.name.localeCompare(b.name) || String(a.id).localeCompare(String(b.id)));
}

async function listFilesRecursively(directory) {
  const files = [];
  for (const entry of (await readdir(directory, { withFileTypes: true }))
    .sort((left, right) => left.name.localeCompare(right.name))) {
    const entryPath = path.join(directory, entry.name);
    if (entry.isDirectory()) {
      files.push(...await listFilesRecursively(entryPath));
    } else if (entry.isFile()) {
      files.push(entryPath);
    }
  }
  return files;
}

function displayName(value) {
  return value.replace(/[_-]+/g, " ").replace(/\s+/g, " ").trim();
}

function displayCategory(value) {
  return displayName(value).replace(/\b[a-z]/g, (letter) => letter.toUpperCase());
}

async function loadAlignedAssetEntries(assetRoot, alignedItemRoot, alignedGuiRoot) {
  const itemTextureRoot = path.join(
    alignedItemRoot, "assets", "minescape", "textures", "item",
  );
  const itemDefinitionRoot = path.join(alignedItemRoot, "assets", "minescape", "items");
  const itemModelRoot = path.join(alignedItemRoot, "assets", "minescape", "models", "item");
  const guiTextureRoot = path.join(
    alignedGuiRoot, "assets", "minescape", "textures", "gui",
  );
  const [itemFiles, guiFiles, sourceItemFiles, sourceGuiFiles] = await Promise.all([
    listFilesRecursively(itemTextureRoot),
    listFilesRecursively(guiTextureRoot),
    listFilesRecursively(path.join(assetRoot, "items")),
    listFilesRecursively(path.join(assetRoot, "gui")),
  ]);
  const isPng = (filename) => path.extname(filename).toLowerCase() === ".png";

  const itemMetadata = new Map();
  for (const sourcePath of sourceItemFiles.filter((file) => isPng(file))) {
    const relative = path.relative(path.join(assetRoot, "items"), sourcePath);
    const categoryId = relative.split(path.sep)[0];
    const match = /^(\d+)-(.+)$/.exec(imageStem(sourcePath));
    if (!match) {
      continue;
    }
    if (itemMetadata.has(match[1])) {
      throw new Error(`Multiple source item images use cache ID ${match[1]}.`);
    }
    itemMetadata.set(match[1], {
      categoryId,
      name: displayName(match[2]),
    });
  }

  const guiMetadata = new Map();
  for (const sourcePath of sourceGuiFiles.filter((file) => isPng(file))) {
    const relative = path.relative(path.join(assetRoot, "gui"), sourcePath);
    const [categoryId] = relative.split(path.sep);
    const normalizedName = normalizeName(imageStem(sourcePath));
    const matches = guiMetadata.get(normalizedName) || [];
    matches.push({
      categoryId,
      name: displayName(imageStem(sourcePath)),
    });
    guiMetadata.set(normalizedName, matches);
  }

  if (itemFiles.filter((file) => isPng(file)).length === 0) {
    throw new Error(`No aligned item PNG files were found in ${itemTextureRoot}.`);
  }
  if (guiFiles.filter((file) => isPng(file)).length === 0) {
    throw new Error(`No aligned GUI PNG files were found in ${guiTextureRoot}.`);
  }

  const entries = [];
  const texturePaths = new Set();
  for (const sourcePath of [...itemFiles, ...guiFiles].filter((file) => isPng(file))) {
    const stem = imageStem(sourcePath);
    const isGui = isWithin(guiTextureRoot, sourcePath);
    const idMatch = isGui ? null : /^(\d+)-(.+)$/.exec(stem);
    const metadata = isGui
      ? guiMetadata.get(normalizeName(stem))?.[0]
      : itemMetadata.get(idMatch?.[1]);
    if (isGui && (!metadata || guiMetadata.get(normalizeName(stem)).length !== 1)) {
      throw new Error(`Could not map aligned GUI icon "${stem}" to one source category.`);
    }

    const resourceKey = safeResourceName(stem);
    if (resourceKey !== stem) {
      throw new Error(`Aligned resource name is not Minecraft-safe: ${stem}`);
    }
    const categoryId = metadata?.categoryId || (isGui ? "gui" : "items");
    const texturePath = `${isGui ? "gui" : "item"}/${resourceKey}`;
    if (texturePaths.has(texturePath)) {
      throw new Error(`Duplicate aligned resource path: ${texturePath}`);
    }
    texturePaths.add(texturePath);

    const entry = {
      key: resourceKey,
      id: idMatch ? Number(idMatch[1]) : null,
      name: metadata?.name || displayName(idMatch?.[2] || stem),
      category: displayCategory(categoryId),
      categoryId,
      tags: idMatch ? [idMatch[1], categoryId] : [categoryId],
      sourcePath,
      sourceName: path.basename(sourcePath),
      texturePath,
    };

    if (!isGui) {
      const itemDefinitionPath = path.join(itemDefinitionRoot, `${stem}.json`);
      const itemModelPath = path.join(itemModelRoot, `${stem}.json`);
      let itemDefinition;
      let itemModel;
      try {
        [itemDefinition, itemModel] = await Promise.all([
          readFile(itemDefinitionPath, "utf8").then(JSON.parse),
          readFile(itemModelPath, "utf8").then(JSON.parse),
        ]);
      } catch (error) {
        throw new Error(`Missing or invalid aligned item model for "${stem}": ${error.message}`);
      }
      const modelId = `minescape:item/${stem}`;
      if (
        itemDefinition.model?.type !== "minecraft:model"
        || itemDefinition.model.model !== modelId
        || itemModel.textures?.layer0 !== modelId
      ) {
        throw new Error(`Aligned item model JSON does not reference its texture: ${stem}.`);
      }
      entry.itemDefinitionSourcePath = itemDefinitionPath;
      entry.itemModelSourcePath = itemModelPath;
    }
    entries.push(entry);
  }

  return entries.sort((left, right) =>
    left.category.localeCompare(right.category)
    || left.name.localeCompare(right.name)
    || String(left.id).localeCompare(String(right.id)));
}

async function findItemOverrides(entries) {
  const modelRoot = path.join(
    projectRoot,
    "common",
    "src",
    "main",
    "resources",
    "assets",
    "minescape",
    "models",
    "item",
  );
  const overrides = [];
  const missing = [];

  for (const [itemId, mapping] of CANONICAL_ITEM_ASSETS) {
    const matches = entries.filter((entry) => String(entry.id) === String(mapping.id));
    if (matches.length === 0) {
      missing.push({
        itemId,
        assetId: mapping.id,
        categoryId: mapping.category,
        reason: "No aligned source image exists for this cache ID.",
      });
      continue;
    }
    if (matches.length !== 1) {
      throw new Error(
        `Expected one aligned image for MineScape item "${itemId}" (asset ID ${mapping.id}), found ${matches.length}.`,
      );
    }

    const asset = matches[0];
    if (asset.categoryId !== mapping.category) {
      throw new Error(
        `Asset ID ${mapping.id} for "${itemId}" is in "${asset.categoryId}", expected "${mapping.category}".`,
      );
    }

    let hasCustomModel = false;
    try {
      const model = JSON.parse(await readFile(path.join(modelRoot, `${itemId}.json`), "utf8"));
      hasCustomModel = model.textures?.layer0 === `minescape:item/${itemId}`;
    } catch (error) {
      if (error.code !== "ENOENT") {
        throw error;
      }
    }

    overrides.push({
      itemId,
      assetId: mapping.id,
      assetName: asset.name,
      categoryId: asset.categoryId,
      texturePath: asset.texturePath,
      modelOverride: !hasCustomModel && !BOW_ITEM_IDS.has(itemId),
    });
  }
  return { overrides, missing };
}

function itemDefinition(modelPath) {
  return {
    model: {
      type: "minecraft:model",
      model: modelPath,
    },
  };
}

function itemModel(itemId) {
  return {
    parent: HANDHELD_ITEM_IDS.has(itemId) ? "minecraft:item/handheld" : "minecraft:item/generated",
    textures: {
      layer0: `minescape:item/${itemId}`,
    },
  };
}

async function runGifConverter(gifMappings) {
  if (gifMappings.length === 0) {
    return;
  }

  const tempDirectory = await mkdtemp(path.join(os.tmpdir(), "minescape-sprite-pack-"));
  const mappingPath = path.join(tempDirectory, "conversions.tsv");
  try {
    await writeFile(
      mappingPath,
      `${gifMappings.map(({ source, target }) => `${source}\t${target}`).join("\n")}\n`,
      "utf8",
    );
    const java = process.env.JAVA_HOME
      ? path.join(process.env.JAVA_HOME, "bin", process.platform === "win32" ? "java.exe" : "java")
      : process.platform === "win32" ? "java.exe" : "java";
    const helperPath = path.join(projectRoot, "scripts", "GifFirstFrame.java");
    const result = spawnSync(java, [helperPath, mappingPath], { encoding: "utf8", windowsHide: true });
    if (result.error) {
      throw result.error;
    }
    if (result.status !== 0) {
      throw new Error(result.stderr || `GIF conversion exited with status ${result.status}.`);
    }
  } finally {
    await rm(tempDirectory, { recursive: true, force: true });
  }
}

async function buildPack({ assets, alignedItems, alignedGui, output }) {
  const assetRoot = path.join(projectRoot, "assets");
  const alignedItemRoot = assets ? null : await realpath(alignedItems);
  const alignedGuiRoot = assets ? null : await realpath(alignedGui);
  const outputParentPath = path.dirname(output);
  if (isWithin(projectRoot, output) || isWithin(projectRoot, outputParentPath)) {
    throw new Error("The generated resource pack must be outside the MineScape project folder.");
  }
  await mkdir(outputParentPath, { recursive: true });
  const outputParent = await realpath(outputParentPath);
  if (isWithin(projectRoot, outputParent)) {
    throw new Error("The generated resource pack must be outside the MineScape project folder.");
  }
  try {
    await stat(output);
    throw new Error(`Output already exists: ${output}. Remove it manually or choose a new folder.`);
  } catch (error) {
    if (error.code !== "ENOENT") {
      throw error;
    }
  }

  const entries = assets
    ? await loadAssetEntries(await realpath(assets))
    : await loadAlignedAssetEntries(assetRoot, alignedItemRoot, alignedGuiRoot);
  const { overrides, missing } = await findItemOverrides(entries);
  const stagePath = await mkdtemp(path.join(outputParent, ".minescape-sprite-pack-"));
  const gifMappings = [];
  const catalogEntries = [];

  try {
    const spriteDirectories = new Set(entries.map((entry) =>
      path.join(stagePath, "assets", "minescape", "textures", path.dirname(entry.texturePath))));
    for (const directory of spriteDirectories) {
      await mkdir(directory, { recursive: true });
    }
    const itemDefinitionDirectory = path.join(stagePath, "assets", "minescape", "items");
    const itemModelDirectory = path.join(stagePath, "assets", "minescape", "models", "item");
    await mkdir(itemDefinitionDirectory, { recursive: true });
    await mkdir(itemModelDirectory, { recursive: true });

    for (const entry of entries) {
      const extension = path.extname(entry.sourceName).toLowerCase();
      const target = path.join(
        stagePath,
        "assets",
        "minescape",
        "textures",
        `${entry.texturePath}.png`,
      );
      if (extension === ".gif") {
        gifMappings.push({ source: entry.sourcePath, target });
      } else {
        await copyFile(entry.sourcePath, target);
      }
      if (entry.itemDefinitionSourcePath && entry.itemModelSourcePath) {
        await copyFile(
          entry.itemDefinitionSourcePath,
          path.join(itemDefinitionDirectory, path.basename(entry.itemDefinitionSourcePath)),
        );
        await copyFile(
          entry.itemModelSourcePath,
          path.join(itemModelDirectory, path.basename(entry.itemModelSourcePath)),
        );
      }
      catalogEntries.push({
        key: entry.key,
        id: entry.id,
        name: entry.name,
        category: entry.category,
        categoryId: entry.categoryId,
        tags: entry.tags,
        texturePath: entry.texturePath,
      });
    }

    await runGifConverter(gifMappings);

    const itemTextureDirectory = path.join(stagePath, "assets", "minescape", "textures", "item");
    await mkdir(itemTextureDirectory, { recursive: true });
    for (const override of overrides) {
      const texture = path.join(
        stagePath,
        "assets",
        "minescape",
        "textures",
        `${override.texturePath}.png`,
      );
      await copyFile(texture, path.join(itemTextureDirectory, `${override.itemId}.png`));
      if (override.modelOverride) {
        await writeFile(
          path.join(itemDefinitionDirectory, `${override.itemId}.json`),
          `${JSON.stringify(itemDefinition(`minescape:item/${override.itemId}`), null, 2)}\n`,
          "utf8",
        );
        await writeFile(
          path.join(itemModelDirectory, `${override.itemId}.json`),
          `${JSON.stringify(itemModel(override.itemId), null, 2)}\n`,
          "utf8",
        );
      }
    }

    const packMetadata = {
      pack: {
        description: "MineScape local sprite cache (26.3; private use)",
        min_format: RESOURCE_PACK_FORMAT,
        max_format: RESOURCE_PACK_FORMAT,
      },
    };
    await mkdir(path.join(stagePath, "assets", "minescape"), { recursive: true });
    await writeFile(path.join(stagePath, "pack.mcmeta"), `${JSON.stringify(packMetadata, null, 2)}\n`, "utf8");
    await writeFile(
      path.join(stagePath, "assets", "minescape", "sprite_catalog.json"),
      `${JSON.stringify({ version: 1, assets: catalogEntries }, null, 2)}\n`,
      "utf8",
    );
    await writeFile(
      path.join(stagePath, "assets", "minescape", "item_sprite_overrides.json"),
      `${JSON.stringify(overrides, null, 2)}\n`,
      "utf8",
    );
    await writeFile(
      path.join(stagePath, "assets", "minescape", "missing_item_sprites.json"),
      `${JSON.stringify(missing, null, 2)}\n`,
      "utf8",
    );
    await rename(stagePath, output);
  } catch (error) {
    await rm(stagePath, { recursive: true, force: true });
    throw error;
  }

  console.log(`Created private pack: ${output}`);
  console.log(`Catalogued ${entries.length.toLocaleString()} images; converted ${gifMappings.length} GIFs to PNG.`);
  console.log(
    `Mapped ${overrides.length} canonical item sprites; generated ${overrides.filter((entry) => entry.modelOverride).length} item models. Bow pull models stay native.`,
  );
  if (missing.length > 0) {
    console.warn(`No aligned source image exists for ${missing.length} registered item sprite mapping(s); see missing_item_sprites.json.`);
  }
  console.log("The source images and generated pack are not part of the mod or repository.");
}

try {
  await buildPack(parseArguments(process.argv.slice(2)));
} catch (error) {
  console.error(error.message);
  process.exitCode = 1;
}
