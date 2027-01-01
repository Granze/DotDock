package it.granze.duetto;

/** Brightness percentages for a desk clock, with a warmer palette near darkness. */
final class LightCurve {
    static final int MIN=3;
    private static final int[] LUX={0,3,10,30,100,300,1000,5000};
    private static final int[] LEVEL={MIN,6,12,22,36,51,70,90};
    private LightCurve() {}

    static int percent(float lux) {
        if(!Float.isFinite(lux) || lux<0)return -1;
        for(int i=1;i<LUX.length;i++) {
            if(lux<=LUX[i]){
                float ratio=(lux-LUX[i-1])/(LUX[i]-LUX[i-1]);
                return LEVEL[i-1]+Math.round(ratio*(LEVEL[i]-LEVEL[i-1]));
            }
        }
        return LEVEL[LEVEL.length-1];
    }
    static boolean warm(int level,boolean wasWarm){
        return level<=(wasWarm?10:6);
    }
    static int step(int from,int to){
        int delta=to-from;
        return from+Integer.signum(delta)*((Math.abs(delta)+4)/5);
    }
}
