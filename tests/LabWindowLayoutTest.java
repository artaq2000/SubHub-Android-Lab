package com.artaq.subhublab;
public final class LabWindowLayoutTest {
    static int checks;
    static void eq(int actual,int expected){if(actual!=expected)throw new AssertionError(actual+" != "+expected);checks++;}
    public static void main(String[] args){
        eq(LabWindowLayout.height(600,12,44,0,84,48,-1),84);
        eq(LabWindowLayout.height(600,12,44,92,84,48,-1),148);
        eq(LabWindowLayout.height(600,12,88,180,84,48,-1),280);
        eq(LabWindowLayout.height(160,12,88,180,84,48,-1),160);
        eq(LabWindowLayout.height(600,12,44,0,84,48,210),210);
        eq(LabWindowLayout.height(600,12,88,180,84,48,100),148);
        eq(LabWindowLayout.height(0,12,88,180,84,48,-1),0);
        eq(LabWindowLayout.rowCount(4,11,4),3);
        eq(LabWindowLayout.rowCount(2,11,4),2);
        eq(LabWindowLayout.rowCount(1,11,4),1);
        for(int i=0;i<11;i++)eq(LabWindowLayout.rowFor(i,2,4),(i/4)%2);
        eq(LabWindowLayout.columns(308,4,60),4);
        eq(LabWindowLayout.cellWidth(308,4,4),74);
        eq(LabWindowLayout.columns(247,4,60),3);
        eq(LabWindowLayout.rowCount(4,11,LabWindowLayout.columns(308,4,60)),3);
        for(int width=60;width<=1200;width++)for(int gap=1;gap<=15;gap++){
            int cols=LabWindowLayout.columns(width,gap,60);
            int cell=LabWindowLayout.cellWidth(width,gap,cols);
            if(cols*cell+(cols-1)*gap>width||cols<1||cols>4)throw new AssertionError("pixel width "+width);
            checks++;
            if(cols==4&&width<4*60+3*gap)throw new AssertionError("minimum");
            checks++;
        }
        for(int r=1;r<=4;r++)for(int c=1;c<=4;c++)for(int n=1;n<=24;n++){
            int rows=LabWindowLayout.rowCount(r,n,c);
            if(rows<1||rows>r)throw new AssertionError("rows");
            checks++;
            for(int i=0;i<n;i++){int at=LabWindowLayout.rowFor(i,rows,c);if(at<0||at>=rows)throw new AssertionError("row");checks++;}
        }
        // Stable seven-control settings row. No wrapping or changing widths between modes.
        for(int width=180;width<=1200;width++)for(int gap=1;gap<=12;gap++){
            int min=54,guide=30,step=28,count=18,title=72;
            int cell=LabWindowLayout.cellWidth(width,gap,LabWindowLayout.columns(width,gap,60));
            int[] w=LabWindowLayout.settingsWidths(width,gap,min,guide,step,count,title,cell);
            eq(w.length,7);eq(w[0],w[2]);eq(w[1],guide);eq(w[3],step);eq(w[4],count);eq(w[5],step);
            if(w[0]<min||w[6]<title)throw new AssertionError("settings minimum");
            checks++;
            eq(java.util.Arrays.stream(w).sum()+6*gap,Math.max(width,2*min+guide+2*step+count+title+6*gap));
        }
        int[] phone=LabWindowLayout.settingsWidths(332,4,54,30,28,18,72,80);
        eq(java.util.Arrays.stream(phone).sum()+24,332);
        System.out.println("LabWindowLayout: "+checks+" checks passed");
    }
}
