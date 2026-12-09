package com.artaq.subhublab;

/** Pure geometry and priority rules for the laboratory window. */
final class LabWindowLayout {
    private LabWindowLayout(){}
    static int height(int available,int inset,int fixed,int content,int minimum,int row,int manual){
        if(available<=0)return 0;
        int natural=inset+fixed+content;
        int floor=Math.max(minimum,inset+fixed+Math.min(row,content));
        return Math.min(available,Math.max(floor,manual>0?manual:natural));
    }
    static int columns(int width,int gap,int minimum){
        return Math.max(1,Math.min(4,(Math.max(0,width)+Math.max(0,gap))/Math.max(1,minimum+gap)));
    }
    static int cellWidth(int width,int gap,int columns){
        int c=Math.max(1,columns);
        return Math.max(1,(width-Math.max(0,gap)*(c-1))/c);
    }
    // One settings row, with identical positions in preview and sorting.
    // Minimum sizes are preserved; only exceptionally narrow windows scroll horizontally.
    static int[] settingsWidths(int available,int gap,int actionMin,int guide,int step,int count,int titleMin,int cell){
        int fixed=guide+2*step+count+6*gap;
        int total=Math.max(available,fixed+2*actionMin+titleMin);
        int action=Math.max(actionMin,Math.min(cell,(total-fixed-titleMin)/2));
        int title=total-fixed-2*action;
        return new int[]{action,guide,action,step,count,step,title};
    }
    static int rowCount(int configured,int count,int columns){
        return Math.max(1,Math.min(WordToolLayout.rows(configured),(Math.max(1,count)+Math.max(1,columns)-1)/Math.max(1,columns)));
    }
    // The first screenful has priority: 1..4 then 5..8, not 1..4 then 7..10.
    // Further tools remain accessible by horizontal scrolling.
    static int rowFor(int index,int rows,int columns){
        int n=Math.max(1,rows),c=Math.max(1,columns);
        return (Math.max(0,index)/c)%n;
    }
}
