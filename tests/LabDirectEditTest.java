package com.artaq.subhublab;

public final class LabDirectEditTest {
    private static int checks;
    static void eq(Object a,Object b){if(!java.util.Objects.equals(a,b))throw new AssertionError(a+" != "+b);checks++;}
    static void token(String s,int i,String expected){int[] r=LabDirectEdit.token(s,i);eq(r==null?null:s.substring(r[0],r[1]),expected);}
    static String del(String s,int a,int b){ReviewTextDelete.Edit e=LabDirectEdit.delete(s,a,b);return e==null?null:e.text;}
    static String sign(String s,int a,int b,String mark,boolean before){ReviewTextDelete.Edit e=LabDirectEdit.sign(s,a,b,mark,before);return e==null?null:e.text;}
    public static void main(String[] args){
        token("لا، أبداً!",2,"،");
        token("لا، أبداً!",4,"أبداً");
        token("لا، أبداً!",9,"!");
        token("مع (أحمد علي)!",3,"(");
        token("مع (أحمد علي)!",5,"أحمد");
        token("Don't remove",3,"Don't");
        token("مع أحمد",2,null);
        token("<i>أحمد</i>",1,null);
        token("🙂!",1,"🙂");
        eq(del("لا، أبداً!",2,3),"لا أبداً!");
        eq(del("مع (أحمد علي)!",3,4),"مع أحمد علي!");
        eq(del("مع (أحمد علي)!",12,13),"مع أحمد علي!");
        eq(del("هذا كلام مفيد",4,8),"هذا مفيد");
        eq(del("Don't go",0,5),"go");
        eq(del("لا،",2,3),"لا");
        eq(del("أحمد",0,4),"");
        eq(del("<i>أحمد</i>",1,2),null);
        eq(LabDirectEdit.empty("  "),true);
        eq(LabDirectEdit.empty("<i> </i>"),true);
        eq(LabDirectEdit.empty("♪"),false);
        eq(LabDirectEdit.empty("…"),false);
        eq(sign("أحمد!",0,4,"؟",false),"أحمد؟");
        eq(sign("أحمد!",0,4,"!",false),"أحمد");
        eq(sign("أحمد",0,4,"!",false),"أحمد!");
        eq(sign("!أحمد",1,5,"؟",true),"؟أحمد");
        eq(sign("!أحمد",1,5,"!",true),"أحمد");
        eq(sign("أحمد؟!",0,4,"…",false),"أحمد…");
        eq(sign("قال أحمد اليوم",4,8,"؛",false),"قال أحمد؛ اليوم");
        eq(sign("قال أحمد اليوم",4,8,":",true),"قال :أحمد اليوم");
        ReviewTextDelete.Edit e=LabDirectEdit.sign("أحمد",0,4,"؟",true);
        eq(e.start,1);eq(e.end,5);
        eq(LabDirectEdit.sign("<i>أحمد</i>",0,7,"!",false),null);
        eq(java.util.Arrays.toString(LabDirectEdit.wawSelection("وأحمد",0,0,5,-1,-1)),"[0, 1]");
        eq(java.util.Arrays.toString(LabDirectEdit.wawSelection("وأحمد",0,0,5,0,5)),"[1, 5]");
        eq(java.util.Arrays.toString(LabDirectEdit.wawSelection("وأحمد",0,0,5,1,5)),"[0, 5]");
        eq(java.util.Arrays.toString(LabDirectEdit.wawSelection("وليد",2,0,4,-1,-1)),"[0, 4]");
        eq(del("وأحمد",0,1),"أحمد");
        eq(del("«(أحمد)»",1,2),"«أحمد»");
        eq(del("«(أحمد)»",0,1),"(أحمد)");
        eq(del("«(أحمد)»",6,7),"«أحمد»");
        eq(del("قال (أحمد) «علي»",4,5),"قال أحمد «علي»");
        eq(del("قال (أحمد",4,5),"قال أحمد");
        System.out.println("LabDirectEdit: "+checks+" checks passed");
    }
}
