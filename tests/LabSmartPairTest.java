package com.artaq.subhublab;

public final class LabSmartPairTest {
    static int checks;
    static void eq(Object a,Object b){if(!java.util.Objects.equals(a,b))throw new AssertionError(a+" != "+b);checks++;}
    static String apply(String text,int a,int b,boolean quote,boolean outside){
        int[] r=LabSmartPair.bounds(text,a,b);
        if(r==null)return null;
        return text.substring(0,r[0])+LabSmartPair.replacement(text.substring(r[0],r[1]),quote,outside)+text.substring(r[1]);
    }
    static String direct(String s,int a,int b,boolean quote){ReviewTextDelete.Edit e=LabSmartPair.direct(s,a,b,quote);return e==null?null:e.text;}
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
        eq(direct("وأحمد",1,5,false),"و(أحمد)");
        eq(direct("وأحمد",0,5,false),"(وأحمد)");
        eq(direct("و(أحمد)",0,7,false),"(و(أحمد))");
        eq(direct("و(أحمد)",2,6,false),"وأحمد");
        eq(direct("مع (أحمد علي)!",4,8,true),"مع («أحمد» علي)!");
        String all="وقال «فيجاي سالغاونكار» اليوم.";
        eq(direct(all,0,all.length(),false),"(وقال «فيجاي سالغاونكار» اليوم).");
        eq(direct(all,0,all.length(),true),"«وقال «فيجاي سالغاونكار» اليوم».");
        eq(direct("(أحمد علي)",0,10,false),"أحمد علي");
        eq(direct("وليد",0,4,false),"(وليد)");
        String mixed="قال (أحمد) «سأعود قريباً».";
        eq(direct(mixed,0,mixed.length(),false),"(قال (أحمد) «سأعود قريباً»).");
        eq(direct(mixed,4,10,true),"قال «أحمد» «سأعود قريباً».");
        eq(direct("«(أحمد)»",1,7,false),"«أحمد»");
        eq(direct("«(أحمد)»",2,6,true),"««أحمد»»");
        eq(direct("مع (أحمد علي)!",3,8,true),null);
        eq(direct("هذا (اسم غير مكتمل.",0,"هذا (اسم غير مكتمل.".length(),false),null);
        eq(direct("Don't go",0,5,true),"«Don't» go");
        eq(direct("“أحمد”",1,5,true),"أحمد");
        eq(direct("«أحمد»",0,6,false),"(أحمد)");
        System.out.println("LabSmartPair: "+checks+" checks passed");
    }
}
