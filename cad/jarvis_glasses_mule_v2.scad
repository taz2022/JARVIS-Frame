// =============================================================================
// JARVIS Glasses Mule v2
// =============================================================================
// A parametric, printable mule for the JARVIS Frame smart-glasses project.
//
// Improvements over v1:
//   - Working barrel hinges (M2 pin, 3 interlocking knuckles per side)
//   - Integrated nose pads (angled inward toward the wearer's face)
//   - Ear bends on both temples
//   - Five separate printable parts — no fused / unprintable geometry
//   - Realistic electronics placement (camera front-lateral, display inside
//     temple with HUD stub, battery at temple tip for weight balance)
//
// COORDINATE CONVENTION
//   +X = wearer's right        +Y = wearer's front (out toward world)
//   +Z = up                    origin at midpoint of nose bridge, front face
//
// PRINT SETTINGS (starting point — tune to your printer)
//   Material:    PETG preferred (more forgiving than PLA for hinges and
//                the ear-bend stress riser). PLA+ also fine.
//   Layer:       0.2 mm
//   Walls:       4 perimeters
//   Infill:      25% gyroid
//   Orientation: lay flat on the bed as shown by render_mode = "print_plate"
//   Supports:    NONE needed for any part
//
// BILL OF MATERIALS
//   2 x M2 x 10 mm button-head machine screw   (hinge pins)
//   2 x M2 hex nut                              (press-fit into bottom
//                                                knuckle — optional, the
//                                                screw self-taps into PETG
//                                                reliably without a nut)
//
// HONESTY
//   This is a mule, not a finished product. The HUD arm is a cosmetic stub,
//   not a real waveguide. Nose pads are rigid — real glasses have silicone
//   pads on adjustable arms; for a mule the rigid version just has to not
//   hurt during a 2-minute fit check. Print tolerances may need tweaking
//   per-printer; the first print WILL teach you something.
// =============================================================================


// -----------------------------------------------------------------------------
// CONFIG — edit these and the whole model updates
// -----------------------------------------------------------------------------

// Which view to render. Switch and preview (F5) in OpenSCAD.
//   "assembled"    — all parts in wearable position (visual fit check)
//   "print_plate"  — all parts laid flat, spaced for printing
//   "front"        — front frame only
//   "temple_left"  — left temple (battery + button side) only
//   "temple_right" — right temple (display + camera side) only
//   "cover_left"   — left temple electronics cover
//   "cover_right"  — right temple electronics cover
render_mode = "assembled";

// --- Frame geometry (mm) ---
lens_w            = 52;
lens_h            = 38;
lens_corner_r     = 4;      // inside corner radius of the lens opening
bridge_w          = 18;     // gap between lenses at the nose
rim_t             = 2.5;    // rim material thickness
rim_d             = 5;      // rim depth (front-to-back)
rim_outer_r       = 5;      // outside corner rounding
brow_strip_h      = 3.5;    // added strip across the top of the bridge

// --- Nose pads ---
nose_pad_w        = 6;
nose_pad_h        = 13;
nose_pad_t        = 2.5;
nose_pad_in_angle = 22;     // degrees inward (toward face)
nose_pad_bk_angle = 8;      // degrees backward (top further from face)
nose_pad_gap      = 14;     // horizontal distance between pad centers
nose_pad_z_off    = -3;     // vertical offset below frame center

// --- Hinge (barrel, M2 pin) ---
hinge_pin_d       = 2.0;
hinge_pin_fit     = 0.4;    // hole oversize — larger = freer pin, looser wobble
hinge_knuckle_od  = 5.5;
hinge_knuckle_h   = 3.0;    // per-knuckle Z height
hinge_clearance   = 0.2;    // gap between moving knuckles
hinge_tab_l       = 4.0;    // length of connecting tab from rim to knuckle

// --- Temples ---
temple_t          = 8.0;    // thickness (X at the wearer's head) — wide enough
                            // to fit a pocket + cover + wall on the medial side
temple_h          = 8.5;    // vertical dimension (Z)
temple_r          = 1.5;    // corner rounding
straight_len      = 105;    // hinge to start of ear bend
bend_len          = 28;     // ear-bend segment length
bend_angle        = 35;     // degrees of downward bend at the ear
temple_taper      = 0.80;   // the bend section is this fraction of the straight cross-section
temple_splay      = 6;      // outward splay angle (fits head width) — assembly only

// --- Right-temple electronics ---
display_pod_l     = 28;
display_pod_w     = 3.5;    // pocket depth into the temple (X direction)
display_pod_h     = 6;
display_pod_y_off = 10;     // back from hinge to leading edge of pocket
hud_arm_l         = 7;      // stub length, inward toward lens
hud_arm_od        = 3.5;
camera_d          = 7;      // camera module barrel diameter
camera_l          = 9;      // barrel length
camera_y_off      = 3;      // back from front face of temple

// --- Left-temple electronics ---
battery_pod_l     = 45;
battery_pod_w     = 3.5;
battery_pod_h     = 7;
battery_y_off     = 72;     // back from hinge (toward tip — weight balance)
button_d          = 6;
button_h          = 1.5;    // protrudes this much from the temple surface
button_y_off      = 25;     // back from hinge (thumb reach)

// --- Covers (snap-in electronics access) ---
cover_thickness   = 1.6;    // material depth of the cover plate
cover_inset       = 0.4;    // cover edge is this far inside the pocket edge per side
cover_lip         = 0.8;    // recess depth for the cover (cover sits flush with surface)

// --- Print tolerances ---
slop              = 0.3;    // general FDM fit allowance
wall_min          = 1.5;    // minimum wall thickness over pockets

// Rendering smoothness
$fn = $preview ? 32 : 72;


// -----------------------------------------------------------------------------
// DERIVED — don't edit unless you know what you're doing
// -----------------------------------------------------------------------------

lens_center_x  = bridge_w/2 + rim_t + lens_w/2;          // +/- X of each lens center
frame_half_w   = lens_center_x + lens_w/2 + rim_t;       // outer edge of frame
frame_width    = 2 * frame_half_w;

// Hinge axis placement — OUTSIDE the rim so the hinge tabs are real structure,
// not redundant material inside the rim.
hinge_ax_x     = frame_half_w + 0.5 + hinge_knuckle_od/2;
hinge_ax_y     = -rim_d/4;                                // at back quarter of rim
hinge_z_top    =  (hinge_knuckle_h + hinge_clearance);
hinge_z_mid    =   0;
hinge_z_bot    = -(hinge_knuckle_h + hinge_clearance);

// Temple body starts this far in -Y from its local origin (the hinge axis)
temple_body_start_y = -(hinge_knuckle_od/2 + 1.5);


// -----------------------------------------------------------------------------
// HELPERS
// -----------------------------------------------------------------------------

// 2D rounded rectangle centered at origin
module rr2d(w, h, r) {
    if (r <= 0) square([w, h], center = true);
    else offset(r = r) offset(r = -r) square([w, h], center = true);
}

// 3D rounded brick (axis-aligned, centered at origin)
module rbrick(x, y, z, r) {
    hull() {
        for (sx = [-1,1]) for (sy = [-1,1]) for (sz = [-1,1])
            translate([sx*(x/2 - r), sy*(y/2 - r), sz*(z/2 - r)])
                sphere(r = r, $fn = 20);
    }
}

// Hinge knuckle: cylinder with a central pin hole
module knuckle(h) {
    difference() {
        cylinder(d = hinge_knuckle_od, h = h);
        translate([0, 0, -0.1])
            cylinder(d = hinge_pin_d + hinge_pin_fit, h = h + 0.2);
    }
}


// -----------------------------------------------------------------------------
// FRONT FRAME
// -----------------------------------------------------------------------------

// 2D outline of a single lens rim
module rim_2d() {
    difference() {
        rr2d(lens_w + 2*rim_t, lens_h + 2*rim_t, rim_outer_r);
        rr2d(lens_w, lens_h, lens_corner_r);
    }
}

// Complete 2D outline of the front frame (both rims + bridge strip)
module front_outline_2d() {
    translate([-lens_center_x, 0]) rim_2d();
    translate([ lens_center_x, 0]) rim_2d();
    // Top brow strip bridging the two rims
    translate([0, lens_h/2 + rim_t/2 + brow_strip_h/2 - rim_t/2])
        rr2d(bridge_w + 2*rim_t + 12, brow_strip_h, 1.5);
}

// A single nose pad on one side, anchored to the inner edge of the rim via
// a hull (which gives a smooth, printable arm shape from rim to pad).
module nose_pad(side) {    // side = -1 (left nose pad) or +1 (right)
    // Anchor point: embedded in the inner edge of the lens rim, upper portion
    anchor_x = side * (lens_center_x - lens_w/2 + rim_t/2);
    anchor_y = 0;                          // middle of rim depth
    anchor_z = lens_h/2 * 0.4;             // upper 40% of lens — where face curves for nose

    // Pad's final position: behind the frame, angled inward and slightly back
    pad_x = side * nose_pad_gap/2;
    pad_y = -rim_d/2 - 2;
    pad_z = nose_pad_z_off;                // usually slightly below center

    hull() {
        translate([anchor_x, anchor_y, anchor_z])
            sphere(r = 0.9, $fn = 16);
        translate([pad_x, pad_y, pad_z])
            rotate([nose_pad_bk_angle, 0, side * nose_pad_in_angle])
                rbrick(nose_pad_t, nose_pad_w, nose_pad_h, 0.8);
    }
}

// Hinge assembly on one side of the frame (two knuckles + tabs)
module frame_hinge_side(side) {
    knuckle_x  = side * hinge_ax_x;
    rim_conn_x = side * (frame_half_w - 1);   // tab attaches 1mm inside rim outer edge

    difference() {
        union() {
            // Top knuckle + tab back to rim
            translate([0, 0, hinge_z_top - hinge_knuckle_h/2]) {
                hull() {
                    translate([rim_conn_x, hinge_ax_y, hinge_knuckle_h/2])
                        cube([0.1, rim_d * 0.8, hinge_knuckle_h], center = true);
                    translate([knuckle_x, hinge_ax_y, 0])
                        cylinder(d = hinge_knuckle_od, h = hinge_knuckle_h);
                }
            }
            // Bottom knuckle + tab
            translate([0, 0, hinge_z_bot - hinge_knuckle_h/2]) {
                hull() {
                    translate([rim_conn_x, hinge_ax_y, hinge_knuckle_h/2])
                        cube([0.1, rim_d * 0.8, hinge_knuckle_h], center = true);
                    translate([knuckle_x, hinge_ax_y, 0])
                        cylinder(d = hinge_knuckle_od, h = hinge_knuckle_h);
                }
            }
        }
        // Single through-hole for the M2 pin, spanning both knuckles
        translate([knuckle_x, hinge_ax_y, hinge_z_bot - hinge_knuckle_h/2 - 0.5])
            cylinder(
                d = hinge_pin_d + hinge_pin_fit,
                h = (hinge_z_top - hinge_z_bot) + hinge_knuckle_h + 1
            );
    }
}

// The complete front frame
module front_frame() {
    // Body: extrude the 2D outline along Y (depth)
    rotate([90, 0, 0])
        linear_extrude(height = rim_d, center = true)
            front_outline_2d();

    nose_pad(-1);
    nose_pad( 1);

    frame_hinge_side(-1);
    frame_hinge_side( 1);
}


// -----------------------------------------------------------------------------
// TEMPLE — shared shell geometry, electronics differ per side
// -----------------------------------------------------------------------------
//
// Each temple is designed in its own local frame where:
//   +X = lateral (outside, away from head)
//   -X = medial  (inside, toward head) — where the cover lives
//   +Y = toward the frame (hinge at Y ≈ 0)
//   -Y = toward the ear (body extends in -Y)
//   +Z = up
//
// The right temple uses this frame natively. The left temple is the mirror
// image: we mirror the shell in X when placing / printing it so its electronics
// (different from the right) still end up medial.

// The base temple body (hinge tab + straight section + ear bend)
// Designed with medial = -X.
module temple_shell() {
    // Hinge tab connecting the single middle knuckle to the body
    hull() {
        translate([0, 0, -(hinge_knuckle_h - 2*hinge_clearance)/2])
            cylinder(
                d = hinge_knuckle_od,
                h = hinge_knuckle_h - 2*hinge_clearance
            );
        translate([
            -temple_t/2,
            temple_body_start_y - 0.01,
            -temple_h/2
        ])
            cube([temple_t, 0.1, temple_h]);
    }

    // Straight section — extends from temple_body_start_y in -Y
    translate([0, temple_body_start_y - straight_len/2, 0])
        rbrick(temple_t, straight_len, temple_h, temple_r);

    // Ear bend — continues from end of straight, rotated down about X
    translate([0, temple_body_start_y - straight_len, 0])
        rotate([bend_angle, 0, 0])
            translate([0, -bend_len/2, 0])
                rbrick(
                    temple_t * temple_taper,
                    bend_len,
                    temple_h * temple_taper,
                    temple_r
                );
}

// Temple's single hinge knuckle (the middle one) — already included in
// temple_shell via the hull, but the knuckle itself gets its pin hole
// drilled as a separate subtractive pass below in temple_<side>().
module temple_pin_hole() {
    translate([0, 0, -(hinge_knuckle_h - 2*hinge_clearance)/2 - 0.2])
        cylinder(
            d = hinge_pin_d + hinge_pin_fit,
            h = hinge_knuckle_h - 2*hinge_clearance + 0.4
        );
}

// ----- Right-temple electronics (display pod + camera + HUD arm stub) -----

// Pockets are cut from the medial (-X) side. Layout from medial surface inward:
//   X = -temple_t/2            : medial outer surface (where cover sits)
//   X = -temple_t/2 + cover_t  : pocket inner face (where cover back meets pocket)
//   X = -temple_t/2 + cover_t + pod_w : lateral inner wall starts
//   X = +temple_t/2 - wall_min : min lateral wall
module right_electronics_pockets() {
    pocket_x_center = -temple_t/2 + cover_thickness + display_pod_w/2;
    pocket_y_center = temple_body_start_y - display_pod_y_off - display_pod_l/2;

    // Main pocket cavity (where the display module sits)
    translate([pocket_x_center, pocket_y_center, 0])
        cube([
            display_pod_w + slop,
            display_pod_l + slop,
            display_pod_h + slop
        ], center = true);

    // Recess at medial surface for the cover plate to sit flush
    // Extends from medial surface inward by cover_thickness
    recess_x_center = -temple_t/2 + cover_thickness/2;
    translate([recess_x_center, pocket_y_center, 0])
        cube([
            cover_thickness + 0.02,
            display_pod_l + slop + 2 * cover_inset,
            display_pod_h + slop + 2 * cover_inset
        ], center = true);

    // Camera barrel — through-hole in +Y direction (camera points forward
    // toward the wearer's world). Positioned front-lateral (outer-front corner).
    translate([temple_t/4, temple_body_start_y - camera_y_off, 0])
        rotate([90, 0, 0])
            cylinder(d = camera_d + slop, h = camera_l * 3, center = true);
}

// HUD optical-arm stub — a cosmetic protrusion inward from the temple
// showing roughly where the light path to the lens would run.
module right_hud_arm() {
    stub_y = temple_body_start_y - display_pod_y_off - 4;
    translate([-temple_t/2, stub_y, 0])
        rotate([0, -90, 0])
            cylinder(d = hud_arm_od, h = hud_arm_l);
}

module temple_right() {
    difference() {
        union() {
            temple_shell();
            right_hud_arm();
        }
        temple_pin_hole();
        right_electronics_pockets();
    }
}

// ----- Left-temple electronics (battery + button) -----

module left_electronics_pockets() {
    pocket_x_center = -temple_t/2 + cover_thickness + battery_pod_w/2;
    pocket_y_center = temple_body_start_y - battery_y_off - battery_pod_l/2;

    // Main battery pocket
    translate([pocket_x_center, pocket_y_center, 0])
        cube([
            battery_pod_w + slop,
            battery_pod_l + slop,
            battery_pod_h + slop
        ], center = true);

    // Cover recess at medial surface
    recess_x_center = -temple_t/2 + cover_thickness/2;
    translate([recess_x_center, pocket_y_center, 0])
        cube([
            cover_thickness + 0.02,
            battery_pod_l + slop + 2 * cover_inset,
            battery_pod_h + slop + 2 * cover_inset
        ], center = true);

    // Button through-hole on lateral (+X) side so the wearer can press it
    translate([temple_t/2 - 0.01, temple_body_start_y - button_y_off, 0])
        rotate([0, -90, 0])
            cylinder(d = button_d + slop, h = temple_t + 1);
}

module temple_left_raw() {
    // Same shell as right, different electronics
    difference() {
        temple_shell();
        temple_pin_hole();
        left_electronics_pockets();
    }
}

// The left temple is the right-temple shell mirrored in X so its medial side
// faces the wearer's head when installed on the left.
module temple_left() {
    mirror([1, 0, 0]) temple_left_raw();
}


// -----------------------------------------------------------------------------
// COVERS — flat snap-in plates over the electronics pockets
// -----------------------------------------------------------------------------
//
// Cover sits flush in the medial-side recess. Sized to be slightly smaller
// than the recess for friction fit. If your printer runs tight, sand lightly
// or increase `cover_fit_slop` below.

cover_fit_slop = 0.2;   // each side

module cover_plate(pocket_l, pocket_h) {
    // Recess outer dimensions: pocket_size + slop + 2 * cover_inset
    // Cover dimensions: recess - 2 * cover_fit_slop (so it friction-fits)
    l = pocket_l + slop + 2 * cover_inset - 2 * cover_fit_slop;
    h = pocket_h + slop + 2 * cover_inset - 2 * cover_fit_slop;
    linear_extrude(height = cover_thickness)
        rr2d(l, h, 0.8);
}

module cover_right() { cover_plate(display_pod_l, display_pod_h); }
module cover_left()  { cover_plate(battery_pod_l,  battery_pod_h); }


// -----------------------------------------------------------------------------
// ASSEMBLY — parts positioned as they'd sit on the wearer
// -----------------------------------------------------------------------------

module assembled() {
    front_frame();

    // Right temple: placed at +hinge_ax_x, rotated slightly outward
    translate([hinge_ax_x, hinge_ax_y, 0])
        rotate([0, 0, -temple_splay])
            temple_right();

    // Left temple: at -hinge_ax_x, mirrored and splayed the other way
    translate([-hinge_ax_x, hinge_ax_y, 0])
        rotate([0, 0, temple_splay])
            temple_left();
}


// -----------------------------------------------------------------------------
// PRINT PLATE — parts laid flat, spaced for a 220 x 220 mm build plate
// -----------------------------------------------------------------------------

module print_plate() {
    // Front frame: lay with FRONT face on the bed, so nose pads and hinge
    // tabs point UP (otherwise they'd be below the bed, unprintable).
    // rotate([+90,0,0]) maps local +Y → print -Z (so +Y/front goes to bed after
    // the translate), local -Y → print +Z (nose pads go up).
    translate([0, 0, rim_d/2])
        rotate([90, 0, 0])
            front_frame();

    // Right temple: lateral (+X) on bed so the pocket OPENS UPWARD
    // (no bridging needed for the 3.5 × 28 mm cavity).
    // Hinge cylinder becomes horizontal — slicer will add a small amount of
    // support for the bottom of the barrel; that's ~4 mm of easy-to-remove
    // support per side.
    translate([0, -60, temple_t/2])
        rotate([0, 90, 0])
            temple_right();

    // Left temple: the mirror inside temple_left() flips which face is lateral,
    // so we rotate the opposite way to put lateral-on-bed like the right side.
    translate([0, 60, temple_t/2])
        rotate([0, -90, 0])
            temple_left();

    // Covers: flat on the bed, off to the side
    translate([-90, -40, 0]) cover_right();
    translate([-90,  40, 0]) cover_left();
}


// -----------------------------------------------------------------------------
// RENDER SELECTOR
// -----------------------------------------------------------------------------

if      (render_mode == "assembled")     assembled();
else if (render_mode == "print_plate")   print_plate();
else if (render_mode == "front")         front_frame();
else if (render_mode == "temple_right")  temple_right();
else if (render_mode == "temple_left")   temple_left();
else if (render_mode == "cover_right")   cover_right();
else if (render_mode == "cover_left")    cover_left();
else                                      assembled();
