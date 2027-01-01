# DotDock V2 latch samples

These experimental sections let you try a removable latch before printing a new enclosure. They do not attach to the original Pixel 3a shells. The fit of a single latch, the closing force of all four together and long-term retention still need physical testing.

## Print and test

1. Open the [socket](DotDock-V2-01-Sede-PLA.3mf) and [two clips](DotDock-V2-02-Clip-AB-PETG.3mf) separately in Bambu Studio. Use PLA for the socket and PETG for the clips. The plates target an A1 mini with a 0.4 mm nozzle and textured PEI. Keep the saved orientation at 100% scale, without supports or a brim.
2. Let the parts cool. Remove any loose strands in the slot. Align the sloping outside walls with the tooth facing the flared end of the socket.
3. Start with **A** (one notch, 0.30 mm travel). Press straight in until the faces meet. Check whether a gentle pull opens the seam. Pull straight apart with your fingers. Stop if the clip binds or turns white.
4. If A is loose, try **B** (two notches, 0.45 mm) with the same socket. Choose the easiest one to remove that stays closed after five cycles.

Open the [illustrated Italian guide](Guida.html) locally to see the latch in section. The [OpenSCAD source](DotDock-V2.scad) defaults to the socket. For a single clip select **Clip** and choose **A** or **B** under **snap_fit**. The browser designer and original plates still use straight guides.

[DotDock](https://github.com/Granze/DotDock) © 2027 Maurizio Mangione AKA Granze. Models use [CC BY 4.0](CC-BY-4.0.txt). Code and documentation use the [MIT license](../../LICENSE). [Brand marks](../../brand/NOTICE.txt) are reserved.
