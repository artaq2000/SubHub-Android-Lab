package com.artaq.subhublab;
public final class ArabicLetterEditTest {
    static int n;
    static void check(boolean ok){if(!ok)throw new AssertionError("case "+n);n++;}
    public static void main(String[] args){
        String s="(أحمد)، شُكراً!\nHello السلام";
        ArabicLetterEdit.Range w=ArabicLetterEdit.wordAt(s,3);
        check(s.substring(w.start,w.end).equals("أحمد"));
        w=ArabicLetterEdit.wordAt(s,s.indexOf("ش"));
        check(s.substring(w.start,w.end).equals("شُكراً"));
        check(ArabicLetterEdit.letters(s,w).size()==4);
        ArabicLetterEdit.Range last=ArabicLetterEdit.letters(s,w).get(3);
        check(s.substring(last.start,last.end).equals("اً"));
        check(ArabicLetterEdit.change("ا",5).equals("اً"));
        check(ArabicLetterEdit.change("رَ",1).equals("رُ"));
        check(ArabicLetterEdit.change("رّ",0).equals("رَّ"));
        check(ArabicLetterEdit.change("رْ",4).equals("رّ"));
        check(ArabicLetterEdit.change("رّ",3).equals("رْ"));
        check(ArabicLetterEdit.change("رَّ",-1).equals("ر"));
        check(ArabicLetterEdit.change("هٰ",0).equals("هَٰ"));
        check(ArabicLetterEdit.change("هٰ",-1).equals("ه"));
        check(ArabicLetterEdit.change("آ",0).contains("\u0653"));
        check(ArabicLetterEdit.wordAt(s,s.indexOf("Hello")+2)==null);
        check(ArabicLetterEdit.wordAt("  ",1)==null);
        check(ArabicLetterEdit.letters("سـلام",ArabicLetterEdit.wordAt("سـلام",1)).size()==4);
        for(String word:new String[]{"السلام","مُحَمَّد","بالاستقلال","شكرًا","العَرَبِيَّة"}){
            ArabicLetterEdit.Range r=ArabicLetterEdit.wordAt(word,word.length());
            for(ArabicLetterEdit.Range l:ArabicLetterEdit.letters(word,r)){
                String cluster=word.substring(l.start,l.end);
                for(int k=-1;k<8;k++){
                    String changed=ArabicLetterEdit.change(cluster,k);
                    check(changed.codePointAt(0)==cluster.codePointAt(0));
                    check(ArabicLetterEdit.change(changed,k).equals(changed));
                }
            }
        }
        System.out.println("ArabicLetterEdit: "+n+" assertions passed");
    }
}
