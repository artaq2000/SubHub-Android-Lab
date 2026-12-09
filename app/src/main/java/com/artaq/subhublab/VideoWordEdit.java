package com.artaq.subhublab;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Video selection operations. Formatting tags are never editable text. */
final class VideoWordEdit {
    private static final Pattern TAG=Pattern.compile("<[^<>\n]+>|\\{\\\\[^{}\n]*\\}");
    private VideoWordEdit(){}
    private static boolean overlap(String text,int a,int b){
        Matcher m=TAG.matcher(text);
        while(m.find())if(a<m.end()&&b>m.start())return true;
        return false;
    }
    private static boolean valid(String text,int a,int b){
        return text!=null&&a>=0&&b<=text.length()&&a<b&&
                (a==0||!Character.isLowSurrogate(text.charAt(a)))&&
                (b==text.length()||!Character.isLowSurrogate(text.charAt(b)));
    }
    static List<ArabicLetterEdit.Range> letters(String text,int a,int b){
        List<ArabicLetterEdit.Range> out=new ArrayList<>();
        if(!valid(text,a,b))return out;
        for(ArabicLetterEdit.Range r:ArabicLetterEdit.letters(text,new ArabicLetterEdit.Range(a,b)))
            if(!overlap(text,r.start,r.end))out.add(r);
        return out;
    }
    static String changeLetter(String text,int a,int b,int index,int mark){
        List<ArabicLetterEdit.Range> letters=letters(text,a,b);
        if(index<0||index>=letters.size())return text;
        ArabicLetterEdit.Range r=letters.get(index);
        return text.substring(0,r.start)+ArabicLetterEdit.change(text.substring(r.start,r.end),mark)+text.substring(r.end);
    }
    static String toggleLetter(String text,int a,int b,int index,int mark){
        List<ArabicLetterEdit.Range> items=letters(text,a,b);
        if(index<0||index>=items.size()||mark< -1||mark>=ArabicLetterEdit.MARKS.length)return text;
        ArabicLetterEdit.Range r=items.get(index);String old=text.substring(r.start,r.end);
        String replacement=mark>=0&&old.contains(ArabicLetterEdit.MARKS[mark])?old.replace(ArabicLetterEdit.MARKS[mark],""):ArabicLetterEdit.change(old,mark);
        return text.substring(0,r.start)+replacement+text.substring(r.end);
    }
    static String insertSign(String text,int a,int b,String sign,boolean before){
        if(!valid(text,a,b)||sign==null||sign.length()!=1||"؟!…،.-".indexOf(sign.charAt(0))<0)return text;
        Matcher m=TAG.matcher(text);
        while(m.find())if(a>m.start()&&a<m.end()||b>m.start()&&b<m.end())return text;
        int p=before?a:b;
        // Insert inside leading/trailing tags, never inside their markup.
        boolean moved;
        do{
            moved=false;m.reset();
            while(m.find()){
                if(before&&m.start()==p&&m.end()<=b){p=m.end();moved=true;break;}
                if(!before&&m.end()==p&&m.start()>=a){p=m.start();moved=true;break;}
            }
        }while(moved);
        if(p<a||p>b||!hasVisibleText(text.substring(a,b)))return text;
        return text.substring(0,p)+sign+text.substring(p);
    }
    static boolean hasVisibleText(String text){
        return text!=null&&TAG.matcher(text).replaceAll("").codePoints().anyMatch(cp->!Character.isWhitespace(cp)&&!Character.isSpaceChar(cp)&&Character.getType(cp)!=Character.FORMAT);
    }
}
