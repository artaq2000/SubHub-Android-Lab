package com.artaq.subhublab;

public final class LabInlineEditTest {
    private static int checks;
    private static void eq(Object a,Object b){if(!java.util.Objects.equals(a,b))throw new AssertionError(a+" != "+b);checks++;}
    public static void main(String[] args){
        eq(LabInlineEdit.canSave("السلام عليكم"),true);
        eq(LabInlineEdit.canSave("Hello\nworld!"),true);
        eq(LabInlineEdit.canSave(""),false);
        eq(LabInlineEdit.canSave("  ! "),true);
        eq(LabInlineEdit.canSave(null),false);
        eq(LabInlineEdit.canSave("أ".repeat(400)),true);
        eq(LabInlineEdit.canSave("أ".repeat(401)),false);
        eq(LabInlineEdit.next(0,3,-1),-1);
        eq(LabInlineEdit.next(0,3,1),1);
        eq(LabInlineEdit.next(1,3,-1),0);
        eq(LabInlineEdit.next(2,3,1),-1);
        eq(LabInlineEdit.next(0,0,1),-1);
        eq(LabInlineEdit.next(0,3,0),-1);
        eq(LabInlineEdit.shouldDelete(""),true);
        eq(LabInlineEdit.shouldDelete("  ! "),false);
        eq(LabInlineEdit.shouldDelete(" \n\t "),true);
        eq(LabInlineEdit.shouldDelete("<i> </i>"),true);
        eq(LabInlineEdit.shouldDelete("♪"),false);
        eq(LabInlineEdit.canSave("…"),true);
        eq(LabInlineEdit.shouldDelete("أحمد"),false);
        eq(LabInlineEdit.shouldDelete(null),false);
        eq(LabInlineEdit.shouldDelete("!".repeat(401)),false);
        eq(LabInlineEdit.afterDelete(2,1,3),1);
        eq(LabInlineEdit.afterDelete(0,1,3),0);
        eq(LabInlineEdit.afterDelete(1,1,3),-1);
        eq(LabInlineEdit.afterDelete(0,0,1),-1);
        eq(LabInlineEdit.afterDelete(3,1,3),-1);
        System.out.println("LabInlineEdit: "+checks+" checks passed");
    }
}
