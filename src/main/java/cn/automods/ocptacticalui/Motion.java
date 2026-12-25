package cn.automods.ocptacticalui;

/** The integrator uses elapsed time, including reversals before a transition ends. */
final class Motion {
    float amount,dx,dy,lookX,lookY;
    boolean target,tracked;
    long last;
    private double position, velocity;
    private long chatClosedAt;
    private boolean typing;
    void reset() {
        last=chatClosedAt=0; target=tracked=typing=false;
        amount=dx=dy=0; position=velocity=0;
    }
    // Suppress immediately so even the first input frame has clear text.
    float chatOpacity(long now, boolean open){
        if(open) {typing=true;return 0;}
        if(typing) {typing=false;chatClosedAt=now;}
        return chatClosedAt==0 ? 1 : ease((now-chatClosedAt)/160f);
    }
    // Exact critically damped step. Preserve position and velocity on reversal.
    private void slide(float elapsed) {
        double goal=target?1:0;
        if(position==goal && velocity==0)return;
        double dt=Math.min(elapsed,80)*.001;
        double offset=position-goal, omega=19.0;
        double slope=velocity+omega*offset;
        double decay=Math.exp(-omega*dt);
        position=goal+(offset+slope*dt)*decay;
        velocity=(velocity-omega*slope*dt)*decay;
        if(Math.abs(position-goal)<.001 && Math.abs(velocity)<.02){
            position=goal; velocity=0;
        }
        amount=clamp((float)position);
    }
    static float clamp(float n) {return Math.max(0,Math.min(1,n));}
    static float ease(float n) { n=clamp(n);return n*n*(3-2*n); }
    static float wrap(float n) { n%=360;return n>=180?n-360:n< -180?n+360:n; }
    static boolean low(int ammo,int capacity,int threshold) {
        return ammo>=0 && (ammo==0 || capacity>0 && ammo*100L<=capacity*(long)threshold);
    }
    void step(long now,float yaw,float pitch,float gain) {
        float dt=last==0?0:Math.max(0,now-last);
        slide(dt);
        if (tracked && dt<200 && gain>0) {
            float k=(float)Math.pow(.38,dt/50f);
            float horizontal=wrap(yaw-lookX),vertical=pitch-lookY;
            if (Math.abs(horizontal)>75 || Math.abs(vertical)>55) dx=dy=0;
            else {
                dx=Math.max(-10,Math.min(10,(dx-horizontal*.28f*gain)*k));
                dy=Math.max(-6,Math.min(6,(dy-vertical*.22f*gain)*k));
            }
        } else dx=dy=0;
        tracked=true; lookX=yaw;lookY=pitch;last=now;
    }
}
