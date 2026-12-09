package com.artaq.subhublab;

public final class LabDeleteChoiceTest {
    static int checks;
    static void eq(Object a,Object b){if(!java.util.Objects.equals(a,b))throw new AssertionError(a+" != "+b);checks++;}
    public static void main(String[] args){
        eq(LabDeleteChoice.normalize("",false),"text");
        eq(LabDeleteChoice.normalize("unknown",false),"text");
        eq(LabDeleteChoice.normalize("range",true),"text");
        eq(LabDeleteChoice.normalize("range",false),"range");
        eq(LabDeleteChoice.normalize("marks",true),"marks");
        eq(LabDeleteChoice.normalize("diacritics",false),"diacritics");
        eq(LabDeleteChoice.action("text"),ReviewTextDelete.Action.TEXT);
        eq(LabDeleteChoice.action("marks"),ReviewTextDelete.Action.MARKS);
        eq(LabDeleteChoice.action("diacritics"),ReviewTextDelete.Action.DIACRITICS);
        eq(LabDeleteChoice.action("range"),null);
        eq(LabDeleteChoice.action("unknown"),null);
        eq(ReviewTextDelete.apply("أنت تريد",0,3,LabDeleteChoice.action("diacritics")),null);
        eq(ReviewTextDelete.apply("أنت تريد",0,3,LabDeleteChoice.action("marks")),null);
        eq(ReviewTextDelete.apply("لا، أبداً!",4,"لا، أبداً!".length(),LabDeleteChoice.action("text")).text,"لا،");
        eq(LabDeleteChoice.overflow(11,3,4),false);
        eq(LabDeleteChoice.overflow(11,2,4),true);
        eq(LabDeleteChoice.overflow(11,4,3),false);
        for(int n=0;n<40;n++)for(int r=1;r<=4;r++)for(int c=1;c<=4;c++)eq(LabDeleteChoice.overflow(n,r,c),n>r*c);
        System.out.println("LabDeleteChoice: "+checks+" checks passed");
    }
}
