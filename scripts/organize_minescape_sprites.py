#!/usr/bin/env python3
"""Analyze and organize local MineScape sprite-cache images without a model."""

from __future__ import annotations

import csv
import hashlib
import json
import re
import shutil
from collections import Counter
from pathlib import Path

from PIL import Image, ImageFilter


ROOT = Path(__file__).resolve().parents[1]
SOURCE_ROOT = ROOT / ".assets" / "MineScapeSprites"
OUTPUT_ROOT = SOURCE_ROOT / "Organized"
MANIFEST_PATH = OUTPUT_ROOT / "manifest.csv"
SUMMARY_PATH = OUTPUT_ROOT / "analysis.json"
SCALES = ("1x", "8x")
FILENAME_PATTERN = re.compile(r"(?P<sprite_id>\d+)_(?P<frame>\d+)\.png$")
CSV_FIELDS = (
    "scale",
    "category",
    "organized_path",
    "source_name",
    "sprite_id",
    "frame",
    "width",
    "height",
    "visible_width",
    "visible_height",
    "alpha_class",
    "visible_fraction",
    "palette_size",
    "palette_class",
    "edge_density",
    "dhash",
    "sha256",
)


def aspect_class(width: int, height: int) -> str:
    ratio = width / height
    if ratio >= 1.6:
        return "wide"
    if ratio >= 1.2:
        return "landscape"
    if ratio <= 0.625:
        return "tall"
    if ratio <= 0.83:
        return "portrait"
    return "square"


def palette_class(color_count: int) -> str:
    if color_count <= 32:
        return "limited-palette"
    if color_count <= 128:
        return "medium-palette"
    return "rich-palette"


def analyze_image(path: Path) -> dict[str, object]:
    with Image.open(path) as source:
        width, height = source.size
        image = source.convert("RGBA")
        image.thumbnail((128, 128), Image.Resampling.NEAREST)
        alpha = image.getchannel("A")
        alpha_values = list(alpha.get_flattened_data())
        visible_pixels = sum(value > 0 for value in alpha_values)
        soft_alpha = any(0 < value < 255 for value in alpha_values)
        has_transparency = any(value == 0 for value in alpha_values)
        alpha_class = (
            "soft-alpha"
            if soft_alpha
            else "transparent"
            if has_transparency
            else "opaque"
        )
        visible_box = alpha.getbbox()
        if visible_box is None:
            visible_width = 0
            visible_height = 0
            shape = "empty"
        else:
            visible_width = visible_box[2] - visible_box[0]
            visible_height = visible_box[3] - visible_box[1]
            shape = aspect_class(visible_width, visible_height)

        colors = image.getcolors(maxcolors=16_384)
        color_count = len(colors) if colors is not None else 16_385
        gray = image.convert("RGB").convert("L").resize((9, 8), Image.Resampling.LANCZOS)
        gray_pixels = list(gray.get_flattened_data())
        dhash = 0
        for y in range(8):
            for x in range(8):
                index = y * 9 + x
                dhash = (dhash << 1) | (gray_pixels[index] > gray_pixels[index + 1])

        edge_map = gray.resize((32, 32), Image.Resampling.LANCZOS).filter(ImageFilter.FIND_EDGES)
        edge_histogram = edge_map.histogram()
        edge_pixels = sum(edge_histogram[32:])
        edge_density = edge_pixels / (32 * 32)

    return {
        "width": width,
        "height": height,
        "visible_width": visible_width,
        "visible_height": visible_height,
        "shape": shape,
        "alpha_class": alpha_class,
        "visible_fraction": round(visible_pixels / len(alpha_values), 5),
        "palette_size": color_count,
        "palette_class": palette_class(color_count),
        "edge_density": round(edge_density, 5),
        "dhash": f"{dhash:016x}",
        "sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
    }


def remove_previous_outputs() -> None:
    if not MANIFEST_PATH.exists():
        return
    root = OUTPUT_ROOT.resolve()
    with MANIFEST_PATH.open(newline="", encoding="utf-8") as manifest:
        for row in csv.DictReader(manifest):
            target = (OUTPUT_ROOT / row["organized_path"]).resolve()
            try:
                target.relative_to(root)
            except ValueError as error:
                raise ValueError(f"Refusing to remove path outside organized output: {target}") from error
            if target.is_file():
                target.unlink()


def main() -> None:
    sources: dict[str, list[Path]] = {}
    for scale in SCALES:
        scale_dir = SOURCE_ROOT / scale
        if not scale_dir.is_dir():
            raise FileNotFoundError(f"Missing sprite scale directory: {scale_dir}")
        files = sorted(scale_dir.glob("*.png"), key=lambda path: path.name)
        if not files:
            raise FileNotFoundError(f"No PNG sprites found in {scale_dir}")
        sources[scale] = files

    OUTPUT_ROOT.mkdir(parents=True, exist_ok=True)
    remove_previous_outputs()

    category_counts: Counter[str] = Counter()
    dimensions: Counter[str] = Counter()
    file_hashes: Counter[str] = Counter()
    pair_keys: dict[str, set[str]] = {}
    row_count = 0

    with MANIFEST_PATH.open("w", newline="", encoding="utf-8") as manifest:
        writer = csv.DictWriter(manifest, fieldnames=CSV_FIELDS)
        writer.writeheader()
        for scale, files in sources.items():
            for source_path in files:
                name_match = FILENAME_PATTERN.fullmatch(source_path.name)
                if name_match is None:
                    raise ValueError(f"Unexpected sprite filename: {source_path.name}")
                sprite_id = int(name_match.group("sprite_id"))
                frame = int(name_match.group("frame"))
                features = analyze_image(source_path)
                category = f"{features['shape']}/{features['alpha_class']}"
                target_name = f"sprite-{sprite_id:05d}-frame-{frame:02d}.png"
                relative_target = Path(scale) / category.replace("/", "_") / target_name
                target_path = OUTPUT_ROOT / relative_target
                target_path.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(source_path, target_path)

                writer.writerow(
                    {
                        "scale": scale,
                        "category": category,
                        "organized_path": relative_target.as_posix(),
                        "source_name": source_path.name,
                        "sprite_id": sprite_id,
                        "frame": frame,
                        "width": features["width"],
                        "height": features["height"],
                        "visible_width": features["visible_width"],
                        "visible_height": features["visible_height"],
                        "alpha_class": features["alpha_class"],
                        "visible_fraction": features["visible_fraction"],
                        "palette_size": features["palette_size"],
                        "palette_class": features["palette_class"],
                        "edge_density": features["edge_density"],
                        "dhash": features["dhash"],
                        "sha256": features["sha256"],
                    }
                )
                category_counts[f"{scale}/{category}"] += 1
                dimensions[f"{features['width']}x{features['height']}"] += 1
                file_hashes[str(features["sha256"])] += 1
                pair_keys.setdefault(scale, set()).add(f"{sprite_id}_{frame}")
                row_count += 1

    paired_keys = set.intersection(*(pair_keys[scale] for scale in SCALES))
    summary = {
        "method": "Local pixel analysis only; no vision model or external service used.",
        "source_files": {scale: len(files) for scale, files in sources.items()},
        "analyzed_files": row_count,
        "paired_1x_8x_sprite_frames": len(paired_keys),
        "exact_file_duplicate_groups": sum(count > 1 for count in file_hashes.values()),
        "exact_duplicate_files": sum(count - 1 for count in file_hashes.values() if count > 1),
        "top_dimensions": dimensions.most_common(30),
        "category_counts": dict(sorted(category_counts.items())),
        "category_basis": (
            "Folders use visible-pixel aspect ratio and alpha behavior. "
            "Palette size, edge density, difference hash and SHA-256 are in manifest.csv. "
            "Names preserve the numeric sprite ID and frame; they are not semantic labels."
        ),
    }
    SUMMARY_PATH.write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")
    print(
        f"Analyzed and organized {row_count} images into {OUTPUT_ROOT}; "
        f"{len(paired_keys)} sprite/frame pairs exist at both scales."
    )
    print(f"Manifest: {MANIFEST_PATH}")
    print(f"Summary: {SUMMARY_PATH}")


if __name__ == "__main__":
    main()
