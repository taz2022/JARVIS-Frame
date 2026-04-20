# JARVIS Glasses Mule v2 — Hardware Guide

## What this is

A parametric, 3D-printable glasses frame built as a **mule** — a form-check
and electronics-packaging study, not a finished consumer product.

Improvements over v1 (ChatGPT-generated, blocky, non-functional):
- **Working barrel hinges** — three interlocking knuckles per side, M2 pin.
- **Nose pads** — integrated, angled 22° inward and 8° back, anchored to the
  rim via a smooth hull arm.
- **Ear bends** — 28 mm temple tip bent 35° downward, so the temples actually
  hook behind your ears.
- **Real partitioning** — five separate printable parts, no fused geometry.
- **Realistic electronics placement** — camera on the front-lateral corner
  of the right temple (forward-facing, like Ray-Ban Meta), display pod
  *inside* the right temple with a cosmetic HUD arm stub, battery pod at
  the tip of the left temple for weight balance, button on the outside of
  the left temple where your thumb actually falls.

## What this is *not*

- A finished product. The nose pads are rigid (real glasses have silicone
  on adjustable wire arms); you won't want to wear this for eight hours.
- An optical design. The "HUD arm" is cosmetic — a stub showing roughly
  where a waveguide or prism would emit. No light path is modeled.
- Print-tested. The file has been designed carefully with realistic
  tolerances for FDM, but the first print will teach you things. Expect
  to tune `hinge_pin_fit` (currently 0.4 mm oversize) based on your
  printer's dimensional accuracy.

## Parts

| Part          | Count | Approx. print time (0.2 mm, PETG) |
|---------------|-------|-----------------------------------|
| Front frame   | 1     | ~2 h                              |
| Right temple  | 1     | ~1.5 h                            |
| Left temple   | 1     | ~1.5 h                            |
| Right cover   | 1     | ~5 min                            |
| Left cover    | 1     | ~10 min (bigger)                  |

## Opening the file

1. Install OpenSCAD (free: https://openscad.org).
2. Open `jarvis_glasses_mule_v2.scad`.
3. The top of the file has a `render_mode` variable — set it to:
   - `"assembled"` to see the whole thing on screen (use this first to check
     it looks roughly right).
   - `"print_plate"` to see all parts laid flat for printing.
   - `"front"`, `"temple_left"`, `"temple_right"`, `"cover_left"`,
     `"cover_right"` to render one part at a time for individual STL export.
4. F5 to preview, F6 to render, F7 to export STL.

## Print settings (starting point)

| Setting         | Value                                             |
|-----------------|---------------------------------------------------|
| Material        | PETG preferred. PLA+ OK. Avoid plain PLA — too brittle at the hinge knuckles and ear-bend stress riser. |
| Layer height    | 0.2 mm                                            |
| Perimeters      | 4                                                 |
| Top/bottom      | 5 layers                                          |
| Infill          | 25% gyroid                                        |
| Print speed     | 40–50 mm/s on the outer walls                     |
| Supports        | **Off for front frame and temples** in the `print_plate` orientation. The hinge cylinders are horizontal in this orientation — slicer will add ~4 mm of support under each of the four knuckles, which is trivial to remove. |
| Build plate     | Glue stick or PEI for PETG                        |

Print orientations (set by `render_mode = "print_plate"`):
- **Front frame:** front face on the bed, nose pads and hinge tabs pointing
  up. Flat, stable, no supports under the rim body.
- **Temples:** lateral (outer) face on the bed, medial face (with the
  electronics cover recess) facing up. This way the pocket cavity opens
  upward — no bridging needed, the cover just drops in.
- **Covers:** flat on the bed, either face up.

## Assembly

1. **Clean up the hinge holes.** Run a #48 drill (1.93 mm) through each
   of the three knuckle holes per hinge. This clears any slight droop and
   ensures the M2 screw threads cleanly.

2. **Test-fit the hinge.** The temple's middle knuckle should drop into
   the gap between the frame's two knuckles with ~0.2 mm of side-to-side
   clearance. If it binds, sand the faces of the temple knuckle lightly
   until it moves freely. If it flops loose, increase `hinge_clearance`
   in the `.scad` file (try 0.15) and reprint the affected parts.

3. **Install the hinge pin.** Thread an M2 × 10 mm button-head machine
   screw down through the top knuckle, through the temple's middle knuckle,
   and into the bottom knuckle. The screw threads self-tap into PETG well
   enough that a nut isn't required. If you do want a nut, the bottom
   knuckle's hole is a plain through-hole — hold a nut underneath with
   tweezers while tightening.

4. **Trial fit.** Open and close each temple through its full range of
   motion. You should get ~100° of travel, enough for "folded" and "worn"
   positions. If the temple's ear bend catches on the nose pad when folded,
   adjust `temple_splay` or reprint with a smaller bend angle.

5. **Electronics.** Drop the display pod and battery pod into their
   pockets. If they rattle, use a dab of silicone or double-sided foam
   tape. Snap the covers into the recesses — friction fit; they can be
   removed with a fingernail or thin spudger.

## Known caveats

- **Temple thickness is 8 mm** — chunkier than real smart glasses, but
  necessary to fit a 3.5 mm-deep electronics pocket plus walls and a
  flush cover. Commercial products (Ray-Ban Meta, Focals) get thinner
  pockets by using SLS or injection molding with 0.8 mm walls; FDM needs
  more meat.
- **No cable routing.** The two temples' electronics need to talk to each
  other somehow — in the real product that's a flex PCB that runs up the
  brow and across the bridge. This mule has no channel for that yet.
  Add one if you're ready to route real cables.
- **Nose pads are rigid and small.** They'll feel hard after a few minutes.
  If you want to iterate, print them separately in TPU and glue them on,
  or design a two-part pad with a silicone insert.
- **No hinge detent.** The temples swing freely and don't click into open
  or closed positions. If you want detents, add a small bump feature to
  the face of the frame knuckles and a matching divot on the temple
  knuckle — couple of lines of OpenSCAD.

## Tuning parameters

If the first print's hinges are too tight or loose, adjust these in the
`.scad` file and reprint only the affected part:

| Variable           | Increase → effect         | Default |
|--------------------|---------------------------|---------|
| `hinge_pin_fit`    | Looser pin in the hole    | 0.4 mm  |
| `hinge_clearance`  | More gap between knuckles | 0.2 mm  |
| `slop`             | Looser pocket fit         | 0.3 mm  |
| `cover_fit_slop`   | Cover sits looser in recess | 0.2 mm |

If the whole frame is too narrow or wide for your face, change `lens_w`
or `bridge_w`. The model is fully parametric — every downstream dimension
re-derives.
