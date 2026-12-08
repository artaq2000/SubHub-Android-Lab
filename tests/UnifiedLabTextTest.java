package com.artaq.subhublab;
public final class UnifiedLabTextTest {
    static int checks;
    static void check(boolean ok){if(!ok)throw new AssertionError("check "+(checks+1));checks++;}
    public static void main(String[] args){
        String s="من رواية بعنوان دريشيام. John 😀";
        ArabicLetterEdit.Range r=UnifiedLabText.wordAt(s,s.indexOf("رواية")+2);
        check(s.substring(r.start,r.end).equals("رواية"));
        r=UnifiedLabText.wordAt(s,s.indexOf("John")+2);
        check(s.substring(r.start,r.end).equals("John"));
        r=UnifiedLabText.wordAt("أهلاً",3);check(r.start==0&&r.end==5);
        check(UnifiedLabText.wordAt("😀",1)==null);
        check(UnifiedLabText.wrap("أحمد","(",")").equals("(أحمد)"));
        check(UnifiedLabText.wrap("(أحمد)","(",")").equals("أحمد"));
        check(UnifiedLabText.music("أحبك").equals("♪ أحبك ♪"));
        check(UnifiedLabText.music("♪ أحبك ♪").equals("أحبك"));
        check(UnifiedLabText.clear("♪ (أحمد) ♪").equals("أحمد"));
        check(UnifiedLabText.clearRange("مع (أحمد)!",4,8).equals("مع أحمد!"));
        check(UnifiedLabText.clearRange("(أحمد علي)",1,5).equals("أحمد علي"));
        check(UnifiedLabText.clear("Don't (John)!").equals("Don't John!"));
        check(UnifiedLabText.clear("<i>(John)</i>").equals("<i>John</i>"));
        check(UnifiedLabText.clearDiacritics("(أَحْمَد)",1,7).equals("(أحمد)"));
        check(UnifiedLabText.clearRange("John!",0,4).equals("John!"));
        check(UnifiedLabText.safeRange("😀",1,2)[0]==0);
        int[] d=UnifiedLabText.deletionRange("مع (أحمد)!",4,8);
        check(d[0]==2&&d[1]==9);
        d=UnifiedLabText.deletionRange("مع (أحمد علي)!",4,8);
        check(d[0]==4&&d[1]==9);
        System.out.println("PASS unified lab: "+checks);
    }
}
