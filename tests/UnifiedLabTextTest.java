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
        System.out.println("PASS unified lab: "+checks);
    }
}
