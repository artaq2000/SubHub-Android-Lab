package com.artaq.subhublab;

public final class LabSelectionTest {
    static int checks;
    static void selected(String text,int a,int b,String expected){
        int[] r=LabSelection.after(text,a,b);
        if(r[0]<0||r[1]<=r[0]||r[1]>text.length())throw new AssertionError("invalid selection");
        String actual=text.substring(r[0],r[1]);
        if(!expected.equals(actual))throw new AssertionError(actual+" != "+expected);
        checks++;
    }
    static void edit(String text,String part,ReviewTextDelete.Action action,String expected,String selection){
        int a=text.indexOf(part);
        ReviewTextDelete.Edit e=ReviewTextDelete.apply(text,a,a+part.length(),action);
        if(e==null||!expected.equals(e.text))throw new AssertionError("edit "+text);
        checks++;selected(e.text,e.start,e.end,selection);
    }
    public static void main(String[] args){
        edit("وقال «فيجاي سالغاونكار» اليوم.","«فيجاي",ReviewTextDelete.Action.MARKS,"وقال فيجاي سالغاونكار اليوم.","فيجاي");
        edit("أَحْمَد عَلِيّ عاد","عَلِيّ",ReviewTextDelete.Action.DIACRITICS,"أَحْمَد علي عاد","علي");
        edit("لا، أبداً!","أبداً!",ReviewTextDelete.Action.TEXT,"لا،","لا");
        edit("هذا كلام غير مفيد","كلام",ReviewTextDelete.Action.TEXT,"هذا غير مفيد","غير");
        selected("♪ أحمد عاد ♪",2,6,"أحمد");
        selected("أحمد عاد",0,4,"أحمد");
        selected("أحمد\nعاد",5,8,"عاد");
        selected("أَحْمَد",1,2,"أَ");
        selected("Hello",5,5,"Hello");
        int[] empty=LabSelection.after("",0,0);if(empty[0]!=-1||empty[1]!=-1)throw new AssertionError("empty");checks++;
        System.out.println("LabSelection: "+checks+" checks passed");
    }
}
