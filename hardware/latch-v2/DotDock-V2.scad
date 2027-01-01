// DotDock parametric enclosure | https://github.com/Granze/DotDock
// Copyright (c) 2027 Maurizio Mangione AKA Granze. Code MIT, models CC BY 4.0.
// Measurements in mm, screen facing you in landscape. Start with the short fit test.

/* [1. Phone] */
// Check X and Y in the thin frame, then test the connector. Assembly is for viewing only.
part = "Socket"; // [Socket:PLA latch sample,Clip:PETG latch sample,Gauge:Phone fit frame,Sample:USB fit sample,TestFront:Front sample only,TestBack:Back sample only,Front:Front frame,Back:Vented back,Assembly:Assembly preview only]
// Long edge of the phone in landscape
phone_length = 151.3; // [128:0.1:185]
// Short edge of the phone
phone_width = 70.1; // [60:0.1:92]
// Body only, without the camera bump
phone_thickness = 8.2; // [6:0.1:11.5]
// Where the charging port faces when you look at the screen
usb_side = "Right"; // [Right,Left]
// Centered opening on the long edge for the side buttons
buttons = "Top"; // [Top,Bottom,Both,None]

/* [2. Screen] */
// Auto uses the original window at Pixel 3a dimensions and a narrow lip otherwise.
window_mode = "Auto"; // [Auto,Manual]
// Manual only. Phone edge to window on the charging end
usb_lip = 1.5; // [1.2:0.05:14]
// Manual only. Phone edge to window opposite the charger
far_lip = 1.5; // [1.2:0.05:14]
// Manual only. Top edge to window
top_lip = 1.5; // [1.2:0.05:8]
// Manual only. Bottom edge to window
bottom_lip = 1.5; // [1.2:0.05:8]
// Radius of a phone corner seen from the front
phone_radius = 9; // [4:0.1:12]

/* [3. Adapter and camera] */
// Port center above (+) or below (-) the middle of the short edge
port_y = 0; // [-5:0.1:5]
// Extra space between the phone end and the cable axis for a longer elbow
elbow_extra = 0; // [0:0.1:8]
// Move the rear contact pads toward the horizontal centerline to clear cameras
pad_shift = 0; // [0:0.5:8]

/* [4. Fit and printer] */
// Left and right gap per side. 0.25 is a trial. The original Pixel shell used 0.60.
gap_length = 0.25; // [0.15:0.05:0.85]
// Top and bottom gap per side
gap_width = 0.25; // [0.15:0.05:0.85]
// Per-side guide clearance
guide_gap = 0.2; // [0.15:0.05:0.35]
// Experimental matched pair. Use the same guide clearance on both halves.
joint_mode = "Snap"; // [Snap,Slide]
// PETG spring travel per end. Start at A. B has more engagement.
snap_fit = "A"; // [A:0.30 mm,B:0.45 mm]
// Square bed width. Zero disables the bed check. Allow 3 mm around the part.
bed_size = 0; // [0:Check separately,180:A1 mini,220:220 mm,256:256 mm,300:300 mm]

/* [Hidden] */
$fn = 64;
function in_range(x,a,b) = x >= a && x <= b;
module validate() {
    assert(in_range(phone_length,128,185) && in_range(phone_width,60,92) && in_range(phone_thickness,6,11.5), "Outside supported phone dimensions");
    assert(in_range(phone_radius,4,12) && in_range(gap_length,.15,.85) && in_range(gap_width,.15,.85) && in_range(guide_gap,.15,.35), "Check radius and clearances");
    assert(in_range(port_y,-5,5) && in_range(elbow_extra,0,8) && in_range(pad_shift,0,8), "Check connector or pad adjustment");
    assert(usb_side=="Right" || usb_side=="Left", "Select a USB side");
    assert(buttons=="Top" || buttons=="Bottom" || buttons=="Both" || buttons=="None", "Select button edge");
    assert(window_mode=="Auto" || window_mode=="Manual", "Select a window mode");
    assert(in_range(usb_lip,1.2,14) && in_range(far_lip,1.2,14) && in_range(top_lip,1.2,8) && in_range(bottom_lip,1.2,8), "Check window margins");
    assert(joint_mode=="Snap" || joint_mode=="Slide", "Select joint type");
    assert(snap_fit=="A" || snap_fit=="B", "Select spring travel");
    assert(coupon || test_piece || part=="Gauge" || part=="Front" || part=="Back" || part=="Assembly","Select an output");
    echo(str("Shell width ", W, " mm. Window ", win_w, " x ", win_h, " mm. Minimum square bed with 3 mm margins ", W+6, " mm."));
    if (bed_size>0 && part!="Assembly")
        assert(bed_size >= (coupon ? 40 : test_piece ? max(2*sw+10,H+depth*lean)+6 : part=="Gauge" ? phone_length+14.8 : W+6)-.001,
            str("Choose a larger plate. Keep 100% scale. Full shell needs ",W+6," mm with margins."));
    children();
}

// Model in a phone-aligned frame. X points to the connector, Y up, Z into the case.
// The outer walls shear with Z, so the bottom is flat once tilted back 12 degrees.
tilt = 12;
lean = tan(tilt);
seam = 17;
depth = 50;
wall = 2.4;
rim = 1.8;
W = phone_length + 22.7 + elbow_extra;
H = phone_width + 21.9;
R = 14;
cx = -4.7 - elbow_extra/2;
end_x = cx + phone_length/2;
far_x = cx - phone_length/2;
jack_x = end_x + 5.05 + elbow_extra;
key_x = phone_length/2 - 23.65;
key_y = phone_width/2 + 3.75;
sw = 46 + elbow_extra;
test_piece = part=="Sample" || part=="TestFront" || part=="TestBack";
coupon = part=="Socket" || part=="Clip";
snap = joint_mode=="Snap";
pixel = phone_length==151.3 && phone_width==70.1 && phone_thickness==8.2;
manual = window_mode=="Manual";
lip_usb = manual ? usb_lip : pixel ? 8.95 : 1.5;
lip_far = manual ? far_lip : pixel ? 2.15 : 1.5;
lip_top = manual ? top_lip : pixel ? 1.75 : 1.5;
lip_bot = manual ? bottom_lip : pixel ? 1.75 : 1.5;
win_w = phone_length - lip_usb - lip_far;
win_h = phone_width - lip_top - lip_bot;
seat_r = phone_radius - .6;
win_r = max(1.5,phone_radius-1.4);
dir = usb_side == "Right" ? 1 : -1;
slots = floor((key_x - 8.5 - 1.325 - 1.5) / 4.8);

module box(x,y,w,h,r,z,end) {
    translate([x,y,z]) linear_extrude(height=end-z,convexity=6)
        if(r>0) offset(r=r) square([w-2*r,h-2*r],center=true);
        else square([w,h],center=true);
}
module shell(z,end,inset=0) {
    multmatrix([[1,0,0,0],[0,1,lean,0],[0,0,1,0],[0,0,0,1]])
        box(0,0,W-2*inset,H-2*inset,R-inset,z,end);
}
// X points away from the centre of the case. Each key gets only ONE spring,
// on the outside, away from the button cut-out. No holes in the outside skin.
module across_y(profile, span) {
    rotate([90,0,0]) linear_extrude(height=span,center=true,convexity=6) polygon(profile);
}
module socket() {
    side=8+guide_gap;
    span=3.7+2*guide_gap;
    box(0,0,2*side,span,0,4.2,seam+1);
    // The 45-degree roof meets the retaining ramp on the seated tab.
    if(snap) across_y([[7,4.2],[side+.85,4.2],[side+.85,6.45],[side,7.30],
                       [side,16.4],[side+.6,17],[side+.6,18],[7,18]],span);
}
module tab() {
    travel = snap_fit=="A" ? .30 : .45;
    tooth = 8+guide_gap+travel;
    if(!snap) box(0,0,16,3.7,0,5,seam+.35);
    else difference() {
        // A wide rigid guide carries lateral loads. A narrow, rounded slot
        // frees a 1.5 mm leaf. The lead-in and return ramps allow removal.
        across_y([[-7.6,5],[7.55,5],[8,5.50],[tooth,6.50],
                  [tooth,7.30-travel],[8,7.30+guide_gap],
                  [8,seam+.35],[-8,seam+.35],[-8,5.4]],3.7);
        translate([5.75,0,16]) rotate([90,0,0]) cylinder(r=.75,h=5,center=true);
        box(5.75,0,1.5,5,0,4,16);
    }
}
module front() {
    difference() {
        shell(0,seam);
        // Seat, visible area and acoustic cavities
        box(cx,0,phone_length+2*gap_length,phone_width+2*gap_width,seat_r,rim,seam+2);
        box(cx+(lip_far-lip_usb)/2,(lip_bot-lip_top)/2,win_w,win_h,win_r,-1,rim+.3);
        box(far_x+.35,0,9,47,3,rim,seam+2);
        box(jack_x-elbow_extra/2,0,17+elbow_extra,50,3,rim,seam+2);
        box(jack_x+1.4-elbow_extra/2,port_y,14.2+elbow_extra,16.6,1.8,.8,seam+2);
        for(s=[-1,1]) {
            if(buttons=="Both" || buttons==(s==1 ? "Top" : "Bottom"))
                box(-1.5,s*(phone_width/2+11.95),2*key_x-21,27,3,rim,seam+2);
            for(i=[0:3]) box(jack_x-4+3.6*i,s*16.5,1.85,(i==0 || i==3) ? 8 : 12,.9,-1,rim+.6);
            for(i=[-1,1]) translate([i*key_x,s*key_y,0]) scale([i,1,1]) socket();
        }
        for(i=[-2:2]) translate([-W/2-3,i*3.5,6]) rotate([0,90,0]) cylinder(h=8,r=.92);
    }
}
module back() {
    difference() {
        union() {
            difference() {
                shell(seam,depth);
                shell(seam-.6,depth-2.6,wall);
            }
            intersection() {
                shell(seam,depth);
                union() for(x=[-key_x,key_x],s=[-1,1])
                    box(x,s*(phone_width/2-4.05),17,23,0,seam-.1,depth-2);
            }
            for(x=[-key_x,key_x],s=[-1,1]) {
                translate([x,s*key_y,0]) scale([sign(x),1,1]) tab();
                box(x,s*(phone_width/2-9.55-pad_shift),14,10,1.5,rim+phone_thickness+.5,seam+.35);
            }
        }
        box(jack_x-1,port_y,18.6,16.8,3.5,depth-4,depth+1);
        for(i=[-slots:slots])
            box(i*4.8,depth*lean,2.65,min(48,phone_width-22.1)-2.7*pow(max(0,abs(i)-slots+3),2),1.3,depth-4,depth+1);
    }
}

// Both parts lie exterior side down. Flip Y for the face and Z for the rear.
module print_part(rear=false) {
    scale([dir,1,1])
        if(rear) translate([0,0,depth]) mirror([0,0,1]) back();
        else mirror([0,1,0]) front();
}
module sample(rear) {
    translate([part=="Sample" ? (rear ? 1 : -1)*(sw/2+5) : 0,0,0])
        intersection() {
            translate([-dir*(W-sw)/2,0,0]) print_part(rear);
            translate([-sw/2,-H,-1]) cube([sw,2*H,depth+2]);
        }
}
// Full span in both directions. Keep the actual phone seat and cut away the
// outer bulk. Check without the cable, with the rim flat on the work surface.
module gauge() {
    intersection() {
        print_part(false);
        box(dir*cx,0,phone_length+8.8,phone_width+8.8,phone_radius+3.4,-1,6.6);
    }
}
module assembly() {
    translate([0,0,H/2*cos(tilt)]) rotate([-90-tilt,0,0]) scale([dir,-1,1]) {
        color("Ivory") front();
        color("Gray") back();
        color("#191C29") box(cx,0,phone_length,phone_width,phone_radius,rim,rim+phone_thickness);
    }
}
// Full-depth section at the upper key, with the original print orientation.
// The back receives one or two indexing grooves on the cut face only.
module latch_test(rear) {
    difference() {
        intersection() {
            translate([-dir*key_x,rear ? -key_y : key_y,0]) print_part(rear);
            translate([-12,rear ? -10 : -19,-1]) cube([24,29,depth+2]);
        }
        if(rear) for(i=[0:(snap_fit=="A" ? 0 : 1)])
            translate([i*3-1.5,-10,0]) rotate([0,0,45]) cube([1.8,1.8,12],center=true);
    }
}
validate() {
    if(coupon) latch_test(part=="Clip");
    else if(part=="Gauge") gauge();
    if(part=="Sample") { sample(false); sample(true); }
    if(part=="TestFront") sample(false);
    if(part=="TestBack") sample(true);
    if(part=="Front") print_part(false);
    if(part=="Back") print_part(true);
    if(part=="Assembly") assembly();
}
