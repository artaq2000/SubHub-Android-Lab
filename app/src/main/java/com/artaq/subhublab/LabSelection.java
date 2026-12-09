package com.artaq.subhublab;

/** Recover a valid UTF-16 selection after edits without closing the editor. */
final class LabSelection {
    private LabSelection(){}
    static int[] after(String text,int start,int end){
        if(text==null||text.isEmpty())return new int[]{-1,-1};
        int a=Math.max(0,Math.min(text.length(),Math.min(start,end)));
        int b=Math.max(a,Math.min(text.length(),Math.max(start,end)));
        int[] safe=UnifiedLabText.safeRange(text,a,b);
        if(safe!=null&&safe[0]<safe[1]){
            for(int i=safe[0];i<safe[1];){int cp=text.codePointAt(i);if(Character.isLetterOrDigit(cp))return safe;i+=Character.charCount(cp);}
        }
        // After deleting the selected word, prefer the next surviving word, then the previous one.
        for(int i=a;i<text.length();){int cp=text.codePointAt(i);if(Character.isLetterOrDigit(cp)){ArabicLetterEdit.Range r=ReviewTextDelete.wordAt(text,i);if(r!=null)return new int[]{r.start,r.end};}i+=Character.charCount(cp);}
        for(int i=a;i>0;){int cp=text.codePointBefore(i);i-=Character.charCount(cp);if(Character.isLetterOrDigit(cp)){ArabicLetterEdit.Range r=ReviewTextDelete.wordAt(text,i);if(r!=null)return new int[]{r.start,r.end};}}
        return new int[]{0,text.length()};
    }
}
