package com.artaq.subhublab;
import java.util.Arrays;
public final class LabTimelineTest {
    static int checks;
    static void check(boolean ok){if(!ok)throw new AssertionError("check "+(checks+1));checks++;}
    static void eq(long[] a,long... b){check(Arrays.equals(a,b));}
    public static void main(String[] args){
        long[] t={1000,2000,3500,5500,7000,8000};
        check(LabTimeline.gesture(false,0,499,500)==LabTimeline.SCROLL);
        check(LabTimeline.gesture(false,0,500,500)==LabTimeline.MOVE);
        check(LabTimeline.gesture(false,LabTimeline.START,0,500)==LabTimeline.START);
        check(LabTimeline.gesture(false,LabTimeline.END,0,500)==LabTimeline.END);
        for(int edge:new int[]{0,LabTimeline.START,LabTimeline.END})check(LabTimeline.gesture(true,edge,1000,500)==LabTimeline.SCROLL);
        check(LabTimeline.scrollTarget(1,8,-20,100)==2);
        check(LabTimeline.scrollTarget(4,8,220,100)==2);
        check(LabTimeline.scrollTarget(0,8,90,100)==0);
        check(LabTimeline.scrollTarget(7,8,-90,100)==7);
        check(LabTimeline.scrollTarget(4,8,0,100)==4);
        eq(LabTimeline.adjust(t,1,LabTimeline.SCROLL,600),t);
        eq(LabTimeline.adjust(t,1,LabTimeline.MOVE,1000),1000,2000,4500,6500,7000,8000);
        eq(LabTimeline.adjust(t,1,LabTimeline.MOVE,9000),1000,2000,5000,7000,7000,8000);
        eq(LabTimeline.adjust(t,1,LabTimeline.MOVE,-9000),1000,2000,2000,4000,7000,8000);
        eq(LabTimeline.adjust(t,1,LabTimeline.START,9000),1000,2000,5400,5500,7000,8000);
        eq(LabTimeline.adjust(t,1,LabTimeline.END,-9000),1000,2000,3500,3600,7000,8000);
        eq(LabTimeline.adjust(t,1,LabTimeline.END,9000),1000,2000,3500,7000,7000,8000);
        eq(LabTimeline.remove(t,1),1000,2000,7000,8000);
        eq(LabTimeline.split(t,1),1000,2000,3500,4500,4500,5500,7000,8000);
        eq(LabTimeline.merge(t,1),1000,2000,3500,8000);
        eq(LabTimeline.insert(t,1),1000,2000,2000,3500,3500,5500,7000,8000);
        check(LabTimeline.insert(new long[]{0,100,100,200},1)==null);
        check(LabTimeline.split(new long[]{0,100},0)==null);
        eq(LabTimeline.restore(t,3),t);
        check(LabTimeline.restore(t,2).length==4);
        eq(t,1000,2000,3500,5500,7000,8000);
        System.out.println("LabTimeline: "+checks+" checks passed");
    }
}
