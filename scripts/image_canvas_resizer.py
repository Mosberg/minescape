#!/usr/bin/env python3
"""Browse images in a folder and add or crop canvas around selected images."""

from __future__ import annotations

import argparse
import errno
import json
import os
import queue
import re
import shutil
import tempfile
import threading
import tkinter as tk
from pathlib import Path
from tkinter import colorchooser, filedialog, messagebox, ttk

from PIL import Image, ImageOps, ImageTk, UnidentifiedImageError

IMAGE_EXTENSIONS = {".png", ".jpg", ".jpeg", ".webp", ".bmp", ".tif", ".tiff", ".gif"}
ANCHORS = {
    "Top left": (0.0, 0.0),
    "Top center": (0.5, 0.0),
    "Top right": (1.0, 0.0),
    "Center left": (0.0, 0.5),
    "Center": (0.5, 0.5),
    "Center right": (1.0, 0.5),
    "Bottom left": (0.0, 1.0),
    "Bottom center": (0.5, 1.0),
    "Bottom right": (1.0, 1.0),
}
FORMAT_BY_EXTENSION = {
    ".png": "PNG",
    ".jpg": "JPEG",
    ".jpeg": "JPEG",
    ".webp": "WEBP",
    ".bmp": "BMP",
    ".tif": "TIFF",
    ".tiff": "TIFF",
    ".gif": "GIF",
}
OUTPUT_FORMATS = {
    "Keep source": None,
    "PNG": (".png", "PNG"),
    "JPEG": (".jpg", "JPEG"),
    "WebP": (".webp", "WEBP"),
}
RESIZE_MODES = ("Keep pixels", "Fit inside", "Stretch")
CONTENT_HORIZONTAL_ALIGNMENTS = ("Keep", "Left", "Center", "Right")
CONTENT_VERTICAL_ALIGNMENTS = ("Keep", "Top", "Middle", "Bottom")
SCALE_FILTERS = {
    "Nearest neighbor": Image.Resampling.NEAREST,
    "Bilinear": Image.Resampling.BILINEAR,
    "Bicubic": Image.Resampling.BICUBIC,
    "Lanczos": Image.Resampling.LANCZOS,
}
MINECRAFT_EXPORT_MODES = (
    "Off",
    "Item texture",
    "Block texture",
    "Entity texture",
    "GUI texture",
)
MINECRAFT_SIZE_PRESETS = {
    "Custom": None,
    "16 x 16": (16, 16),
    "32 x 32": (32, 32),
    "64 x 64": (64, 64),
    "128 x 128": (128, 128),
}
COLLISION_POLICIES = ("Stop", "Skip existing", "Overwrite", "Numbered copies")
SETTINGS_PATH = Path.home() / ".minescape_image_canvas_resizer.json"
DEFAULT_SETTINGS = {
    "source": str(Path.home()),
    "output": "",
    "recursive": True,
    "width": 64,
    "height": 64,
    "anchor": "Center",
    "content_horizontal": "Keep",
    "content_vertical": "Keep",
    "resize_mode": "Keep pixels",
    "scale_filter": "Lanczos",
    "background": "auto",
    "output_format": "Keep source",
    "quality": 90,
    "collision_policy": "Stop",
    "minecraft_export": "Off",
    "minecraft_namespace": "minescape",
    "minecraft_size": "Custom",
    "generate_model_json": False,
    "thumbnail_size": 144,
    "page_size": 200,
}


def parse_background_color(value: str) -> tuple[int, int, int, int] | None:
    value = value.strip().lower()
    if value == "auto":
        return None
    if value == "transparent":
        return (0, 0, 0, 0)
    if re.fullmatch(r"#[0-9a-f]{6}", value):
        return tuple(bytes.fromhex(value[1:])) + (255,)
    raise ValueError("Background must be auto, transparent, or a #RRGGBB color.")


def validate_minecraft_namespace(value: str) -> str:
    if not re.fullmatch(r"[a-z0-9_.-]+", value):
        raise ValueError(
            "Minecraft namespace must use lowercase letters, digits, '.', '_' or '-'."
        )
    return value


def validate_settings(values: object) -> dict[str, object]:
    if not isinstance(values, dict):
        raise ValueError("Settings file must contain a JSON object.")

    settings = DEFAULT_SETTINGS.copy()
    settings.update(values)
    if not isinstance(settings["source"], str) or not isinstance(
        settings["output"], str
    ):
        raise ValueError("Image folder settings must be text.")
    if not isinstance(settings["recursive"], bool):
        raise ValueError("The recursive scan setting must be true or false.")
    for key in ("width", "height"):
        if (
            isinstance(settings[key], bool)
            or not isinstance(settings[key], int)
            or not 1 <= settings[key] <= 16384
        ):
            raise ValueError(f"{key.title()} must be between 1 and 16384.")
    for key in (
        "anchor",
        "content_horizontal",
        "content_vertical",
        "resize_mode",
        "scale_filter",
        "output_format",
        "collision_policy",
        "minecraft_export",
        "minecraft_namespace",
        "minecraft_size",
    ):
        if not isinstance(settings[key], str):
            raise ValueError(f"{key.replace('_', ' ').title()} must be text.")
    if settings["anchor"] not in ANCHORS:
        raise ValueError("Unknown image alignment in settings.")
    if settings["content_horizontal"] not in CONTENT_HORIZONTAL_ALIGNMENTS:
        raise ValueError("Unknown horizontal content alignment in settings.")
    if settings["content_vertical"] not in CONTENT_VERTICAL_ALIGNMENTS:
        raise ValueError("Unknown vertical content alignment in settings.")
    if settings["resize_mode"] not in RESIZE_MODES:
        raise ValueError("Unknown resize mode in settings.")
    if settings["scale_filter"] not in SCALE_FILTERS:
        raise ValueError("Unknown scaling filter in settings.")
    if settings["output_format"] not in OUTPUT_FORMATS:
        raise ValueError("Unknown output format in settings.")
    if settings["collision_policy"] not in COLLISION_POLICIES:
        raise ValueError("Unknown output collision policy in settings.")
    if settings["minecraft_export"] not in MINECRAFT_EXPORT_MODES:
        raise ValueError("Unknown Minecraft export mode in settings.")
    validate_minecraft_namespace(settings["minecraft_namespace"])
    if settings["minecraft_size"] not in MINECRAFT_SIZE_PRESETS:
        raise ValueError("Unknown Minecraft texture size in settings.")
    if not isinstance(settings["generate_model_json"], bool):
        raise ValueError(
            "The Minecraft model generation setting must be true or false."
        )
    if isinstance(settings["thumbnail_size"], bool) or settings[
        "thumbnail_size"
    ] not in (96, 144, 192):
        raise ValueError("Thumbnail size must be 96, 144, or 192.")
    if isinstance(settings["page_size"], bool) or settings["page_size"] not in (
        100,
        200,
        500,
    ):
        raise ValueError("Page size must be 100, 200, or 500.")
    if (
        isinstance(settings["quality"], bool)
        or not isinstance(settings["quality"], int)
        or not 1 <= settings["quality"] <= 100
    ):
        raise ValueError("Image quality must be between 1 and 100.")
    if not isinstance(settings["background"], str):
        raise ValueError("Background setting must be text.")
    parse_background_color(settings["background"])
    return settings


def load_settings(path: Path = SETTINGS_PATH) -> dict[str, object]:
    if not path.exists():
        return DEFAULT_SETTINGS.copy()
    return validate_settings(json.loads(path.read_text(encoding="utf-8")))


def save_settings(settings: dict[str, object], path: Path = SETTINGS_PATH) -> None:
    settings = validate_settings(settings)
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary_path: Path | None = None
    try:
        with tempfile.NamedTemporaryFile(
            mode="w",
            encoding="utf-8",
            prefix=".minescape-settings-",
            suffix=".json",
            dir=path.parent,
            delete=False,
        ) as temporary:
            temporary_path = Path(temporary.name)
            json.dump(settings, temporary, indent=2)
            temporary.write("\n")
        os.replace(temporary_path, path)
    finally:
        if temporary_path:
            temporary_path.unlink(missing_ok=True)


def commit_without_overwrite(temporary: Path, destination: Path) -> None:
    try:
        os.link(temporary, destination)
    except OSError as error:
        unsupported_link_errors = {
            errno.EPERM,
            errno.EACCES,
            getattr(errno, "ENOTSUP", errno.EPERM),
            getattr(errno, "EOPNOTSUPP", errno.EPERM),
            errno.EXDEV,
        }
        if error.errno not in unsupported_link_errors:
            raise
        created = False
        try:
            with destination.open("xb") as output:
                created = True
                with temporary.open("rb") as source:
                    shutil.copyfileobj(source, output)
        except OSError:
            if created:
                destination.unlink(missing_ok=True)
            raise
    temporary.unlink(missing_ok=True)


def is_within(path: Path, parent: Path) -> bool:
    try:
        path.relative_to(parent)
        return True
    except ValueError:
        return False


def scan_images(
    directory: Path, recursive: bool = True, exclude: Path | None = None
) -> list[Path]:
    directory = directory.resolve()
    exclude = exclude.resolve() if exclude else None
    found: list[Path] = []

    if recursive:
        for root, dirs, filenames in os.walk(directory):
            root_path = Path(root)
            dirs[:] = [
                name
                for name in dirs
                if exclude is None
                or not is_within((root_path / name).resolve(), exclude)
            ]
            found.extend(
                root_path / name
                for name in filenames
                if (root_path / name).suffix.lower() in IMAGE_EXTENSIONS
            )
    else:
        found = [
            path
            for path in directory.iterdir()
            if path.is_file() and path.suffix.lower() in IMAGE_EXTENSIONS
        ]

    return sorted(found, key=lambda path: str(path).casefold())


def output_path_for(
    source: Path,
    source_root: Path,
    output_root: Path,
    output_format: str = "Keep source",
) -> Path:
    relative = source.resolve().relative_to(source_root.resolve())
    if output_format not in OUTPUT_FORMATS:
        raise ValueError(f"Unknown output format: {output_format}")
    selected_format = OUTPUT_FORMATS[output_format]
    if selected_format:
        relative = relative.with_suffix(selected_format[0])
    elif relative.suffix.lower() == ".gif":
        relative = relative.with_suffix(".png")
    return output_root / relative


def minecraft_asset_name(source: Path, template: str = "{name}") -> str:
    try:
        expanded = template.format(name=source.stem)
    except (KeyError, ValueError, IndexError) as error:
        raise ValueError(
            "Minecraft asset name template must contain only the {name} placeholder."
        ) from error
    name = re.sub(r"[^a-z0-9._-]+", "_", expanded.casefold()).strip("._-")
    if not name:
        raise ValueError(
            f"Could not make a valid Minecraft asset name from {source.name!r}."
        )
    return name


def minecraft_output_path(
    source: Path,
    output_root: Path,
    export_mode: str,
    namespace: str,
    name_template: str = "{name}",
) -> Path:
    validate_minecraft_namespace(namespace)
    if export_mode not in MINECRAFT_EXPORT_MODES or export_mode == "Off":
        raise ValueError(f"Unknown Minecraft export mode: {export_mode}")
    category = {
        "Item texture": "item",
        "Block texture": "block",
        "Entity texture": "entity",
        "GUI texture": "gui",
    }[export_mode]
    name = minecraft_asset_name(source, name_template)
    return output_root / "assets" / namespace / "textures" / category / f"{name}.png"


def minecraft_sidecar_contents(
    texture_path: Path,
    export_mode: str,
    namespace: str,
) -> dict[Path, dict[str, object]]:
    if export_mode == "Item texture":
        name = texture_path.stem
        model_id = f"{namespace}:item/{name}"
        return {
            texture_path.parents[2] / "models" / "item" / f"{name}.json": {
                "parent": "minecraft:item/generated",
                "textures": {"layer0": model_id},
            },
            texture_path.parents[2] / "items" / f"{name}.json": {
                "model": {"type": "minecraft:model", "model": model_id},
            },
        }
    if export_mode == "Block texture":
        name = texture_path.stem
        model_id = f"{namespace}:block/{name}"
        return {
            texture_path.parents[2] / "models" / "block" / f"{name}.json": {
                "parent": "minecraft:block/cube_all",
                "textures": {"all": model_id},
            },
            texture_path.parents[2] / "blockstates" / f"{name}.json": {
                "variants": {"": {"model": model_id}},
            },
            texture_path.parents[2] / "items" / f"{name}.json": {
                "model": {"type": "minecraft:model", "model": model_id},
            },
        }
    return {}


def resolve_output_paths(
    sources: list[Path],
    source_root: Path,
    output_root: Path,
    collision_policy: str,
    output_format: str,
    minecraft_export: str = "Off",
    minecraft_namespace: str = "minescape",
    generate_model_json: bool = False,
) -> tuple[list[tuple[Path, Path]], int]:
    if collision_policy not in COLLISION_POLICIES:
        raise ValueError(f"Unknown collision policy: {collision_policy}")
    if minecraft_export not in MINECRAFT_EXPORT_MODES:
        raise ValueError(f"Unknown Minecraft export mode: {minecraft_export}")
    if minecraft_export != "Off":
        validate_minecraft_namespace(minecraft_namespace)
        paths = [
            (
                source,
                minecraft_output_path(
                    source, output_root, minecraft_export, minecraft_namespace
                ),
            )
            for source in sources
        ]
    else:
        paths = [
            (source, output_path_for(source, source_root, output_root, output_format))
            for source in sources
        ]

    def all_destinations(destination: Path) -> set[Path]:
        targets = {destination}
        if minecraft_export != "Off" and generate_model_json:
            targets.update(
                minecraft_sidecar_contents(
                    destination, minecraft_export, minecraft_namespace
                )
            )
        return targets

    destinations = [destination for _, destination in paths]
    duplicate_destinations = len(set(destinations)) != len(destinations)
    if duplicate_destinations and not (
        minecraft_export != "Off" and collision_policy == "Numbered copies"
    ):
        raise ValueError(
            "Selected images map to duplicate output names; choose another output format."
        )

    grouped_targets = [
        (source, destination, all_destinations(destination))
        for source, destination in paths
    ]
    flattened = [target for _, _, targets in grouped_targets for target in targets]
    if len(set(flattened)) != len(flattened) and not (
        minecraft_export != "Off" and collision_policy == "Numbered copies"
    ):
        raise ValueError("Selected images map to duplicate Minecraft resource names.")

    if collision_policy == "Numbered copies":
        unique_paths: list[tuple[Path, Path]] = []
        reserved: set[Path] = set()
        for source, destination in paths:
            candidate = destination
            number = 1
            while any(
                path.exists() or path in reserved
                for path in all_destinations(candidate)
            ):
                candidate = destination.with_name(
                    f"{destination.stem}_{number:03d}{destination.suffix}"
                )
                number += 1
            reserved.update(all_destinations(candidate))
            unique_paths.append((source, candidate))
        return unique_paths, 0

    existing = [
        (source, destination, target)
        for source, destination, targets in grouped_targets
        for target in targets
        if target.exists()
    ]
    if collision_policy == "Stop" and existing:
        names = "\n".join(str(target) for _, _, target in existing[:10])
        more = "\n..." if len(existing) > 10 else ""
        raise FileExistsError(f"Output files already exist:\n{names}{more}")
    if collision_policy == "Skip existing":
        conflicting_sources = {source for source, _, _ in existing}
        return [
            (source, destination)
            for source, destination in paths
            if source not in conflicting_sources
        ], len(conflicting_sources)
    return paths, 0


def canvas_position(
    source_size: tuple[int, int],
    canvas_size: tuple[int, int],
    anchor: str,
) -> tuple[int, int]:
    if anchor not in ANCHORS:
        raise ValueError(f"Unknown anchor: {anchor}")
    source_width, source_height = source_size
    canvas_width, canvas_height = canvas_size
    horizontal, vertical = ANCHORS[anchor]
    return (
        round((canvas_width - source_width) * horizontal),
        round((canvas_height - source_height) * vertical),
    )


def align_visible_content(
    image: Image.Image,
    horizontal: str = "Keep",
    vertical: str = "Keep",
) -> Image.Image:
    if horizontal not in CONTENT_HORIZONTAL_ALIGNMENTS:
        raise ValueError(f"Unknown horizontal content alignment: {horizontal}")
    if vertical not in CONTENT_VERTICAL_ALIGNMENTS:
        raise ValueError(f"Unknown vertical content alignment: {vertical}")

    image = image.convert("RGBA")
    bounds = image.getchannel("A").getbbox()
    if bounds is None:
        return image

    left, top, right, bottom = bounds
    content_width, content_height = right - left, bottom - top
    horizontal_target = {
        "Keep": left,
        "Left": 0,
        "Center": (image.width - content_width) // 2,
        "Right": image.width - content_width,
    }[horizontal]
    vertical_target = {
        "Keep": top,
        "Top": 0,
        "Middle": (image.height - content_height) // 2,
        "Bottom": image.height - content_height,
    }[vertical]
    offset = (horizontal_target - left, vertical_target - top)
    if offset == (0, 0):
        return image

    aligned = Image.new("RGBA", image.size, (0, 0, 0, 0))
    aligned.alpha_composite(image, offset)
    return aligned


def make_canvas(
    source: Image.Image,
    width: int,
    height: int,
    anchor: str,
    output_format: str,
    resize_mode: str = "Keep pixels",
    background: str = "auto",
    content_horizontal: str = "Keep",
    content_vertical: str = "Keep",
    scale_filter: str = "Lanczos",
) -> Image.Image:
    if (
        isinstance(width, bool)
        or not isinstance(width, int)
        or width < 1
        or isinstance(height, bool)
        or not isinstance(height, int)
        or height < 1
    ):
        raise ValueError("Canvas dimensions must be positive integers.")
    if output_format not in {"PNG", "JPEG", "WEBP", "BMP", "TIFF"}:
        raise ValueError(f"Unsupported output image format: {output_format}")
    if resize_mode not in RESIZE_MODES:
        raise ValueError(f"Unknown resize mode: {resize_mode}")
    if scale_filter not in SCALE_FILTERS:
        raise ValueError(f"Unknown scaling filter: {scale_filter}")

    source = ImageOps.exif_transpose(source)
    resampling = SCALE_FILTERS[scale_filter]
    needs_alpha = output_format in {"PNG", "WEBP", "TIFF"}
    background_color = parse_background_color(background)
    if background_color is None:
        background_color = (0, 0, 0, 0) if needs_alpha else (255, 255, 255, 255)
    elif background_color[3] == 0 and not needs_alpha:
        background_color = (255, 255, 255, 255)

    if resize_mode == "Fit inside":
        source = ImageOps.contain(source, (width, height), method=resampling)
    elif resize_mode == "Stretch":
        source = source.resize((width, height), resampling)

    content = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    foreground = source.convert("RGBA")
    x, y = canvas_position(foreground.size, content.size, anchor)
    content.alpha_composite(foreground, (x, y))
    content = align_visible_content(content, content_horizontal, content_vertical)

    canvas = Image.new("RGBA", (width, height), background_color)
    canvas.alpha_composite(content)
    return canvas if needs_alpha else canvas.convert("RGB")


def save_resized_canvas(
    source_path: Path,
    target_path: Path,
    width: int,
    height: int,
    anchor: str,
    resize_mode: str = "Keep pixels",
    background: str = "auto",
    output_format_name: str = "Keep source",
    quality: int = 90,
    content_horizontal: str = "Keep",
    content_vertical: str = "Keep",
    scale_filter: str = "Lanczos",
) -> None:
    if (
        isinstance(quality, bool)
        or not isinstance(quality, int)
        or not 1 <= quality <= 100
    ):
        raise ValueError("Image quality must be between 1 and 100.")
    if output_format_name == "Keep source":
        output_format = FORMAT_BY_EXTENSION[target_path.suffix.lower()]
    else:
        selected_format = OUTPUT_FORMATS.get(output_format_name)
        if selected_format is None:
            raise ValueError(f"Unknown output format: {output_format_name}")
        output_format = selected_format[1]
    with Image.open(source_path) as opened:
        if opened.format == "GIF":
            opened.seek(0)
        image = make_canvas(
            opened,
            width,
            height,
            anchor,
            output_format,
            resize_mode,
            background,
            content_horizontal,
            content_vertical,
            scale_filter,
        )
        save_options = {"quality": quality} if output_format in {"JPEG", "WEBP"} else {}
        image.save(target_path, format=output_format, **save_options)


def oriented_dimensions(image: Image.Image) -> tuple[int, int]:
    width, height = image.size
    if image.getexif().get(274) in {5, 6, 7, 8}:
        return height, width
    return width, height


def preview_image(
    path: Path, size: tuple[int, int] = (144, 120)
) -> tuple[Image.Image, tuple[int, int]]:
    with Image.open(path) as opened:
        dimensions = oriented_dimensions(opened)
        if opened.format == "GIF":
            opened.seek(0)
        image = ImageOps.exif_transpose(opened).convert("RGBA")
        image.thumbnail(size, Image.Resampling.LANCZOS)

    background = Image.new("RGB", size, "#e5e7eb")
    tile = 12
    for y in range(0, size[1], tile):
        for x in range(0, size[0], tile):
            if (x // tile + y // tile) % 2:
                background.paste(
                    "#cbd5e1", (x, y, min(x + tile, size[0]), min(y + tile, size[1]))
                )
    x = (size[0] - image.width) // 2
    y = (size[1] - image.height) // 2
    background.paste(image, (x, y), image.getchannel("A"))
    return background, dimensions


def image_dimensions(path: Path) -> tuple[int, int]:
    with Image.open(path) as opened:
        return oriented_dimensions(opened)


class ImageCanvasResizer:
    def __init__(self, root: tk.Tk, initial_directory: Path | None = None) -> None:
        self.root = root
        self.root.title("Image Canvas Resizer")
        self.root.geometry("1040x860")
        self.root.minsize(720, 500)

        self.settings_error = None
        try:
            self.settings = load_settings()
        except (OSError, ValueError, TypeError) as error:
            self.settings = DEFAULT_SETTINGS.copy()
            self.settings_error = str(error)
        if initial_directory is not None:
            self.settings["source"] = str(initial_directory)
            self.settings["output"] = ""

        self.directory_var = tk.StringVar(value=str(self.settings["source"]))
        self.output_var = tk.StringVar(value=str(self.settings["output"]))
        self.recursive_var = tk.BooleanVar(value=bool(self.settings["recursive"]))
        self.width_var = tk.StringVar(value=str(self.settings["width"]))
        self.height_var = tk.StringVar(value=str(self.settings["height"]))
        self.anchor_var = tk.StringVar(value=str(self.settings["anchor"]))
        self.content_horizontal_var = tk.StringVar(
            value=str(self.settings["content_horizontal"])
        )
        self.content_vertical_var = tk.StringVar(
            value=str(self.settings["content_vertical"])
        )
        self.resize_mode_var = tk.StringVar(value=str(self.settings["resize_mode"]))
        self.scale_filter_var = tk.StringVar(value=str(self.settings["scale_filter"]))
        self.background_var = tk.StringVar(value=str(self.settings["background"]))
        self.output_format_var = tk.StringVar(value=str(self.settings["output_format"]))
        self.quality_var = tk.StringVar(value=str(self.settings["quality"]))
        self.collision_policy_var = tk.StringVar(
            value=str(self.settings["collision_policy"])
        )
        self.minecraft_export_var = tk.StringVar(
            value=str(self.settings["minecraft_export"])
        )
        self.minecraft_namespace_var = tk.StringVar(
            value=str(self.settings["minecraft_namespace"])
        )
        self.minecraft_size_var = tk.StringVar(
            value=str(self.settings["minecraft_size"])
        )
        self.generate_model_json_var = tk.BooleanVar(
            value=bool(self.settings["generate_model_json"])
        )
        self.thumbnail_size_var = tk.IntVar(value=int(self.settings["thumbnail_size"]))
        self.page_size_var = tk.IntVar(value=int(self.settings["page_size"]))
        self.filter_var = tk.StringVar()
        self.selected_only_var = tk.BooleanVar(value=False)
        self.status_var = tk.StringVar(value="Choose a folder and scan for images.")
        self.page_status_var = tk.StringVar(value="Page 0/0")

        self.images: list[Path] = []
        self.dimensions: dict[Path, tuple[int, int]] = {}
        self.selected: set[Path] = set()
        self.photo_refs: list[ImageTk.PhotoImage] = []
        self.cards: dict[Path, tk.Frame] = {}
        self.scan_candidates: list[Path] = []
        self.scan_index = 0
        self.scan_failures: list[str] = []
        self.scan_failure_count = 0
        self.scan_directory = Path.home()
        self.scan_token = 0
        self.scan_after_id: str | None = None
        self.page_index = 0
        self.worker_queue: queue.Queue[tuple[str, object]] = queue.Queue()
        self.worker_thread: threading.Thread | None = None
        self.worker_result: tuple[str, object] | None = None
        self.cancel_event = threading.Event()
        self.close_when_done = False
        self._build_ui()
        self.root.protocol("WM_DELETE_WINDOW", self.close)
        if self.settings_error:
            messagebox.showwarning(
                "Settings reset",
                f"Saved settings could not be loaded. Defaults will be used.\n\n{self.settings_error}",
            )
        if initial_directory and initial_directory.is_dir():
            self.scan()

    def _build_ui(self) -> None:
        outer = ttk.Frame(self.root, padding=10)
        outer.pack(fill="both", expand=True)

        source_row = ttk.Frame(outer)
        source_row.pack(fill="x")
        ttk.Label(source_row, text="Image folder:").pack(side="left")
        ttk.Entry(source_row, textvariable=self.directory_var).pack(
            side="left", fill="x", expand=True, padx=6
        )
        ttk.Button(source_row, text="Browse...", command=self.choose_source).pack(
            side="left"
        )
        ttk.Button(source_row, text="Scan", command=self.scan).pack(
            side="left", padx=(6, 0)
        )

        options_row = ttk.Frame(outer)
        options_row.pack(fill="x", pady=(5, 8))
        ttk.Checkbutton(
            options_row, text="Include subfolders", variable=self.recursive_var
        ).pack(side="left")
        ttk.Label(options_row, text="Filter:").pack(side="left", padx=(12, 4))
        ttk.Entry(options_row, textvariable=self.filter_var, width=24).pack(
            side="left", fill="x", expand=True
        )
        self.filter_var.trace_add("write", lambda *_args: self._filter_changed())
        ttk.Checkbutton(
            options_row,
            text="Show selected only",
            variable=self.selected_only_var,
            command=self._filter_changed,
        ).pack(side="left", padx=8)

        page_row = ttk.Frame(outer)
        page_row.pack(fill="x", pady=(0, 5))
        ttk.Label(page_row, text="Click a thumbnail to toggle its selection.").pack(
            side="left"
        )
        self.previous_page_button = ttk.Button(
            page_row, text="Prev", command=lambda: self._change_page(-1)
        )
        self.previous_page_button.pack(side="right")
        self.next_page_button = ttk.Button(
            page_row, text="Next", command=lambda: self._change_page(1)
        )
        self.next_page_button.pack(side="right", padx=(4, 0))
        ttk.Label(page_row, textvariable=self.page_status_var).pack(
            side="right", padx=6
        )
        ttk.Label(page_row, text="Page size:").pack(side="right", padx=(10, 4))
        page_size_combo = ttk.Combobox(
            page_row,
            textvariable=self.page_size_var,
            values=(100, 200, 500),
            state="readonly",
            width=5,
        )
        page_size_combo.pack(side="right")
        page_size_combo.bind(
            "<<ComboboxSelected>>", lambda _event: self._page_size_changed()
        )

        gallery = ttk.Frame(outer)
        gallery.pack(fill="both", expand=True)
        self.gallery_canvas = tk.Canvas(gallery, highlightthickness=0)
        scrollbar = ttk.Scrollbar(
            gallery, orient="vertical", command=self.gallery_canvas.yview
        )
        self.gallery_canvas.configure(yscrollcommand=scrollbar.set)
        scrollbar.pack(side="right", fill="y")
        self.gallery_canvas.pack(side="left", fill="both", expand=True)
        self.gallery_frame = ttk.Frame(self.gallery_canvas)
        self.gallery_window = self.gallery_canvas.create_window(
            (0, 0), window=self.gallery_frame, anchor="nw"
        )
        self.gallery_frame.bind("<Configure>", self._update_scroll_region)
        self.gallery_canvas.bind("<Configure>", self._resize_gallery)
        self.gallery_canvas.bind_all("<MouseWheel>", self._mouse_wheel)
        self.gallery_canvas.bind_all(
            "<Button-4>", lambda _event: self.gallery_canvas.yview_scroll(-1, "units")
        )
        self.gallery_canvas.bind_all(
            "<Button-5>", lambda _event: self.gallery_canvas.yview_scroll(1, "units")
        )

        selection_row = ttk.Frame(outer)
        selection_row.pack(fill="x", pady=(8, 4))
        ttk.Button(selection_row, text="Select all", command=self.select_all).pack(
            side="left"
        )
        ttk.Button(
            selection_row, text="Select visible", command=self.select_visible
        ).pack(side="left", padx=6)
        ttk.Button(
            selection_row, text="Clear selection", command=self.clear_selection
        ).pack(side="left", padx=6)
        ttk.Label(selection_row, textvariable=self.status_var).pack(
            side="left", padx=10
        )

        controls = ttk.LabelFrame(outer, text="Canvas and output", padding=8)
        controls.pack(fill="x", pady=(4, 0))
        ttk.Label(controls, text="Width:").grid(row=0, column=0, sticky="w")
        ttk.Entry(controls, textvariable=self.width_var, width=8).grid(
            row=0, column=1, padx=(4, 12)
        )
        ttk.Label(controls, text="Height:").grid(row=0, column=2, sticky="w")
        ttk.Entry(controls, textvariable=self.height_var, width=8).grid(
            row=0, column=3, padx=(4, 12)
        )
        ttk.Label(controls, text="Place image:").grid(row=0, column=4, sticky="w")
        ttk.Combobox(
            controls,
            textvariable=self.anchor_var,
            values=list(ANCHORS),
            state="readonly",
            width=16,
        ).grid(row=0, column=5, padx=(4, 12))
        ttk.Label(controls, text="Resize:").grid(
            row=1, column=0, sticky="w", pady=(8, 0)
        )
        ttk.Combobox(
            controls,
            textvariable=self.resize_mode_var,
            values=RESIZE_MODES,
            state="readonly",
            width=16,
        ).grid(row=1, column=1, padx=(4, 12), pady=(8, 0))
        ttk.Label(controls, text="Background:").grid(
            row=1, column=2, sticky="w", pady=(8, 0)
        )
        background_row = ttk.Frame(controls)
        background_row.grid(
            row=1, column=3, columnspan=2, sticky="ew", padx=(4, 12), pady=(8, 0)
        )
        ttk.Entry(background_row, textvariable=self.background_var, width=14).pack(
            side="left"
        )
        ttk.Button(
            background_row, text="Choose...", command=self.choose_background
        ).pack(side="left", padx=4)
        ttk.Label(controls, text="Output format:").grid(
            row=1, column=5, sticky="w", pady=(8, 0)
        )
        ttk.Combobox(
            controls,
            textvariable=self.output_format_var,
            values=list(OUTPUT_FORMATS),
            state="readonly",
            width=12,
        ).grid(row=1, column=6, padx=(4, 0), pady=(8, 0))

        ttk.Label(controls, text="Output folder:").grid(
            row=2, column=0, sticky="w", pady=(8, 0)
        )
        ttk.Entry(controls, textvariable=self.output_var).grid(
            row=2, column=1, columnspan=5, sticky="ew", padx=4, pady=(8, 0)
        )
        ttk.Button(controls, text="Browse...", command=self.choose_output).grid(
            row=2, column=6, padx=(4, 0), pady=(8, 0)
        )
        ttk.Label(controls, text="On name conflict:").grid(
            row=3, column=0, sticky="w", pady=(8, 0)
        )
        ttk.Combobox(
            controls,
            textvariable=self.collision_policy_var,
            values=COLLISION_POLICIES,
            state="readonly",
            width=18,
        ).grid(row=3, column=1, sticky="w", padx=4, pady=(8, 0))
        ttk.Label(controls, text="JPEG/WebP quality:").grid(
            row=3, column=2, sticky="w", pady=(8, 0)
        )
        ttk.Spinbox(
            controls, from_=1, to=100, textvariable=self.quality_var, width=6
        ).grid(row=3, column=3, sticky="w", padx=4, pady=(8, 0))
        ttk.Label(controls, text="Thumbnail:").grid(
            row=3, column=4, sticky="e", pady=(8, 0)
        )
        thumbnail_combo = ttk.Combobox(
            controls,
            textvariable=self.thumbnail_size_var,
            values=(96, 144, 192),
            state="readonly",
            width=6,
        )
        thumbnail_combo.grid(row=3, column=5, sticky="w", padx=4, pady=(8, 0))
        thumbnail_combo.bind("<<ComboboxSelected>>", lambda _event: self.scan())
        action_row = ttk.Frame(controls)
        action_row.grid(row=3, column=6, sticky="e", pady=(8, 0))
        self.progress = ttk.Progressbar(action_row, length=100, mode="determinate")
        self.progress.pack(side="left", padx=(0, 5))
        self.cancel_button = ttk.Button(
            action_row, text="Cancel", command=self.cancel_processing, state="disabled"
        )
        self.cancel_button.pack(side="left", padx=(0, 4))
        self.process_button = ttk.Button(
            action_row, text="Resize selected", command=self.process_selected
        )
        self.process_button.pack(side="left")
        controls.columnconfigure(5, weight=1)

        ttk.Label(controls, text="Align visible pixels:").grid(
            row=4, column=0, sticky="w", pady=(8, 0)
        )
        ttk.Label(controls, text="Horizontal:").grid(
            row=4, column=1, sticky="e", pady=(8, 0)
        )
        ttk.Combobox(
            controls,
            textvariable=self.content_horizontal_var,
            values=CONTENT_HORIZONTAL_ALIGNMENTS,
            state="readonly",
            width=12,
        ).grid(row=4, column=2, sticky="w", padx=4, pady=(8, 0))
        ttk.Label(controls, text="Vertical:").grid(
            row=4, column=3, sticky="e", pady=(8, 0)
        )
        ttk.Combobox(
            controls,
            textvariable=self.content_vertical_var,
            values=CONTENT_VERTICAL_ALIGNMENTS,
            state="readonly",
            width=12,
        ).grid(row=4, column=4, sticky="w", padx=4, pady=(8, 0))
        ttk.Label(controls, text="Scale filter:").grid(
            row=4, column=5, sticky="e", pady=(8, 0)
        )
        ttk.Combobox(
            controls,
            textvariable=self.scale_filter_var,
            values=list(SCALE_FILTERS),
            state="readonly",
            width=16,
        ).grid(row=4, column=6, sticky="w", padx=4, pady=(8, 0))

        ttk.Label(controls, text="Minecraft export:").grid(
            row=5, column=0, sticky="w", pady=(8, 0)
        )
        minecraft_export_combo = ttk.Combobox(
            controls,
            textvariable=self.minecraft_export_var,
            values=MINECRAFT_EXPORT_MODES,
            state="readonly",
            width=22,
        )
        minecraft_export_combo.grid(row=5, column=1, sticky="w", padx=4, pady=(8, 0))
        minecraft_export_combo.bind(
            "<<ComboboxSelected>>", lambda _event: self._minecraft_options_changed()
        )
        ttk.Label(controls, text="Namespace:").grid(
            row=5, column=2, sticky="e", pady=(8, 0)
        )
        ttk.Entry(controls, textvariable=self.minecraft_namespace_var, width=14).grid(
            row=5, column=3, sticky="w", padx=4, pady=(8, 0)
        )
        ttk.Label(controls, text="Texture size:").grid(
            row=5, column=4, sticky="e", pady=(8, 0)
        )
        minecraft_size_combo = ttk.Combobox(
            controls,
            textvariable=self.minecraft_size_var,
            values=tuple(MINECRAFT_SIZE_PRESETS),
            state="readonly",
            width=12,
        )
        minecraft_size_combo.grid(row=5, column=5, sticky="w", padx=4, pady=(8, 0))
        minecraft_size_combo.bind(
            "<<ComboboxSelected>>", lambda _event: self._minecraft_options_changed()
        )
        ttk.Checkbutton(
            controls,
            text="Generate simple model JSON",
            variable=self.generate_model_json_var,
        ).grid(row=5, column=6, sticky="w", pady=(8, 0))

        ttk.Label(
            outer,
            text="Keep pixels crops/pads without scaling; Fit inside preserves aspect ratio; Stretch fills the canvas. "
            "Visible-pixel alignment moves nontransparent content; Keep preserves its current offset. "
            "Minecraft mode writes under assets/<namespace>/ and always saves PNG. Optional model JSON is "
            "for simple items/blocks; it may replace same-name definitions. Animated images use frame 1.",
            wraplength=950,
        ).pack(anchor="w", pady=(6, 0))

    def _minecraft_options_changed(self) -> None:
        if self.minecraft_export_var.get() != "Off":
            self.output_format_var.set("PNG")
            self.background_var.set("transparent")
        size = MINECRAFT_SIZE_PRESETS.get(self.minecraft_size_var.get())
        if size:
            self.width_var.set(str(size[0]))
            self.height_var.set(str(size[1]))
            self.resize_mode_var.set("Fit inside")
            self.scale_filter_var.set("Nearest neighbor")

    def choose_background(self) -> None:
        current = self.background_var.get().strip()
        initial = current if re.fullmatch(r"#[0-9a-fA-F]{6}", current) else "#ffffff"
        color = colorchooser.askcolor(color=initial, title="Canvas background")[1]
        if color:
            self.background_var.set(color)

    def _update_scroll_region(self, _event: tk.Event) -> None:
        self.gallery_canvas.configure(scrollregion=self.gallery_canvas.bbox("all"))

    def _resize_gallery(self, event: tk.Event) -> None:
        self.gallery_canvas.itemconfigure(self.gallery_window, width=event.width)
        if self.cards:
            self._arrange_cards()

    def _mouse_wheel(self, event: tk.Event) -> None:
        if self.gallery_canvas.winfo_exists():
            self.gallery_canvas.yview_scroll(int(-event.delta / 120), "units")

    def choose_source(self) -> None:
        old_source = Path(self.directory_var.get()).expanduser()
        old_default_output = old_source / "canvas_resized"
        chosen = filedialog.askdirectory(
            initialdir=self.directory_var.get() or str(Path.home())
        )
        if chosen:
            self.directory_var.set(chosen)
            if (
                not self.output_var.get()
                or Path(self.output_var.get()).expanduser() == old_default_output
            ):
                self.output_var.set(str(Path(chosen) / "canvas_resized"))
            self.scan()

    def choose_output(self) -> None:
        initial = self.output_var.get() or self.directory_var.get() or str(Path.home())
        chosen = filedialog.askdirectory(initialdir=initial, mustexist=False)
        if chosen:
            self.output_var.set(chosen)

    def scan(self) -> None:
        directory = Path(self.directory_var.get()).expanduser()
        if not directory.is_dir():
            messagebox.showerror(
                "Folder not found", f"That image folder does not exist:\n{directory}"
            )
            return

        if not self.output_var.get():
            self.output_var.set(str(directory / "canvas_resized"))
        output = Path(self.output_var.get()).expanduser()
        self.scan_token += 1
        token = self.scan_token
        if self.scan_after_id:
            self.root.after_cancel(self.scan_after_id)
            self.scan_after_id = None
        try:
            self.scan_candidates = scan_images(
                directory, self.recursive_var.get(), output
            )
        except OSError as error:
            messagebox.showerror("Could not scan folder", str(error))
            return
        self.scan_index = 0
        self.scan_failures.clear()
        self.scan_failure_count = 0
        self.scan_directory = directory.resolve()
        self.selected.clear()
        self.images = []
        self.dimensions.clear()
        self.page_index = 0
        self.cards.clear()
        self.photo_refs.clear()
        for child in self.gallery_frame.winfo_children():
            child.destroy()

        self.status_var.set(f"Scanning {len(self.scan_candidates)} image file(s)...")
        self.scan_after_id = self.root.after(1, lambda: self._scan_batch(token))

    def _scan_batch(self, token: int) -> None:
        self.scan_after_id = None
        if token != self.scan_token:
            return

        stop_at = min(self.scan_index + 50, len(self.scan_candidates))
        while self.scan_index < stop_at:
            path = self.scan_candidates[self.scan_index]
            self.scan_index += 1
            try:
                dimensions = image_dimensions(path)
            except (
                OSError,
                ValueError,
                UnidentifiedImageError,
                Image.DecompressionBombError,
            ) as error:
                self.scan_failure_count += 1
                if len(self.scan_failures) < 10:
                    self.scan_failures.append(f"{path}: {error}")
                continue
            self.images.append(path)
            self.dimensions[path] = dimensions

        if self.scan_index < len(self.scan_candidates):
            self.status_var.set(
                f"Scanning {self.scan_index}/{len(self.scan_candidates)} files; "
                f"{len(self.images)} image(s) loaded..."
            )
            self.scan_after_id = self.root.after(1, lambda: self._scan_batch(token))
            return

        self._render_page()
        self._update_status()
        if self.scan_failures:
            messagebox.showwarning(
                "Some images could not be opened",
                "\n".join(self.scan_failures)
                + (
                    "\n..." if self.scan_failure_count > len(self.scan_failures) else ""
                ),
            )

    def _add_card(
        self,
        path: Path,
        thumbnail: Image.Image,
        dimensions: tuple[int, int],
        root: Path,
        thumbnail_size: int,
    ) -> None:
        relative = str(path.relative_to(root))
        card = tk.Frame(
            self.gallery_frame, bd=2, relief="flat", padx=5, pady=5, bg="#e5e7eb"
        )
        card.pack_propagate(False)
        card.configure(width=thumbnail_size + 46, height=thumbnail_size + 64)
        photo = ImageTk.PhotoImage(thumbnail)
        self.photo_refs.append(photo)

        image_label = tk.Label(card, image=photo, bg="#e5e7eb")
        image_label.pack(pady=(0, 3))
        name_label = tk.Label(
            card,
            text=relative,
            bg="#e5e7eb",
            anchor="w",
            wraplength=thumbnail_size + 20,
        )
        name_label.pack(fill="x")
        dimensions_label = tk.Label(
            card, text=f"{dimensions[0]} x {dimensions[1]}", bg="#e5e7eb", anchor="w"
        )
        dimensions_label.pack(fill="x")
        self.cards[path] = card
        for widget in (card, image_label, name_label, dimensions_label):
            widget.bind(
                "<Button-1>",
                lambda _event, image_path=path: self.toggle_selection(image_path),
            )

    def _arrange_cards(self) -> None:
        thumbnail_size = int(self.thumbnail_size_var.get())
        columns = max(1, self.gallery_canvas.winfo_width() // (thumbnail_size + 52))
        for index, card in enumerate(self.cards.values()):
            card.grid(
                row=index // columns, column=index % columns, padx=3, pady=3, sticky="n"
            )

    def _render_page(self) -> None:
        page_size = int(self.page_size_var.get())
        while True:
            visible = self._visible_paths()
            page_count = (len(visible) + page_size - 1) // page_size
            self.page_index = min(self.page_index, max(0, page_count - 1))
            start = self.page_index * page_size
            page_paths = visible[start : start + page_size]
            previews: list[tuple[Path, Image.Image, tuple[int, int]]] = []
            unreadable: list[tuple[Path, str]] = []
            size = int(self.thumbnail_size_var.get())
            for path in page_paths:
                try:
                    image, dimensions = preview_image(path, (size, size))
                    previews.append((path, image, dimensions))
                except (
                    OSError,
                    ValueError,
                    UnidentifiedImageError,
                    Image.DecompressionBombError,
                ) as error:
                    unreadable.append((path, str(error)))
            if not unreadable:
                break
            for path, error in unreadable:
                if path in self.images:
                    self.images.remove(path)
                self.dimensions.pop(path, None)
                self.selected.discard(path)
                self.scan_failure_count += 1
                if len(self.scan_failures) < 10:
                    self.scan_failures.append(f"{path}: {error}")

        for child in self.gallery_frame.winfo_children():
            child.destroy()
        self.cards.clear()
        self.photo_refs.clear()
        for path, thumbnail, dimensions in previews:
            self._add_card(path, thumbnail, dimensions, self.scan_directory, size)
            if path in self.selected:
                self._update_card(path)
        self._arrange_cards()
        page_count = (len(visible) + page_size - 1) // page_size
        self.page_status_var.set(
            f"Page {self.page_index + 1}/{page_count}" if page_count else "Page 0/0"
        )
        self.previous_page_button.configure(
            state="normal" if self.page_index > 0 else "disabled"
        )
        self.next_page_button.configure(
            state="normal" if self.page_index + 1 < page_count else "disabled"
        )

    def _change_page(self, amount: int) -> None:
        self.page_index += amount
        self._render_page()
        self._update_status()

    def _page_size_changed(self) -> None:
        self.page_index = 0
        self._render_page()
        self._update_status()

    def toggle_selection(self, path: Path) -> None:
        if path in self.selected:
            self.selected.remove(path)
        else:
            self.selected.add(path)
        if self.selected_only_var.get():
            self._render_page()
        else:
            self._update_card(path)
        self._update_status()

    def _update_card(self, path: Path) -> None:
        card = self.cards[path]
        color = "#3b82f6" if path in self.selected else "#e5e7eb"
        card.configure(bg=color, relief="solid" if path in self.selected else "flat")
        for child in card.winfo_children():
            child.configure(bg=color)

    def _update_status(self) -> None:
        visible = self._visible_paths()
        skipped = (
            f", {self.scan_failure_count} unreadable skipped"
            if self.scan_failure_count
            else ""
        )
        self.status_var.set(
            f"{len(self.images)} image(s), {len(self.selected)} selected, {len(visible)} visible{skipped}."
        )

    def _filter_changed(self) -> None:
        self.page_index = 0
        self._render_page()
        self._update_status()

    def _visible_paths(self) -> list[Path]:
        query = self.filter_var.get().strip().casefold()
        return [
            path
            for path in self.images
            if (
                not query
                or query in str(path.relative_to(self.scan_directory)).casefold()
            )
            and (not self.selected_only_var.get() or path in self.selected)
        ]

    def select_all(self) -> None:
        self.selected = set(self.images)
        self._render_page()
        self._update_status()

    def select_visible(self) -> None:
        self.selected.update(self._visible_paths())
        self._render_page()
        self._update_status()

    def clear_selection(self) -> None:
        self.selected.clear()
        self._render_page()
        self._update_status()

    def process_selected(self) -> None:
        if self.worker_thread and self.worker_thread.is_alive():
            return
        if not self.selected:
            messagebox.showinfo(
                "Nothing selected", "Select one or more image thumbnails first."
            )
            return

        try:
            width = int(self.width_var.get())
            height = int(self.height_var.get())
        except ValueError:
            messagebox.showerror(
                "Invalid size", "Width and height must be whole numbers."
            )
            return
        if width < 1 or height < 1 or width > 16384 or height > 16384:
            messagebox.showerror(
                "Invalid size", "Width and height must be between 1 and 16384 pixels."
            )
            return

        source_root = Path(self.directory_var.get()).expanduser().resolve()
        output_root = Path(self.output_var.get()).expanduser().resolve()
        if output_root == source_root:
            messagebox.showerror(
                "Choose another output folder",
                "Output must be a different folder from the scanned source folder.",
            )
            return

        try:
            quality = int(self.quality_var.get())
            background = self.background_var.get().strip()
            parse_background_color(background)
            jobs, skipped = resolve_output_paths(
                sorted(self.selected, key=lambda item: str(item).casefold()),
                source_root,
                output_root,
                self.collision_policy_var.get(),
                self.output_format_var.get(),
                self.minecraft_export_var.get(),
                self.minecraft_namespace_var.get().strip(),
                self.generate_model_json_var.get(),
            )
        except FileExistsError as error:
            messagebox.showerror("Output files already exist", str(error))
            return
        except (ValueError, KeyError) as error:
            messagebox.showerror("Invalid resize options", str(error))
            return
        if not 1 <= quality <= 100:
            messagebox.showerror(
                "Invalid quality", "JPEG/WebP quality must be between 1 and 100."
            )
            return

        if not jobs:
            messagebox.showinfo(
                "Nothing to do",
                f"All selected outputs already exist ({skipped} skipped).",
            )
            return

        options = {
            "width": width,
            "height": height,
            "anchor": self.anchor_var.get(),
            "content_horizontal": self.content_horizontal_var.get(),
            "content_vertical": self.content_vertical_var.get(),
            "resize_mode": self.resize_mode_var.get(),
            "scale_filter": self.scale_filter_var.get(),
            "background": background,
            "output_format": (
                "PNG"
                if self.minecraft_export_var.get() != "Off"
                else self.output_format_var.get()
            ),
            "quality": quality,
            "collision_policy": self.collision_policy_var.get(),
            "minecraft_export": self.minecraft_export_var.get(),
            "minecraft_namespace": self.minecraft_namespace_var.get().strip(),
            "generate_model_json": self.generate_model_json_var.get(),
        }
        self.cancel_event.clear()
        self.close_when_done = False
        self.worker_result = None
        self.progress.configure(maximum=len(jobs), value=0)
        self.process_button.configure(state="disabled")
        self.cancel_button.configure(state="normal")
        self.status_var.set(f"Preparing {len(jobs)} image(s)...")
        self.worker_thread = threading.Thread(
            target=self._run_batch, args=(jobs, options, skipped), daemon=True
        )
        self.worker_thread.start()
        self.root.after(100, self._poll_worker)

    def _run_batch(
        self,
        jobs: list[tuple[Path, Path]],
        options: dict[str, object],
        skipped: int,
    ) -> None:
        temporary_files: list[tuple[Path, Path]] = []
        commit_started = False
        try:
            for index, (source, destination) in enumerate(jobs, start=1):
                if self.cancel_event.is_set():
                    raise InterruptedError(
                        "Processing cancelled before any outputs were committed."
                    )
                destination.parent.mkdir(parents=True, exist_ok=True)
                descriptor, temporary_name = tempfile.mkstemp(
                    prefix=f".{destination.stem}.",
                    suffix=destination.suffix,
                    dir=destination.parent,
                )
                os.close(descriptor)
                temporary_path = Path(temporary_name)
                try:
                    save_resized_canvas(
                        source,
                        temporary_path,
                        int(options["width"]),
                        int(options["height"]),
                        str(options["anchor"]),
                        str(options["resize_mode"]),
                        str(options["background"]),
                        str(options["output_format"]),
                        int(options["quality"]),
                        str(options["content_horizontal"]),
                        str(options["content_vertical"]),
                        str(options["scale_filter"]),
                    )
                except (OSError, ValueError, UnidentifiedImageError):
                    temporary_path.unlink(missing_ok=True)
                    raise
                temporary_files.append((temporary_path, destination))
                if (
                    options["generate_model_json"]
                    and options["minecraft_export"] != "Off"
                ):
                    sidecars = minecraft_sidecar_contents(
                        destination,
                        str(options["minecraft_export"]),
                        str(options["minecraft_namespace"]),
                    )
                    for sidecar, document in sidecars.items():
                        sidecar.parent.mkdir(parents=True, exist_ok=True)
                        descriptor, temporary_name = tempfile.mkstemp(
                            prefix=f".{sidecar.stem}.",
                            suffix=sidecar.suffix,
                            dir=sidecar.parent,
                        )
                        os.close(descriptor)
                        sidecar_temp = Path(temporary_name)
                        try:
                            sidecar_temp.write_text(
                                json.dumps(document, indent=2) + "\n", encoding="utf-8"
                            )
                        except OSError:
                            sidecar_temp.unlink(missing_ok=True)
                            raise
                        temporary_files.append((sidecar_temp, sidecar))
                self.worker_queue.put(("progress", (index, len(jobs), source.name)))

            if self.cancel_event.is_set():
                raise InterruptedError(
                    "Processing cancelled before any outputs were committed."
                )

            commit_started = True
            for temporary, destination in temporary_files:
                if options["collision_policy"] == "Overwrite":
                    os.replace(temporary, destination)
                else:
                    commit_without_overwrite(temporary, destination)
            self.worker_queue.put(("done", (len(jobs), skipped)))
        except InterruptedError as error:
            self.worker_queue.put(("cancelled", str(error)))
        except (OSError, ValueError, KeyError, UnidentifiedImageError) as error:
            message = str(error)
            if commit_started:
                message += "\nSome files may already have been written."
            self.worker_queue.put(("error", message))
        except Exception as error:
            message = f"Unexpected {type(error).__name__}: {error}"
            if commit_started:
                message += "\nSome files may already have been written."
            self.worker_queue.put(("error", message))
        finally:
            for temporary, _ in temporary_files:
                temporary.unlink(missing_ok=True)

    def _poll_worker(self) -> None:
        try:
            while True:
                kind, payload = self.worker_queue.get_nowait()
                if kind == "progress":
                    current, total, filename = payload
                    self.progress.configure(maximum=total, value=current)
                    self.status_var.set(f"Processing {current}/{total}: {filename}")
                elif kind in {"done", "cancelled", "error"}:
                    self.worker_result = (kind, payload)
        except queue.Empty:
            pass

        if self.worker_thread and self.worker_thread.is_alive():
            self.root.after(100, self._poll_worker)
        else:
            self.worker_thread = None
            result = self.worker_result
            self.worker_result = None
            if result is None:
                self._finish_worker(
                    "Batch worker stopped without a result.",
                    "The image worker stopped unexpectedly.",
                    is_error=True,
                )
            elif result[0] == "done":
                written, skipped = result[1]
                self._finish_worker(
                    f"Saved {written} image(s); skipped {skipped} existing file(s).",
                    f"Saved {written} image(s).",
                )
            elif result[0] == "cancelled":
                self._finish_worker(str(result[1]), "Processing cancelled.")
            else:
                self._finish_worker(str(result[1]), "Processing failed.", is_error=True)
            if self.close_when_done:
                self._save_and_close()

    def _finish_worker(self, status: str, message: str, is_error: bool = False) -> None:
        self.process_button.configure(state="normal")
        self.cancel_button.configure(state="disabled")
        self.cancel_event.clear()
        self.status_var.set(status)
        if self.close_when_done:
            return
        if is_error:
            messagebox.showerror("Could not resize images", message)
        elif message != "Processing cancelled.":
            messagebox.showinfo("Canvas resize complete", message)

    def cancel_processing(self) -> None:
        if self.worker_thread and self.worker_thread.is_alive():
            self.cancel_button.configure(state="disabled")
            self.status_var.set("Cancelling after the current image...")
            self.cancel_event.set()

    def _current_settings(self) -> dict[str, object]:
        settings = DEFAULT_SETTINGS.copy()
        settings.update(
            {
                "source": self.directory_var.get(),
                "output": self.output_var.get(),
                "recursive": self.recursive_var.get(),
                "anchor": self.anchor_var.get(),
                "content_horizontal": self.content_horizontal_var.get(),
                "content_vertical": self.content_vertical_var.get(),
                "resize_mode": self.resize_mode_var.get(),
                "scale_filter": self.scale_filter_var.get(),
                "background": self.background_var.get().strip(),
                "output_format": self.output_format_var.get(),
                "collision_policy": self.collision_policy_var.get(),
                "minecraft_export": self.minecraft_export_var.get(),
                "minecraft_namespace": self.minecraft_namespace_var.get().strip(),
                "minecraft_size": self.minecraft_size_var.get(),
                "generate_model_json": self.generate_model_json_var.get(),
            }
        )
        for key, variable in (
            ("width", self.width_var),
            ("height", self.height_var),
            ("quality", self.quality_var),
        ):
            try:
                candidate = int(variable.get())
                maximum = 100 if key == "quality" else 16384
                if 1 <= candidate <= maximum:
                    settings[key] = candidate
            except ValueError:
                pass
        try:
            settings["thumbnail_size"] = int(self.thumbnail_size_var.get())
        except (ValueError, tk.TclError):
            pass
        try:
            settings["page_size"] = int(self.page_size_var.get())
        except (ValueError, tk.TclError):
            pass
        try:
            parse_background_color(str(settings["background"]))
        except ValueError:
            settings["background"] = self.settings.get("background", "auto")
        return settings

    def close(self) -> None:
        if self.worker_thread and self.worker_thread.is_alive():
            if messagebox.askyesno(
                "Cancel image processing?",
                "Processing is still running. Cancel it and close the window?",
            ):
                self.close_when_done = True
                self.cancel_event.set()
                self.cancel_button.configure(state="disabled")
            return
        self._save_and_close()

    def _save_and_close(self) -> None:
        try:
            save_settings(self._current_settings())
        except (OSError, TypeError, ValueError) as error:
            messagebox.showwarning("Could not save settings", str(error))
        self.root.unbind_all("<MouseWheel>")
        self.root.unbind_all("<Button-4>")
        self.root.unbind_all("<Button-5>")
        if self.scan_after_id:
            self.root.after_cancel(self.scan_after_id)
            self.scan_after_id = None
        self.root.destroy()


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "directory", nargs="?", type=Path, help="Image folder to scan on startup"
    )
    args = parser.parse_args()

    root = tk.Tk()
    ImageCanvasResizer(root, args.directory)
    root.mainloop()


if __name__ == "__main__":
    main()
