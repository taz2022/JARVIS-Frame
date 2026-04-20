# JARVIS Glasses Mule v2 — Bill of Materials

## Fasteners (required to assemble the frame)

| Item                           | Qty | Notes                                |
|--------------------------------|-----|--------------------------------------|
| M2 × 10 mm button-head screw   | 2   | Stainless or zinc. Hinge pins.       |
| M2 hex nut (optional)          | 2   | Only if you prefer mechanical nut over self-tapping into the printed knuckle. |

## Filament

| Item                           | Qty | Notes                                |
|--------------------------------|-----|--------------------------------------|
| PETG, any color                | ~40 g | Preferred. Flexible enough for the ear bend, strong at the hinge. |
| PLA+                           | alt  | Works but more brittle at the hinge. Avoid plain PLA. |

## Electronics (for a functional prototype — not required for the mule itself)

This BOM reflects the *electronics placeholders* the frame is sized for.
Swap any of these for parts you actually have on hand; the pocket
dimensions are tuned around these rough sizes.

### Right temple — display + camera

| Item                              | Target size           | Notes                                   |
|-----------------------------------|-----------------------|-----------------------------------------|
| Micro-display module              | ~28 × 6 × 3.5 mm      | e.g., JBD 0.13" micro-LED, or equivalent. Pocket fits anything in this envelope. |
| Optical waveguide / prism         | n/a in v2             | The HUD arm is a cosmetic stub only; real optics are out of scope. |
| Forward-facing camera module      | 7 mm Ø × 9 mm         | Any small UVC or CSI camera barrel fits the current cylindrical cut. |
| MCU / flex PCB for display drive  | fits in pocket        | Share pocket volume with display.       |

### Left temple — battery + control

| Item                              | Target size           | Notes                                   |
|-----------------------------------|-----------------------|-----------------------------------------|
| LiPo pouch cell                   | ~45 × 7 × 3.5 mm      | ~300–400 mAh at this size.              |
| Tactile pushbutton                | 6 mm round            | Through-hole via `button_d` cut.        |
| Power management (TP4056 or similar) | fits alongside battery | Mount to the battery's flat side.    |

### Frame (no electronics in MVP)

The front frame has no electronics pockets in v2. If you want to add a
center-bridge IMU or ambient light sensor, run a pocket off the back of
the brow strip — the geometry has room.

### Connecting the two sides

Real smart glasses use a flex PCB that runs **up the temple, across the
brow strip, and down the other temple.** v2 does NOT model this cable
channel. If you're building a functional prototype, either:
- Design and re-print with a 1.5 × 1 mm groove along the top of each
  temple and under the brow strip, or
- Route the cable externally as a one-off.

## Adhesives / finishing (optional)

| Item                           | Use                                  |
|--------------------------------|--------------------------------------|
| Cyanoacrylate (CA, super glue) | Locking electronics covers if friction fit loosens |
| Silicone RTV                   | Backing pad for the rigid nose pads |
| Nylon M2 washer                | Optional, under the screw head to avoid marring the plastic |
| 600-grit sandpaper             | Smoothing hinge knuckle faces       |

## Tools

- 1.5 mm hex driver (for M2 button-head screws)
- 1.93 mm (#48) drill bit — for cleaning hinge holes after print
- Thin spudger or fingernail — for removing covers
- Calipers — for measuring your printer's tolerance reality
