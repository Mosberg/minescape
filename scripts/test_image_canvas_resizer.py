import json
import queue
import sys
import tempfile
import threading
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from image_canvas_resizer import (
    ImageCanvasResizer,
    align_visible_content,
    canvas_position,
    commit_without_overwrite,
    image_dimensions,
    load_settings,
    make_canvas,
    minecraft_asset_name,
    minecraft_output_path,
    minecraft_sidecar_contents,
    output_path_for,
    preview_image,
    resolve_output_paths,
    save_resized_canvas,
    scan_images,
    save_settings,
)


class ImageCanvasResizerTests(unittest.TestCase):
    def test_canvas_anchors_place_pixels_at_expected_positions(self):
        self.assertEqual((0, 0), canvas_position((2, 2), (6, 6), "Top left"))
        self.assertEqual((2, 2), canvas_position((2, 2), (6, 6), "Center"))
        self.assertEqual((4, 4), canvas_position((2, 2), (6, 6), "Bottom right"))
        self.assertEqual((-2, -2), canvas_position((6, 6), (2, 2), "Center"))

    def test_canvas_expands_with_transparency_without_scaling_source(self):
        source = Image.new("RGBA", (2, 1), (255, 0, 0, 255))
        canvas = make_canvas(source, 4, 3, "Center", "PNG")

        self.assertEqual((4, 3), canvas.size)
        self.assertEqual((255, 0, 0, 255), canvas.getpixel((1, 1)))
        self.assertEqual((0, 0, 0, 0), canvas.getpixel((0, 0)))

    def test_visible_content_alignment_uses_alpha_bounds_and_keeps_axes_independent(self):
        source = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
        source.putpixel((1, 2), (255, 0, 0, 255))
        source.putpixel((2, 3), (255, 0, 0, 128))

        aligned = align_visible_content(source, "Right", "Keep")

        self.assertEqual((0, 0, 0, 0), aligned.getpixel((1, 2)))
        self.assertEqual((255, 0, 0, 255), aligned.getpixel((6, 2)))
        self.assertEqual((255, 0, 0, 128), aligned.getpixel((7, 3)))

    def test_canvas_alignment_moves_content_without_changing_canvas_size(self):
        source = Image.new("RGBA", (4, 4), (0, 0, 0, 0))
        source.putpixel((1, 1), (12, 34, 56, 255))
        source.putpixel((2, 2), (12, 34, 56, 255))

        canvas = make_canvas(
            source, 8, 8, "Top left", "PNG", content_horizontal="Center",
            content_vertical="Bottom",
        )

        self.assertEqual((8, 8), canvas.size)
        self.assertEqual((12, 34, 56, 255), canvas.getpixel((3, 6)))
        self.assertEqual((12, 34, 56, 255), canvas.getpixel((4, 7)))
        self.assertEqual((0, 0, 0, 0), canvas.getpixel((1, 1)))

    def test_visible_alignment_keeps_fully_opaque_and_empty_images_unchanged(self):
        opaque = Image.new("RGBA", (3, 2), (1, 2, 3, 255))
        empty = Image.new("RGBA", (3, 2), (0, 0, 0, 0))

        self.assertEqual(opaque, align_visible_content(opaque, "Right", "Bottom"))
        self.assertEqual(empty, align_visible_content(empty, "Center", "Middle"))

    def test_canvas_crops_using_selected_anchor(self):
        source = Image.new("RGB", (4, 1), "red")
        canvas = make_canvas(source, 2, 1, "Center", "PNG")

        self.assertEqual((2, 1), canvas.size)
        self.assertEqual((255, 0, 0, 255), canvas.getpixel((0, 0)))
        self.assertEqual((255, 0, 0, 255), canvas.getpixel((1, 0)))

    def test_jpeg_canvas_uses_white_background(self):
        source = Image.new("RGB", (1, 1), (0, 0, 0))
        canvas = make_canvas(source, 3, 3, "Top left", "JPEG")

        self.assertEqual((0, 0, 0), canvas.getpixel((0, 0)))
        self.assertEqual((255, 255, 255), canvas.getpixel((2, 2)))

    def test_exif_orientation_is_reflected_in_dimensions_and_preview(self):
        with tempfile.TemporaryDirectory() as temporary:
            path = Path(temporary) / "rotated.jpg"
            image = Image.new("RGB", (2, 3), "red")
            exif = Image.Exif()
            exif[274] = 6
            image.save(path, exif=exif)

            thumbnail, dimensions = preview_image(path)

            self.assertEqual((3, 2), image_dimensions(path))
            self.assertEqual((3, 2), dimensions)
            self.assertEqual((144, 120), thumbnail.size)

    def test_fit_and_stretch_resize_modes(self):
        source = Image.new("RGBA", (4, 2), (0, 100, 255, 255))
        contained = make_canvas(source, 8, 8, "Center", "PNG", "Fit inside")
        stretched = make_canvas(source, 8, 8, "Center", "PNG", "Stretch")

        self.assertEqual((0, 0, 0, 0), contained.getpixel((0, 0)))
        self.assertEqual((0, 100, 255, 255), contained.getpixel((4, 2)))
        self.assertEqual((0, 100, 255, 255), stretched.getpixel((0, 0)))

    def test_custom_background_is_applied_and_transparency_falls_back_for_jpeg(self):
        source = Image.new("RGBA", (1, 1), (255, 0, 0, 255))
        custom = make_canvas(source, 2, 2, "Top left", "PNG", background="#123456")
        jpeg = make_canvas(source, 2, 2, "Top left", "JPEG", background="transparent")

        self.assertEqual((18, 52, 86, 255), custom.getpixel((1, 1)))
        self.assertEqual((255, 255, 255), jpeg.getpixel((1, 1)))

    def test_gif_output_uses_png_and_scan_excludes_output_directory(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            (root / "nested").mkdir()
            (root / "canvas_resized").mkdir()
            Image.new("RGB", (1, 1)).save(root / "nested" / "sample.gif")
            Image.new("RGB", (1, 1)).save(root / "canvas_resized" / "old.png")
            (root / "ignore.txt").write_text("not an image", encoding="utf-8")

            self.assertEqual(
                [root / "nested" / "sample.gif"],
                scan_images(root, exclude=root / "canvas_resized"),
            )
            self.assertEqual(
                root / "output" / "nested" / "sample.png",
                output_path_for(root / "nested" / "sample.gif", root, root / "output"),
            )

    def test_collision_policies_stop_skip_overwrite_and_number(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            source = root / "source"
            output = root / "output"
            source.mkdir()
            output.mkdir()
            image = source / "icon.png"
            image.touch()
            (output / "icon.png").touch()

            with self.assertRaises(FileExistsError):
                resolve_output_paths([image], source, output, "Stop", "Keep source")
            jobs, skipped = resolve_output_paths([image], source, output, "Skip existing", "Keep source")
            self.assertEqual([], jobs)
            self.assertEqual(1, skipped)
            jobs, skipped = resolve_output_paths([image], source, output, "Overwrite", "Keep source")
            self.assertEqual([(image, output / "icon.png")], jobs)
            self.assertEqual(0, skipped)
            jobs, _ = resolve_output_paths([image], source, output, "Numbered copies", "Keep source")
            self.assertEqual([(image, output / "icon_001.png")], jobs)

    def test_commit_never_replaces_existing_file(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            staged = root / "staged.png"
            destination = root / "result.png"
            staged.write_bytes(b"new")
            destination.write_bytes(b"old")

            with self.assertRaises(FileExistsError):
                commit_without_overwrite(staged, destination)
            self.assertEqual(b"old", destination.read_bytes())
            self.assertEqual(b"new", staged.read_bytes())

            destination.unlink()
            commit_without_overwrite(staged, destination)
            self.assertEqual(b"new", destination.read_bytes())
            self.assertFalse(staged.exists())

    def test_forced_output_format_detects_duplicate_names(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            source = root / "source"
            source.mkdir()
            png = source / "icon.png"
            jpeg = source / "icon.jpg"
            png.touch()
            jpeg.touch()

            with self.assertRaisesRegex(ValueError, "duplicate output"):
                resolve_output_paths([png, jpeg], source, root / "output", "Stop", "PNG")

    def test_minecraft_asset_paths_and_modern_item_resources(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            source = root / "Golden Bar.png"
            texture = minecraft_output_path(source, root / "resources", "Item texture", "minescape")
            self.assertEqual(
                root / "resources" / "assets" / "minescape" / "textures" / "item" / "golden_bar.png",
                texture,
            )
            self.assertEqual(
                "golden_bar",
                minecraft_asset_name(source),
            )
            sidecars = minecraft_sidecar_contents(texture, "Item texture", "minescape")
            self.assertEqual(
                {
                    root / "resources" / "assets" / "minescape" / "models" / "item" / "golden_bar.json",
                    root / "resources" / "assets" / "minescape" / "items" / "golden_bar.json",
                },
                set(sidecars),
            )
            self.assertEqual(
                "minescape:item/golden_bar",
                sidecars[root / "resources" / "assets" / "minescape" / "items" / "golden_bar.json"]
                ["model"]["model"],
            )

    def test_minecraft_block_export_generates_simple_block_resources(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            texture = minecraft_output_path(
                root / "altar.png", root / "resources", "Block texture", "minescape"
            )
            sidecars = minecraft_sidecar_contents(texture, "Block texture", "minescape")

            self.assertEqual(
                {
                    root / "resources" / "assets" / "minescape" / "models" / "block" / "altar.json",
                    root / "resources" / "assets" / "minescape" / "blockstates" / "altar.json",
                    root / "resources" / "assets" / "minescape" / "items" / "altar.json",
                },
                set(sidecars),
            )
            self.assertEqual(
                "minescape:block/altar",
                sidecars[root / "resources" / "assets" / "minescape" / "blockstates" / "altar.json"]
                ["variants"][""]["model"],
            )

    def test_minecraft_collision_policy_checks_generated_sidecars_as_a_group(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            source_root = root / "source"
            source_root.mkdir()
            source = source_root / "icon.png"
            source.touch()
            texture = minecraft_output_path(
                source, root / "output", "Item texture", "minescape"
            )
            sidecar = next(iter(minecraft_sidecar_contents(texture, "Item texture", "minescape")))
            sidecar.parent.mkdir(parents=True)
            sidecar.touch()

            with self.assertRaises(FileExistsError):
                resolve_output_paths(
                    [source], source_root, root / "output", "Stop", "PNG",
                    "Item texture", "minescape", True,
                )
            jobs, skipped = resolve_output_paths(
                [source], source_root, root / "output", "Skip existing", "PNG",
                "Item texture", "minescape", True,
            )
            self.assertEqual([], jobs)
            self.assertEqual(1, skipped)
            jobs, _ = resolve_output_paths(
                [source], source_root, root / "output", "Numbered copies", "PNG",
                "Item texture", "minescape", True,
            )
            self.assertEqual("icon_001.png", jobs[0][1].name)

    def test_minecraft_numbered_exports_resolve_duplicate_source_basenames(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            source_root = root / "source"
            first = source_root / "one" / "icon.png"
            second = source_root / "two" / "icon.png"
            first.parent.mkdir(parents=True)
            second.parent.mkdir(parents=True)
            first.touch()
            second.touch()

            jobs, _ = resolve_output_paths(
                [first, second], source_root, root / "output", "Numbered copies", "PNG",
                "Item texture", "minescape", True,
            )

            self.assertEqual(["icon.png", "icon_001.png"], [path.name for _, path in jobs])

    def test_batch_writes_minecraft_texture_and_optional_json_resources(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            source = root / "source.png"
            Image.new("RGBA", (2, 2), (25, 50, 75, 255)).save(source)
            output_root = root / "resources"
            destination = minecraft_output_path(
                source, output_root, "Item texture", "minescape"
            )
            app = ImageCanvasResizer.__new__(ImageCanvasResizer)
            app.worker_queue = queue.Queue()
            app.cancel_event = threading.Event()

            app._run_batch(
                [(source, destination)],
                {
                    "width": 16,
                    "height": 16,
                    "anchor": "Center",
                    "content_horizontal": "Keep",
                    "content_vertical": "Keep",
                    "resize_mode": "Fit inside",
                    "scale_filter": "Nearest neighbor",
                    "background": "transparent",
                    "output_format": "PNG",
                    "quality": 90,
                    "collision_policy": "Stop",
                    "minecraft_export": "Item texture",
                    "minecraft_namespace": "minescape",
                    "generate_model_json": True,
                },
                0,
            )

            events = [app.worker_queue.get_nowait(), app.worker_queue.get_nowait()]
            self.assertEqual("progress", events[0][0])
            self.assertEqual("done", events[1][0])
            self.assertTrue(destination.is_file())
            with Image.open(destination) as exported:
                self.assertEqual((16, 16), exported.size)
                self.assertEqual("PNG", exported.format)
            definition = output_root / "assets" / "minescape" / "items" / "source.json"
            model = output_root / "assets" / "minescape" / "models" / "item" / "source.json"
            self.assertEqual(
                "minescape:item/source",
                json.loads(definition.read_text(encoding="utf-8"))["model"]["model"],
            )
            self.assertTrue(model.is_file())

    def test_gif_save_uses_first_frame_and_writes_png(self):
        with tempfile.TemporaryDirectory() as temporary:
            source_path = Path(temporary) / "animated.gif"
            target_path = Path(temporary) / "first_frame.png"
            frames = [Image.new("RGB", (1, 1), color) for color in ("red", "blue")]
            frames[0].save(source_path, save_all=True, append_images=frames[1:], duration=100, loop=0)

            save_resized_canvas(source_path, target_path, 2, 2, "Top left")

            with Image.open(target_path) as result:
                self.assertEqual("PNG", result.format)
                self.assertEqual((255, 0, 0, 255), result.convert("RGBA").getpixel((0, 0)))

    def test_invalid_canvas_dimensions_are_rejected(self):
        with self.assertRaises(ValueError):
            make_canvas(Image.new("RGB", (1, 1)), 0, 1, "Center", "PNG")

    def test_settings_round_trip_and_reject_invalid_values(self):
        with tempfile.TemporaryDirectory() as temporary:
            settings_path = Path(temporary) / "settings.json"
            settings = load_settings(settings_path)
            settings["width"] = 256
            settings["resize_mode"] = "Fit inside"
            settings["background"] = "#112233"
            settings["content_horizontal"] = "Right"
            settings["scale_filter"] = "Nearest neighbor"
            settings["minecraft_export"] = "Item texture"
            settings["generate_model_json"] = True
            save_settings(settings, settings_path)
            self.assertEqual(settings, load_settings(settings_path))

            settings["width"] = 0
            with self.assertRaisesRegex(ValueError, "Width"):
                save_settings(settings, settings_path)


if __name__ == "__main__":
    unittest.main()
