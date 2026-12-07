package com.artaq.subhublab;

public final class CenteredMarkGeometryTest {
    private static int checked;
    static void require(boolean v){if(!v)throw new AssertionError("check "+checked);checked++;}
    public static void main(String[] args){
        require(CenteredMarkGeometry.center(2f,18f)==10f);
        require(CenteredMarkGeometry.center(20f,36f)==28f);
        require(CenteredMarkGeometry.scale(30,16,16,10,8,9,1,true)==1);
        require(CenteredMarkGeometry.scale(10,16,16,16,8,9,1,true)==0.5f);
        require(CenteredMarkGeometry.scale(30,10,20,10,16,9,1,true)==0.5f);
        require(CenteredMarkGeometry.scale(30,20,10,10,9,16,1,true)==0.5f);
        require(CenteredMarkGeometry.scale(10,10,10,30,30,30,1,false)==1f);
        require(CenteredMarkGeometry.scale(0,10,10,1,1,1,1,true)==0f);
        require(CenteredMarkGeometry.scale(30,0,10,1,1,1,1,true)==0f);
        for(float d:new float[]{1,1.5f,2,3.25f,4})for(int w:new int[]{24,28,36,43,60})
            for(int h:new int[]{24,32,36,40,64})for(int pad:new int[]{0,2,4}){
                float top=(pad+1)*d,bottom=h*d-top,anchor=h*d/2f,half=d/2f;
                float upper=anchor-half-top,lower=bottom-anchor-half,room=(w-4)*d;
                float gw=12*d,gu=18*d,gd=9*d;
                float s=CenteredMarkGeometry.scale(room,upper,lower,gw,gu,gd,d,true);
                require(s>=0&&s<=1);
                if(s>0){
                    require(gw*s<=room-2*d+0.001f);
                    float a=CenteredMarkGeometry.center(top,anchor-half),b=CenteredMarkGeometry.center(anchor+half,bottom);
                    require(a-gu*s/2>=top+d-0.001f);
                    require(a+gu*s/2<=anchor-half-d+0.001f);
                    require(b-gd*s/2>=anchor+half+d-0.001f);
                    require(b+gd*s/2<=bottom-d+0.001f);
                }
            }
        System.out.println("CenteredMarkGeometry: "+checked+" assertions passed");
    }
}
