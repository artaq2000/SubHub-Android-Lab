package com.artaq.subhublab;

import java.util.ArrayList;
import java.util.List;

/** UTF-16 ranges for Arabic letters, including their combining marks. No UI dependencies. */
final class ArabicLetterEdit {
    static final String[] MARKS={"\u064e","\u064f","\u0650","\u0652","\u0651","\u064b","\u064c","\u064d"};
    static final class Range {
        final int start,end;
        Range(int a,int b){start=a;end=b;}
    }
    private ArabicLetterEdit(){}
    static boolean letter(int cp){
        return cp!=0x0640 && Character.isLetter(cp) && Character.UnicodeScript.of(cp)==Character.UnicodeScript.ARABIC;
    }
    static boolean combining(int cp){
        int t=Character.getType(cp);
        return t==Character.NON_SPACING_MARK||t==Character.COMBINING_SPACING_MARK||t==Character.ENCLOSING_MARK;
    }
    static boolean managed(int cp){return cp>=0x064b&&cp<=0x0652||cp==0x0670;}
    static List<Range> letters(String s,Range word){
        List<Range> out=new ArrayList<>();
        if(word==null)return out;
        for(int i=word.start;i<word.end;){
            int cp=s.codePointAt(i),a=i;i+=Character.charCount(cp);
            if(!letter(cp))continue;
            while(i<word.end&&combining(s.codePointAt(i)))i+=Character.charCount(s.codePointAt(i));
            out.add(new Range(a,i));
        }
        return out;
    }
    static boolean wordPart(int cp){return letter(cp)||combining(cp)||cp==0x0640||cp==0x200c||cp==0x200d;}
    static Range wordAt(String s,int offset){
        int p=Math.max(0,Math.min(offset,s.length()));
        if(p>0&&p<s.length()&&Character.isLowSurrogate(s.charAt(p))&&Character.isHighSurrogate(s.charAt(p-1)))p--;
        if(p==s.length()||!wordPart(s.codePointAt(p))){
            if(p==0||!wordPart(s.codePointBefore(p)))return null;
            p-=Character.charCount(s.codePointBefore(p));
        }
        int a=p,b=p;
        while(a>0&&wordPart(s.codePointBefore(a)))a-=Character.charCount(s.codePointBefore(a));
        while(b<s.length()&&wordPart(s.codePointAt(b)))b+=Character.charCount(s.codePointAt(b));
        Range r=new Range(a,b);
        return letters(s,r).isEmpty()?null:r;
    }
    static String change(String cluster,int k){
        if(cluster.isEmpty()||!letter(cluster.codePointAt(0))||k< -1||k>=MARKS.length)return cluster;
        int n=Character.charCount(cluster.codePointAt(0));
        StringBuilder other=new StringBuilder();boolean shadda=false,dagger=false;String vowel="";
        for(int i=n;i<cluster.length();){
            int cp=cluster.codePointAt(i);i+=Character.charCount(cp);
            if(cp==0x0651)shadda=true;
            else if(cp==0x0670)dagger=true;
            else if(cp>=0x064b&&cp<=0x0652)vowel=new String(Character.toChars(cp));
            else other.appendCodePoint(cp);
        }
        StringBuilder out=new StringBuilder(cluster.substring(0,n));
        if(k>=0){
            if(k==4){shadda=true;if("\u0652".equals(vowel))vowel="";}
            else{vowel=MARKS[k];if(k==3)shadda=false;}
            if(shadda)out.append('\u0651');
            out.append(vowel);
            if(dagger)out.append('\u0670');
        }
        return out.append(other).toString();
    }
}
