import os
from PIL import Image

TARGET_WIDTH = 1200
TARGET_HEIGHT = 630

SOURCE_DIR = "images/ai"
TARGET_DIR = "site/src/jsMain/resources/public/ai"
VALID_EXTENSIONS = (".png", ".jpg", ".jpeg", ".webp", ".bmp", ".tiff")


def convert_images():
    os.makedirs(TARGET_DIR, exist_ok=True)
    files = sorted(f for f in os.listdir(SOURCE_DIR) if f.lower().endswith(VALID_EXTENSIONS))
    print(f"Found {len(files)} images to process in {SOURCE_DIR}.")

    converted = 0
    for filename in files:
        source_path = os.path.join(SOURCE_DIR, filename)
        target_filename = os.path.splitext(filename)[0] + ".webp"
        target_path = os.path.join(TARGET_DIR, target_filename)

        with Image.open(source_path) as img:
            orig_w, orig_h = img.size
            scale_factor = max(TARGET_WIDTH / orig_w, TARGET_HEIGHT / orig_h)
            new_w = round(orig_w * scale_factor)
            new_h = round(orig_h * scale_factor)

            img_resized = img.resize((new_w, new_h), Image.Resampling.LANCZOS)

            left = (new_w - TARGET_WIDTH) // 2
            top = (new_h - TARGET_HEIGHT) // 2
            right = left + TARGET_WIDTH
            bottom = top + TARGET_HEIGHT

            img_final = img_resized.crop((left, top, right, bottom))
            img_final.save(target_path, "WEBP", quality=80, method=6)
            converted += 1
            print(f"Processed {filename}: {orig_w}x{orig_h} -> {TARGET_WIDTH}x{TARGET_HEIGHT} ({target_path})")

    print(f"Successfully converted {converted} images to {TARGET_DIR}")


if __name__ == "__main__":
    convert_images()
