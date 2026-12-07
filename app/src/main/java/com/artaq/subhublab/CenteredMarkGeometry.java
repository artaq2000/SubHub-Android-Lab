package com.artaq.subhublab;

/** Pure geometry, in device pixels, shared by the native preview and JVM tests. */
final class CenteredMarkGeometry {
    private CenteredMarkGeometry() {}
    static float center(float start,float end){return start+(end-start)*0.5f;}
    static float scale(float width,float upper,float lower,float glyphW,float glyphUp,float glyphDown,float inset,boolean fit){
        if(width<=0||upper<=0||lower<=0)return 0f;
        if(!fit)return 1f;
        float availableW=Math.max(0f,width-2f*inset);
        float availableUp=Math.max(0f,upper-2f*inset);
        float availableDown=Math.max(0f,lower-2f*inset);
        float s=1f;
        if(glyphW>0)s=Math.min(s,availableW/glyphW);
        if(glyphUp>0)s=Math.min(s,availableUp/glyphUp);
        if(glyphDown>0)s=Math.min(s,availableDown/glyphDown);
        return Math.max(0f,s);
    }
}
