package com.artaq.subhublab;

public final class WordToolLayoutTest {
    private static int checks;
    private static void check(boolean condition){if(!condition)throw new AssertionError("check "+checks);checks++;}
    public static void main(String[] args){
        check(WordToolLayout.DEFAULT_ROWS==2);
        check(WordToolLayout.rows(-1)==1);
        check(WordToolLayout.rows(8)==4);
        check(WordToolLayout.occupiedRows(4,0)==1);
        check(!WordToolLayout.key("order",true).equals(WordToolLayout.key("order",false)));
        check(WordToolLayout.defaultRows(true)==1);
        check(WordToolLayout.defaultRows(false)==2);
        for(int value=-3;value<=12;value++){
            check(WordToolLayout.rows(value,true)>=1&&WordToolLayout.rows(value,true)<=2);
            check(WordToolLayout.rows(value,false)==WordToolLayout.rows(value));
        }
        for(int n=1;n<=30;n++)for(int r=1;r<=4;r++){
            int rows=WordToolLayout.occupiedRows(r,n),prev=-1;
            int[] used=new int[rows];
            for(int i=0;i<n;i++){
                int row=WordToolLayout.rowFor(i,n,r);
                check(row>=prev&&row>=0&&row<rows);prev=row;used[row]++;
            }
            for(int u:used)check(u>0);
        }
        String[] ids={"paren","quote","diacritics","symbols"};
        check(WordToolLayout.visibleOrder("undo,-quote,cut,paren,-symbols,transfer,paren",ids).equals(java.util.Arrays.asList("quote","paren","symbols","diacritics")));
        check(WordToolLayout.visibleOrder("",ids).equals(java.util.Arrays.asList(ids)));
        check(WordToolLayout.visibleOrder("garbage,-garbage",ids).equals(java.util.Arrays.asList(ids)));
        System.out.println("WordToolLayout: "+checks+" checks passed");
    }
}
