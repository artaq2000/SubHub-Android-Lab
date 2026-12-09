package com.artaq.subhublab;

/** Sample cue times and gesture policy; no real video or production dependencies. */
final class LabTimeline {
    static final int TAP=0,SCROLL=1,MOVE=2,START=3,END=4;
    private static final long MIN=100;
    private LabTimeline(){}
    static long[] initial(int count){
        long[] out=new long[count*2];for(int i=0;i<count;i++){out[2*i]=42474L+i*3500L;out[2*i+1]=out[2*i]+2000L;}return out;
    }
    static long[] restore(long[] value,int count){return value!=null&&value.length==count*2?value.clone():initial(count);}
    static int gesture(boolean locked,int edge,long held,long longPress){
        if(locked)return SCROLL;
        if(edge==START||edge==END)return edge;
        return held>=longPress?MOVE:SCROLL;
    }
    static int scrollTarget(int initial,int count,float dx,float width){
        if(count<=0)return -1;
        if(dx==0)return Math.max(0,Math.min(count-1,initial));
        int steps=Math.max(1,Math.round(Math.abs(dx)/Math.max(1f,width)));
        return Math.max(0,Math.min(count-1,initial+(dx<0?steps:-steps)));
    }
    static long[] adjust(long[] t,int i,int gesture,long delta){
        if(i<0||i*2+1>=t.length)return t.clone();
        long[] out=t.clone();int a=i*2;
        long left=a==0?0:t[a-1],right=a+2>=t.length?Long.MAX_VALUE/4:t[a+2];
        long start=t[a],end=t[a+1];
        if(gesture==MOVE){long d=Math.max(left-start,Math.min(right-end,delta));out[a]=start+d;out[a+1]=end+d;}
        else if(gesture==START)out[a]=Math.max(left,Math.min(end-MIN,start+delta));
        else if(gesture==END)out[a+1]=Math.max(start+MIN,Math.min(right,end+delta));
        return out;
    }
    static long[] remove(long[] t,int i){
        if(i<0||i*2+1>=t.length)return t.clone();
        long[] out=new long[t.length-2];System.arraycopy(t,0,out,0,i*2);System.arraycopy(t,i*2+2,out,i*2,t.length-i*2-2);return out;
    }
    static long[] insert(long[] t,int i){
        if(i<0||i*2>t.length)return null;
        long start=i==0?(t.length==0?0:Math.max(0,t[0]-2000)):t[i*2-1];
        long end=i*2==t.length?start+2000:Math.min(start+2000,t[i*2]);
        if(end-start<MIN)return null;
        long[] out=new long[t.length+2];System.arraycopy(t,0,out,0,i*2);out[i*2]=start;out[i*2+1]=end;System.arraycopy(t,i*2,out,i*2+2,t.length-i*2);return out;
    }
    static long[] split(long[] t,int i){
        if(i<0||i*2+1>=t.length)return null;
        int a=i*2;long mid=t[a]+(t[a+1]-t[a])/2;if(mid-t[a]<MIN||t[a+1]-mid<MIN)return null;
        long[] out=new long[t.length+2];System.arraycopy(t,0,out,0,a+1);out[a+1]=mid;out[a+2]=mid;System.arraycopy(t,a+1,out,a+3,t.length-a-1);return out;
    }
    static long[] merge(long[] t,int i){
        if(i<0||i*2+3>=t.length)return t.clone();
        long[] out=remove(t,i+1);out[i*2+1]=t[i*2+3];return out;
    }
}
