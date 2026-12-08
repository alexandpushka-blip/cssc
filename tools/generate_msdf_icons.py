"""Generate UI MSDFs directly from the supplied SVG paths with msdfgen 1.13.1.

Usage: python tools/generate_msdf_icons.py /path/to/msdfgen.exe
The official Windows release SHA256 is recorded in tools/icons/README.md.
"""
from pathlib import Path
import subprocess
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent
SOURCE = ROOT / "icons" / "source"
OUTPUT = ROOT.parent / "src/client/resources/assets/templar/textures/ui/icons"
ICONS = {
    "person": "noun_Human_6938077.svg",
    "eye_outline": "noun_Eye_8112407.svg",
    "eye": "noun_Eye_8430837.svg",
    "run": "noun_run_1651221.svg",
    "sword": "noun_Sword_5248392.svg",
}

def main():
    executable = sys.argv[1] if len(sys.argv) > 1 else "msdfgen"
    OUTPUT.mkdir(parents=True, exist_ok=True)
    normalized = ROOT / "icons" / "normalized"
    normalized.mkdir(parents=True, exist_ok=True)
    for name, filename in ICONS.items():
        document = ET.parse(SOURCE / filename)
        paths = []
        for element in document.iter():
            if element.tag.rsplit("}", 1)[-1] == "path":
                path = element.attrib["d"].strip()
                # Every source path starts in its own coordinate system.
                if path.startswith("m"):
                    path = "M" + path[1:]
                paths.append(path)
        if name == "run":
            # The running SVG's only non-path geometry is its circular head.
            # Its transform rotates the circle about (74, 18), preserving radius.
            paths.append("M 83 18 A 9 9 0 1 1 65 18 A 9 9 0 1 1 83 18 Z")
        svg = ET.Element("svg", {"xmlns": "http://www.w3.org/2000/svg", "viewBox": "0 0 100 100"})
        ET.SubElement(svg, "path", {"d": " ".join(paths), "fill-rule": "evenodd"})
        input_path = normalized / f"{name}.svg"
        ET.ElementTree(svg).write(input_path, encoding="utf-8", xml_declaration=True)
        subprocess.run([
            executable, "msdf", "-svg", str(input_path), "-dimensions", "144", "144",
            "-pxrange", "24", "-autoframe", "-fillrule", "evenodd", "-scanline",
            "-o", str(OUTPUT / f"{name}-msdf.png"),
            "-testrender", str(normalized / f"{name}-preview.png"), "288", "288",
        ], check=True)
        print(name)

    for svg in sorted(SOURCE.glob("source-*.svg")):
        name = svg.stem.removeprefix("source-")
        subprocess.run([
            executable, "msdf", "-svg", str(svg), "-dimensions", "144", "144",
            "-pxrange", "24", "-autoframe", "-scanline",
            "-o", str(OUTPUT / f"{name}-msdf.png"),
        ], check=True)
        print(name)

if __name__ == "__main__":
    main()
