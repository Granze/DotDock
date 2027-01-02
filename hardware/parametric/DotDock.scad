// DotDock • closed button edges • parametric enclosure beta | https://github.com/Granze/DotDock
// Copyright (c) 2027 Maurizio Mangione AKA Granze. Code MIT, models CC BY 4.0.
// Measurements in mm, screen facing you in landscape. Start with the short fit test.

/* [1. Phone] */
// Check X and Y in the thin frame, then test the connector. Assembly is for viewing only.
part = "Gauge"; // [Gauge:Phone fit frame,Sample:USB fit sample,TestFront:Front sample only,TestBack:Back sample only,Front:Front frame,Back:Vented back,Assembly:Assembly preview only]
// Long edge of the phone in landscape
phone_length = 151.3; // [128:0.1:185]
// Short edge of the phone
phone_width = 70.1; // [60:0.1:92]
// Body only, without the camera bump
phone_thickness = 8.2; // [6:0.1:11.5]
// Where the charging port faces when you look at the screen
usb_side = "Right"; // [Right,Left]
// Long edges with protruding buttons. The exterior stays closed. Select None only for flush buttons.
buttons = "Top"; // [Top,Bottom,Both,None]

/* [Side button pockets] */
// Auto uses the Pixel 3a layout for that preset, Wide otherwise. Choose Wide explicitly for a different phone of the same size.
button_layout = "Auto"; // [Auto,Wide,Measured]
// Maximum button protrusion beyond the phone body. Measure this separately from body width.
button_height = 1.3; // [0.2:0.05:2]
// Measured only. Start and end are distances from the LEFT end of the phone as seen from the screen, even for left-hand USB.
top_start = 38.35; // [0:0.05:185]
// Last edge of the top button group
top_end = 88.35; // [0:0.05:185]
// First edge of the bottom button group
bottom_start = 28; // [0:0.05:185]
// Last edge of the bottom button group
bottom_end = 83; // [0:0.05:185]

/* [Right side of the rear shell] */
// The DotDock logo is reserved and excluded from the model license. Choose Plain for an unbranded case.
side_mark = "DotDock"; // [DotDock,Plain]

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
// Left and right gap per side. 0.25 was tested in the Pixel 3a fit frame. The original Pixel shell used 0.60.
gap_length = 0.25; // [0.15:0.05:0.85]
// Top and bottom gap per side
gap_width = 0.25; // [0.15:0.05:0.85]
// Per-side guide clearance
guide_gap = 0.2; // [0.15:0.05:0.35]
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
    assert(side_mark=="DotDock" || side_mark=="Plain", "Choose a side finish");
    assert(button_layout=="Auto" || button_layout=="Wide" || button_layout=="Measured","Choose a pocket layout");
    assert(in_range(button_height,.2,2), "Button projection should be between 0.2 and 2 mm. Check the actual phone.");
    for(s=[1,-1]) if(has_buttons(s)){
        assert(last(s)>first(s) && first(s)>=phone_radius+3 && last(s)<=phone_length-phone_radius-3,
               str(s==1?"Top":"Bottom"," buttons must lie on the straight edge. Leave at least corner radius + 3 mm at both ends."));
        echo(str(s==1?"Top":"Bottom"," pocket from ",first(s)-1," to ",last(s)+1," mm from the left. Maximum button projection ",button_height," mm."));
    }
    echo(str("Closed rim. Guide shift on each side ",guide_shift," mm. Use matching front and back."));
    assert(window_mode=="Auto" || window_mode=="Manual", "Select a window mode");
    assert(in_range(usb_lip,1.2,14) && in_range(far_lip,1.2,14) && in_range(top_lip,1.2,8) && in_range(bottom_lip,1.2,8), "Check window margins");
    assert(test_piece || part=="Gauge" || part=="Front" || part=="Back" || part=="Assembly","Select an output");
    echo(str("Shell width ", W, " mm. Window ", win_w, " x ", win_h, " mm. Minimum square bed with 3 mm margins ", W+6, " mm."));
    if (bed_size>0 && part!="Assembly")
        assert(bed_size >= (test_piece ? max(2*sw+10,H+depth*lean)+6 : part=="Gauge" ? phone_length+14.8 : W+6)-.001,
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

R = 14;
cx = -4.7 - elbow_extra/2;
end_x = cx + phone_length/2;
far_x = cx - phone_length/2;
jack_x = end_x + 5.05 + elbow_extra;
key_x = phone_length/2 - 23.65;

sw = 46 + elbow_extra;
test_piece = part=="Sample" || part=="TestFront" || part=="TestBack";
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

// Pockets stay open to the rear during insertion. They do not break through the exterior.
// Dimensions are in landscape as viewed from the glass. print_part() mirrors X a second time for left USB.
pixel_keys = pixel && usb_side=="Right" && phone_radius==9 && buttons=="Top" && button_layout=="Auto";
function has_buttons(s) = buttons=="Both" || buttons==(s==1?"Top":"Bottom");
function first(s) = button_layout=="Measured" ? (s==1 ? top_start : bottom_start) :
                    pixel_keys ? 38.35 : phone_radius+4;
function last(s) = button_layout=="Measured" ? (s==1 ? top_end : bottom_end) :
                   pixel_keys ? 88.35 : phone_length-phone_radius-4;
function pocket_x(s) = cx + dir*((first(s)+last(s))/2 - phone_length/2);
function pocket_width(s) = last(s)-first(s)+2;
pocket_depth = gap_width + button_height + .45;
// If the pocket reaches a guide, offset the guides, posts and shell together.
// The standard Pixel keeps its original seam, guides and outer envelope.
function near_guide(s) = has_buttons(s) && abs(abs(pocket_x(s))-key_x) < pocket_width(s)/2 + 8 + guide_gap + .8 - .0001;
guide_shift = (near_guide(1) || near_guide(-1)) ? max(0,pocket_depth+1.2-(3.75-1.85-guide_gap)) : 0;
key_y = phone_width/2 + 3.75 + guide_shift;
H = phone_width + 21.9 + 2*guide_shift;

module box(x,y,w,h,r,z,end) {
    translate([x,y,z]) linear_extrude(height=end-z,convexity=6)
        if(r>0) offset(r=r) square([w-2*r,h-2*r],center=true);
        else square([w,h],center=true);
}
module shell(z,end,inset=0) {
    multmatrix([[1,0,0,0],[0,1,lean,0],[0,0,1,0],[0,0,0,1]])
        box(0,0,W-2*inset,H-2*inset,R-inset,z,end);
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
            if(has_buttons(s))
                box(pocket_x(s),s*(phone_width/2+(pocket_depth-1)/2),
                    pocket_width(s),pocket_depth+1,.45,rim,seam+2);
            for(i=[0:3]) box(jack_x-4+3.6*i,s*16.5,1.85,(i==0 || i==3) ? 8 : 12,.9,-1,rim+.6);
            for(x=[-key_x,key_x]) box(x,s*key_y,16+2*guide_gap,3.7+2*guide_gap,0,4.2,seam+1);
        }
        for(i=[-2:2]) translate([-W/2-3,i*3.5,6]) rotate([0,90,0]) cylinder(h=8,r=.92);
    }
}
// DotDock mark © 2027 Maurizio Mangione AKA Granze. All rights reserved.
// The SVG uses a 275-unit viewport. Leave the 6 mm dot flush with the wall.
function curve(a,b,c,d) = [for(i=[1:20]) let(t=i/20,u=1-t)
    a*pow(u,3)+b*(3*u*u*t)+c*(3*u*t*t)+d*pow(t,3)];
module side_recess() {
    center_y = 33.5*lean + 22.8/cos(tilt) - H/2;
    outline = concat([[0,26]],curve([0,26],[0,10],[10,0],[26,0]),[[130,0]],
        curve([130,0],[217,0],[274,57],[274,137.5]),
        curve([274,137.5],[274,217],[217,275],[130,275]),[[26,275]],
        curve([26,275],[10,275],[0,265],[0,249]));
    // Keep the mark on the right, upright after the 12 degree tilt, even with left USB.
    translate([dir*(W/2-.45),center_y,33.5])
        multmatrix([[0,0,dir,0],[sin(tilt),cos(tilt),0,0],[cos(tilt),-sin(tilt),0,0],[0,0,0,1]])
        linear_extrude(height=1) difference() {
            polygon([for(v=outline) [(v[0]-137)*14/275,(137.5-v[1])*14/275]]);
            translate([-10*14/275,0]) circle(r=3,$fn=120);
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
                    box(x,s*(phone_width/2-4.05+guide_shift/2),17,23+guide_shift,0,seam-.1,depth-2);
            }
            for(x=[-key_x,key_x],s=[-1,1]) {
                box(x,s*key_y,16,3.7,0,5,seam+.35);
                box(x,s*(phone_width/2-9.55-pad_shift),14,10,1.5,rim+phone_thickness+.5,seam+.35);
            }
        }
        if(side_mark=="DotDock") side_recess();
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
validate() {
    if(part=="Gauge") gauge();
    if(part=="Sample") { sample(false); sample(true); }
    if(part=="TestFront") sample(false);
    if(part=="TestBack") sample(true);
    if(part=="Front") print_part(false);
    if(part=="Back") print_part(true);
    if(part=="Assembly") assembly();
}
