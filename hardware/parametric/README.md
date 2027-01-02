# DotDock parametric case · beta

[DotDock.scad](DotDock.scad) is a self-contained OpenSCAD model with Customizer controls. It generates a closed frame and ventilated back for a phone in landscape with a right-angle USB-C adapter. The viewing angle is 12°. The [Pixel 3a print kit](../pixel-3a/README.md) uses the same dimensions.

For a bare Pixel 3a on an A1 mini, try the [PLA fit frame](DotDock-Pixel-3a-Fit-025-A1-mini-PLA.3mf) first. It uses 0.25 mm clearance per side on both axes. Verify the fit on your printer before making the complete case. A bare Pixel 3a had a little movement in the test frame, with both buttons free. The full assembly still needs a physical test. Use the USB sample to check the connector.

## Choose a workflow

- **OpenSCAD** — Open the SCAD file and choose View → Customizer. Set the dimensions, select a part, render with F6 and export the part. The script uses standard OpenSCAD features and requires no libraries.
- **Browser** — Open the [DotDock Case Designer](https://granze.net/DotDock/case-designer/). Choose **Inside** to see the button pockets through the screen. Left and right keep their positions as seen from the glass. Choose the output part separately, then download a geometry-only 3MF, binary STL or editable SCAD. The first mesh export loads a pinned, integrity-checked OpenSCAD WebAssembly module from jsDelivr. The calculation runs locally. Saving the SCAD file works offline.

The SCAD file is intended for MakerWorld’s Parametric Model Maker. MakerWorld customization and other phone sizes still need testing.

## Button pockets

The outside edge is continuous. Slide the frame off to reach the buttons. Set the button edge and the maximum protrusion above the bare body. Choose **None** only for flush buttons.

- **Auto** uses the 52 mm top pocket for the default Pixel 3a with USB-C on the right. Other sizes and layouts use **Wide**, which clears the straight section of the selected edge.
- **Measured** uses the first and last edges of the entire group of buttons, measured from the left end with the screen facing you in landscape. The pocket adds 1 mm at both ends. Leave at least the corner radius plus 3 mm between a button and each end of the phone.
- If the pocket reaches the guides, the designer moves the guides out and increases the height of both shells. Always export the front and back with matching settings. The default Pixel 3a keeps its original guide positions.

## Fit a phone

1. Measure the long edge, short edge and body thickness in millimetres. Remove the cover and exclude the camera bump. With the screen facing you, select the charging end and the edge with the buttons.
2. Check the screen opening. At 151.3 × 70.1 × 8.2 mm, Auto uses the Pixel 3a window (140.2 × 66.6 mm). Other sizes use a trial overlap of 1.5 mm on each edge. Use Manual to match each bezel. Check screen edges, sensors and corner radii.
3. Select the square build plate. Full parts need the phone length plus 22.7 mm, any extra elbow space and 6 mm for margins. A 180 mm bed fits a 151.3 mm phone with the standard elbow. Keep the model at 100% scale.
4. Print **Gauge** using the intended front material. Lay it flat. Place the bare phone screen down without a cable, without squeezing the frame. Check left–right and top–bottom travel independently. Adjust the two per-side gaps in 0.05 mm steps. Start at 0.25 mm per side. Leave the guide allowance at 0.20 mm unless the joint itself needs adjustment. Never force the phone.
5. Print **Sample** to check the connector, cable path and two guides. Use **TestFront** and **TestBack** to print the sample in separate materials. Then generate **Front** and **Back** from the same settings. **Assembly** is a preview only.

The adapter reference has a 7 × 12 mm body and a cable axis 5.05 mm beyond the phone edge. The passage was checked with a 7.4 × 13 mm plug. The two speaker grilles, button reliefs and four contact pads may need changes for other phones. Check microphone and speaker positions, button clearance, camera protrusions and sensor operation. A plate-size check cannot establish fit. Hold both halves when lifting the case. The sliding guides do not latch.

Inspect the sliced layers and select printer and filament settings in the slicer. Keep the cable opening and ventilation slots clear. Custom 3MF and STL exports contain geometry only. The default back has a recessed logo like the exploded view. Select **Plain** for a smooth side without the reserved mark.

## Building the designer

Edit the template, JavaScript and SCAD source in this folder. From the repository root, run `python3 hardware/parametric/build_designer.py --web` to update the static page and use `--web --check` to verify it. The page shares the homepage fonts and logo. Running the builder without flags creates a standalone copy with embedded assets in `hardware/parametric/build/`.

Run `python3 hardware/parametric/build_kit.py` from the repository root to regenerate the download and the fallback SCAD file. Use `--check` to verify both.

## Validation

The desktop script was checked with OpenSCAD 2021.01, including the Pixel 3a, a shorter body, a larger body and a left-side connector. Computed fit checks use simplified phone and plug shapes. Share successful measurements with the printer, materials and test results, including the exact adapter used.

## Credits

DotDock by Maurizio Mangione AKA Granze. Code and documentation use the [MIT license](../../LICENSE). Enclosure geometry uses [CC BY 4.0](../pixel-3a/CC-BY-4.0.txt). The [brand marks](../../brand/NOTICE.txt) are reserved. Bundled site fonts use the [OFL](../../site/assets/OFL.txt). The browser loads [openscad-wasm 0.0.4](https://www.npmjs.com/package/openscad-wasm/v/0.0.4) on demand.
