package com.artaq.subhublab;

/** Stable preference keys; an unavailable action never falls back to deleting text. */
final class LabDeleteChoice {
    static final String TEXT="text", RANGE="range", MARKS="marks", DIACRITICS="diacritics", LINE="line";
    private LabDeleteChoice(){}
    static String normalize(String value,boolean writing){
        if(MARKS.equals(value)||DIACRITICS.equals(value)||TEXT.equals(value)||LINE.equals(value))return value;
        if(!writing&&RANGE.equals(value))return RANGE;
        return TEXT;
    }
    static ReviewTextDelete.Action action(String value){
        if(TEXT.equals(value))return ReviewTextDelete.Action.TEXT;
        if(MARKS.equals(value))return ReviewTextDelete.Action.MARKS;
        if(DIACRITICS.equals(value))return ReviewTextDelete.Action.DIACRITICS;
        return null;
    }
    static boolean meaningful(String value){
        if(value==null)return false;
        String clean=value.replaceAll("<[^<>\\n]+>|\\{\\\\[^{}\\n]*\\}","");
        return clean.codePoints().anyMatch(cp->{
            if("♪♫♬♩".indexOf(cp)>=0)return false;
            int type=Character.getType(cp);
            return Character.isLetterOrDigit(cp)||type==Character.OTHER_SYMBOL||type==Character.MATH_SYMBOL||type==Character.CURRENCY_SYMBOL;
        });
    }
    static String[] removeLine(String[] cues,int cue){
        if(cue<0||cue>=cues.length)return cues;
        String[] out=new String[cues.length-1];
        System.arraycopy(cues,0,out,0,cue);
        System.arraycopy(cues,cue+1,out,cue,cues.length-cue-1);
        return out;
    }
    static boolean overflow(int count,int rows,int columns){
        return count>Math.max(1,rows)*Math.max(1,columns);
    }
}
