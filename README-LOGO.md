# Logo Assets

## Files

| File | Description |
|------|-------------|
| `logo.svg` | Light-mode full logo (icon + wordmark + tagline) — 1024×1024 |
| `logo-dark.svg` | Dark-mode full logo (icon + wordmark) — 1024×1024 |

## Design Concept

- **Two smartphones facing each other** — represents the P2P (Lender ↔ Renter) connection.
- **Circular arrows between devices** — represents the rental cycle / monthly installments and the 5-month lock-in loop.
- **Center shield/check badge** — represents KYC verification, box verification, and trust.
- **Color gradient** — Blue (`#2563eb`) to Purple (`#7c3aed`) conveys trust, technology, and premium feel.
- **Clean, scalable** — pure SVG, works from favicon to billboard.

## Usage

**Android App Icon (launcher)**
1. Open Android Studio → New → Image Asset → Asset Type: Launcher Icons
2. Source path: select `logo.svg` (or export PNGs from it at 48×48, 72×72, 96×96, 144×144, 192×192, 512×512)
3. Enable legacy launcher icons for older Android versions
4. Background color: `#0f172a` (dark) or `#ffffff` (light)

**Export PNGs from SVG**
```bash
# Using ImageMagick
convert -background none logo.svg -resize 512x512 icon-512.png
convert -background none logo.svg -resize 192x192 icon-192.png
convert -background none logo.svg -resize 48x48 icon-48.png
```

**Wordmark only** — use the bottom text layer (`PHONE RENT`) separately for headers/sign-in screens.

**Color palette**
- Primary: `#2563eb` (Blue)
- Secondary: `#7c3aed` (Purple)
- Accent: `#22d3ee` (Cyan)
- Dark bg: `#0f172a`
- Light bg: `#ffffff`
