# Interface icon sources

`source` preserves the five SVGs supplied by the user and their credits.
`normalized` combines each icon's vector paths into one SVG for msdfgen; the
attribution text is kept in the original SVG and in `source/ATTRIBUTION.txt`.

Regenerate with:

```
python tools/generate_msdf_icons.py C:/path/to/msdfgen.exe
```

Generator: [msdfgen 1.13.1](https://github.com/Chlumsky/msdfgen/releases/tag/v1.13.1),
official `msdfgen-1.13.1-win64.zip`, SHA256:
`f02241793bc15d3a0567046fea21c47c7c0d022ce2bbe4d3752da92f135a0371`.

The runtime reads RGB MSDF textures at 144 × 144 with a 24px distance range and
linear filtering. Geometry comes directly from the SVG curves, including holes.
