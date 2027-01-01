package it.granze.duetto;

/** A single scale, baseline and five centered cells, independent of the displayed time. */
final class ClockLayout {
    final float scale,baseline;
    private final float inner,outer;
    ClockLayout(float width,float height,float widest,float colon,float top,float bottom,boolean only){
        float pitch=widest*.96f;
        inner=(pitch+colon)/2;
        outer=inner+pitch;
        baseline=-(top+bottom)/2;
        scale=Math.min(width*(only?.95f:.88f)/Math.max(1,outer*2+widest),
                height*(only?.79f:.599f)/Math.max(1,bottom-top));
    }
    float center(int index){
        switch(index){
            case 0:return -outer;
            case 1:return -inner;
            case 2:return 0;
            case 3:return inner;
            case 4:return outer;
            default:throw new IndexOutOfBoundsException();
        }
    }
    static final int LIGHT=0,BOLD=1,FLIP=2,FUZZY=3;
    // On the Pixel 3a the outgoing task could linger for 460 ms after
    // onResume. A reused task may also skip the entry animation callback.
    static boolean canReveal(long elapsedMs,boolean entered,boolean identifying){
        if(identifying)return entered || elapsedMs>=700;
        return elapsedMs>=600 && (entered || elapsedMs>=900);
    }
    // Display rotations are quarter turns. Preserve the physical orientation
    // of the clock if a portrait app changes the size of the overlay.
    static int transitionDegrees(int start,int current,int w,int h){
        if(start<0 || w>=h)return 0;
        int delta=(start-current+4)%4;
        if(delta==1 || delta==3)return delta==1?90:-90;
        return start==3?-90:90;
    }
    private static final String[] HOURS={"twelve","one","two","three","four","five",
            "six","seven","eight","nine","ten","eleven"};
    private static final String[] MINUTES={"","five","ten","a quarter","twenty","twenty-five","half"};
    static String[] fuzzy(int hour,int minute){
        int step=(minute+2)/5;
        int target=(hour+(step>6?1:0))%24;
        if(step==0 || step==12){
            return new String[]{"It’s",target==0?"midnight":target==12?"noon":HOURS[target%12]+" o’clock"};
        }
        String offset=MINUTES[step>6?12-step:step];
        return new String[]{"It’s "+offset+(step>6?" to":" past"),HOURS[target%12]};
    }
}
