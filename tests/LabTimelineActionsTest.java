package com.artaq.subhublab;
import java.util.Arrays;
public final class LabTimelineActionsTest {
    static int checks;
    static void eq(Object a,Object b){if(!java.util.Objects.equals(a,b))throw new AssertionError(a+" != "+b);checks++;}
    static void parts(String[] a,String... b){eq(Arrays.toString(a),Arrays.toString(b));}
    public static void main(String[] args){
        parts(LabTimelineActions.words("وقال (فيجاي سالغاونكار) اليوم."),"وقال","(فيجاي سالغاونكار)","اليوم.");
        parts(LabTimelineActions.words("مع «أحمد علي»!"),"مع","«أحمد علي»!");
        parts(LabTimelineActions.words("Don't go"),"Don't","go");
        parts(LabTimelineActions.words("مع (أحمد"),new String[0]);
        parts(LabTimelineActions.words("<i>أحمد</i>"),new String[0]);
        parts(LabTimelineActions.split("وقال (فيجاي سالغاونكار) اليوم.",1),"وقال (فيجاي سالغاونكار)","اليوم.");
        eq(LabTimelineActions.split("كلمة",0),null);
        eq(LabTimelineActions.split("أحمد علي",1),null);
        parts(LabTimelineActions.transfer("مع (أحمد علي)","ذهب اليوم",0,new boolean[]{false,true},true),"مع","(أحمد علي) ذهب اليوم");
        parts(LabTimelineActions.transfer("مع أحمد","ذهب اليوم",1,new boolean[]{false,true},false),"مع أحمد اليوم","ذهب");
        parts(LabTimelineActions.transfer("مع أحمد","ذهب اليوم",0,new boolean[]{true,false},false),"أحمد","ذهب اليوم مع");
        eq(LabTimelineActions.transfer("مع أحمد","ذهب اليوم",0,new boolean[]{true,true},true),null);
        eq(LabTimelineActions.transfer("مع أحمد","ذهب اليوم",0,new boolean[]{false,false},true),null);
        eq(LabTimelineActions.transfer("مع أحمد","أ".repeat(400),0,new boolean[]{true,false},true),null);
        eq(LabTimelineActions.balance("هذا كلام غير مفيد الآن"),"هذا كلام غير\nمفيد الآن");
        eq(LabTimelineActions.balance("- مرحباً\n- أهلاً"),"- مرحباً\n- أهلاً");
        eq(LabTimelineActions.balance("♪ أحبك يا حبيبي ♪"),"♪ أحبك يا حبيبي ♪");
        eq(LabTimelineActions.balance("مع (أحمد علي)"),"مع\n(أحمد علي)");
        eq(LabTimelineActions.merge("أحمد","علي",false),"أحمد علي");
        eq(LabTimelineActions.merge("أحمد","علي",true),"- أحمد\n- علي");
        eq(LabTimelineActions.merge("- أحمد","- علي",true),"- أحمد\n- علي");
        eq(LabTimelineActions.merge("أ".repeat(400),"علي",false),null);
        System.out.println("LabTimelineActions: "+checks+" checks passed");
    }
}
