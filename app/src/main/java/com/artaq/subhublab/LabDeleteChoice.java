package com.artaq.subhublab;

/** Stable preference keys; an unavailable action never falls back to deleting text. */
final class LabDeleteChoice {
    static final String TEXT="text", RANGE="range", MARKS="marks", DIACRITICS="diacritics";
    private LabDeleteChoice(){}
    static String normalize(String value,boolean writing){
        if(MARKS.equals(value)||DIACRITICS.equals(value)||TEXT.equals(value))return value;
        if(!writing&&RANGE.equals(value))return RANGE;
        return TEXT;
    }
    static ReviewTextDelete.Action action(String value){
        if(TEXT.equals(value))return ReviewTextDelete.Action.TEXT;
        if(MARKS.equals(value))return ReviewTextDelete.Action.MARKS;
        if(DIACRITICS.equals(value))return ReviewTextDelete.Action.DIACRITICS;
        return null;
    }
    static boolean overflow(int count,int rows,int columns){
        return count>Math.max(1,rows)*Math.max(1,columns);
    }
}
