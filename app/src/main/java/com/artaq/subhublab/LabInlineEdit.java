package com.artaq.subhublab;

/** Shared guard for saving an inline draft and advancing to a neighbouring cue. */
final class LabInlineEdit {
    private LabInlineEdit(){}
    static boolean canSave(String text){return text!=null&&text.length()<=400&&VideoWordEdit.hasVisibleText(text);}
    static boolean shouldDelete(String text){return text!=null&&text.length()<=400&&!VideoWordEdit.hasVisibleText(text);}
    static int afterDelete(int requested,int removed,int oldCount){
        if(requested<0||requested>=oldCount||removed<0||removed>=oldCount||requested==removed)return -1;
        return requested>removed?requested-1:requested;
    }
    static int next(int current,int count,int step){
        if(current<0||current>=count||step!=1&&step!=-1)return -1;
        int target=current+step;
        return target>=0&&target<count?target:-1;
    }
}
