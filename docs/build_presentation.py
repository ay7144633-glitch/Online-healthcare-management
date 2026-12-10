from pathlib import Path

from PIL import Image
from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.util import Inches

ROOT = Path(__file__).resolve().parent
SLIDES = ROOT / "rendered-slides"
PDF_PATH = ROOT / "presentation.pdf"
PPTX_PATH = ROOT / "presentation.pptx"
WIDTH, HEIGHT = 13.333, 7.5


def rendered_slides() -> list[Path]:
    paths = sorted(SLIDES.glob("slide-*.png"), key=lambda path: int(path.stem.rsplit("-", 1)[1]))
    if not paths:
        raise FileNotFoundError(f"No rendered slides found in {SLIDES}")
    return paths


def build_pdf(slide_paths: list[Path]) -> None:
    images = []
    for path in slide_paths:
        with Image.open(path) as image:
            images.append(image.convert("RGB"))
    images[0].save(
        PDF_PATH,
        format="PDF",
        resolution=120,
        save_all=True,
        append_images=images[1:],
    )


def build_pptx(slide_paths: list[Path]) -> None:
    presentation = Presentation()
    presentation.slide_width = Inches(WIDTH)
    presentation.slide_height = Inches(HEIGHT)
    blank = presentation.slide_layouts[6]
    for path in slide_paths:
        slide = presentation.slides.add_slide(blank)
        slide.background.fill.solid()
        slide.background.fill.fore_color.rgb = RGBColor(255, 255, 255)
        slide.shapes.add_picture(str(path), Inches(0), Inches(0), Inches(WIDTH), Inches(HEIGHT))
    presentation.save(PPTX_PATH)


def main() -> None:
    slides = rendered_slides()
    build_pdf(slides)
    build_pptx(slides)
    print(f"Created {PDF_PATH.name} and {PPTX_PATH.name} ({len(slides)} slides)")


if __name__ == "__main__":
    main()
