# DotDock parametric case · beta

[DotDock.scad](DotDock.scad) is a self-contained OpenSCAD model with Customizer controls. It generates an unbranded frame and ventilated back for a phone in landscape with a right-angle USB-C adapter. The viewing angle is 12°. The original [Pixel 3a files](https://github.com/Granze/DotDock/tree/main/hardware/pixel-3a) remain available separately.

For a bare Pixel 3a on an A1 mini, try the [PLA fit frame](DotDock-Pixel-3a-Fit-025-A1-mini-PLA.3mf) first. It uses 0.25 mm clearance per side on both axes. Verify the fit on your printer before making the complete case. The frame checks the phone outline only. Use the USB sample to check the connector.

## Choose a workflow

- **OpenSCAD** — Open the SCAD file and choose View → Customizer. Set the dimensions, select a part, render with F6 and export the part. The script uses standard OpenSCAD features and requires no libraries.
- **Browser** — Open the [DotDock Case Designer](https://granze.net/DotDock/case-designer/). The front and rear diagrams show the layout. Choose the output part separately, then download a geometry-only 3MF, binary STL or editable SCAD. The first mesh export loads a pinned, integrity-checked OpenSCAD WebAssembly module from jsDelivr. The calculation runs locally. Saving the SCAD file works offline.

The SCAD file is intended for MakerWorld’s Parametric Model Maker. Customization on MakerWorld and physical fit of the new clearances still need testing.

## Fit a phone

1. Measure the long edge, short edge and body thickness in millimetres. Remove the cover and exclude the camera bump. With the screen facing you, select the charging end and the edge with the buttons.
2. Check the screen opening. At 151.3 × 70.1 × 8.2 mm, Auto uses the Pixel 3a window (140.2 × 66.6 mm). Other sizes use a trial overlap of 1.5 mm on each edge. Use Manual to match each bezel. Check screen edges, sensors and corner radii.
3. Select the square build plate. Full parts need the phone length plus 22.7 mm, any extra elbow space and 6 mm for margins. A 180 mm bed fits a 151.3 mm phone with the standard elbow. Keep the model at 100% scale.
4. Print **Gauge** using the intended front material. Lay it flat. Place the bare phone screen down without a cable, without squeezing the frame. Check left–right and top–bottom travel independently. Adjust the two per-side gaps in 0.05 mm steps. The trial starts at 0.25 mm each side. The original Pixel 3a version used 0.60 mm. Leave the guide allowance at 0.20 mm unless the joint itself needs adjustment. Never force the phone.
5. Print **Sample** to check the connector, cable path and two guides. Use **TestFront** and **TestBack** to print the sample in separate materials. Then generate **Front** and **Back** from the same settings. **Assembly** is a preview only.

The adapter reference has a 7 × 12 mm body and a cable axis 5.05 mm beyond the phone edge. The passage was checked with a 7.4 × 13 mm plug. The two speaker grilles, button reliefs and four contact pads may need changes for other phones. Check microphone and speaker positions, button clearance, camera protrusions and sensor operation. A plate-size check cannot establish fit. Hold both halves when lifting the case. The sliding guides do not latch.

Inspect the sliced layers and select printer and filament settings in the slicer. Keep the cable opening and ventilation slots clear. The generic files contain no logo or print presets.

## Building the designer

Edit the template, JavaScript and SCAD source in this folder. From the repository root, run `python3 hardware/parametric/build_designer.py --web` to update the static page and use `--web --check` to verify it. The page shares the homepage fonts and logo. Running the builder without flags creates a standalone copy with embedded assets in `hardware/parametric/build/`.

## Validation

The desktop script was checked with OpenSCAD 2021.01, including the Pixel 3a, a shorter body, a larger body and a left-side connector. Computed fit checks use simplified phone and plug shapes. Share successful measurements with the printer, materials and test results, including the exact adapter used.

## Credits

DotDock by Maurizio Mangione AKA Granze. Code and documentation use the [MIT license](../../LICENSE). Enclosure geometry uses [CC BY 4.0](../pixel-3a/CC-BY-4.0.txt). The [brand marks](../../brand/NOTICE.txt) are reserved. Bundled site fonts use the [OFL](../../site/assets/OFL.txt). The browser loads [openscad-wasm 0.0.4](https://www.npmjs.com/package/openscad-wasm/v/0.0.4) on demand.
