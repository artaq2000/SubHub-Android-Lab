package com.artaq.subhublab;

public final class LabSmartPairTest {
    static int checks;
    static void eq(Object a,Object b){if(!java.util.Objects.equals(a,b))throw new AssertionError(a+" != "+b);checks++;}
    static String apply(String text,int a,int b,boolean quote,boolean outside){
        int[] r=LabSmartPair.bounds(text,a,b);
        if(r==null)return null;
        return text.substring(0,r[0])+LabSmartPair.replacement(text.substring(r[0],r[1]),quote,outside)+text.substring(r[1]);
    }
    public static void main(String[] args){
        eq(apply("أحمد!",0,5,false,false),"(أحمد)!");
        eq(apply("(أحمد)!",0,7,false,false),"أحمد!");
        eq(apply("(أحمد)!",0,7,true,false),"«أحمد»!");
        eq(apply("«أحمد»!",0,7,false,false),"(أحمد)!");
        eq(apply("«أحمد»!",0,7,true,false),"أحمد!");
        eq(apply("\"أحمد\"",1,5,true,false),"أحمد");
        String name="مع (أحمد علي)!";
        eq(apply(name,4,8,false,false),"مع أحمد علي!");
        eq(apply(name,9,12,true,false),"مع «أحمد علي»!");
        eq(apply("وأحمد",0,5,false,true),"و(أحمد)");
        eq(apply("وأحمد",0,5,false,false),"(وأحمد)");
        eq(apply("و(أحمد)",0,7,false,false),"وأحمد");
        eq(apply("و(أحمد)",0,7,true,false),"و«أحمد»");
        eq(apply("أحمد علي",0,8,true,false),"«أحمد علي»");
        eq(apply("مع (أحمد علي)!",0,8,false,false),null);
        eq(apply("<i>أحمد</i>",3,7,false,false),null);
        eq(apply("!",0,1,false,false),null);
        eq(apply("أحمد",0,0,false,false),null);
        System.out.println("LabSmartPair: "+checks+" checks passed");
    }
}
