import com.fastmod.render.VisualMath;

public class VisualMathTest {
    private static void near(double actual, double expected) {
        if (Math.abs(actual - expected) > 1e-7) throw new AssertionError(actual + " != " + expected);
    }
    public static void main(String[] args) {
        near(VisualMath.easeOutCubic(-1), 0);
        near(VisualMath.easeOutCubic(.5), .875);
        near(VisualMath.easeOutCubic(2), 1);
        near(VisualMath.smooth(0, 1, 0, 12), 0);
        near(VisualMath.smooth(VisualMath.smooth(0,1,.05,12),1,.05,12),
            VisualMath.smooth(0,1,.1,12));
        near(VisualMath.advancePhase(Math.PI*2-.25,.25,2), .25);
        near(VisualMath.fitScale(800,600,260,340), 1);
        near(VisualMath.fitScale(130,170,260,340), .5);
        for (int w=50; w<=1000; w+=17) {
            for (int h=50; h<=800; h+=13) {
                float scale=VisualMath.fitScale(w,h,260,340);
                if (Math.round(260*scale)>w || Math.round(340*scale)>h)
                    throw new AssertionError("Panel doesn't fit: "+w+"x"+h);
            }
        }
        System.out.println("Visual math checks passed.");
    }
}
