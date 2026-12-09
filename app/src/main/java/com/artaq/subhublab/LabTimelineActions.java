package com.artaq.subhublab;

import java.util.*;
import java.util.regex.*;

/** Standalone toolbar text operations. A compound marked phrase is one selectable item. */
final class LabTimelineActions {
    private LabTimelineActions(){}
    private static final Pattern TAG=Pattern.compile("<[^<>\n]+>|\\{\\\\[^{}\n]*\\}");
    private static final String OPEN="(［[（«‹“‘", CLOSE=")］]）»›”’";
    static String[] words(String s){
        if(s==null||TAG.matcher(s).find())return new String[0];
        ArrayList<String> out=new ArrayList<>();ArrayDeque<Character> stack=new ArrayDeque<>();
        int start=-1;
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(Character.isWhitespace(c)||Character.isSpaceChar(c)){
                if(start>=0&&stack.isEmpty()){out.add(s.substring(start,i));start=-1;}
                continue;
            }
            if(start<0)start=i;
            if((c=='’'||c=='‘')&&i>0&&i+1<s.length()&&Character.isLetterOrDigit(s.charAt(i-1))&&Character.isLetterOrDigit(s.charAt(i+1)))continue;
            if(c=='"'){if(!stack.isEmpty()&&stack.peek()=='"')stack.pop();else stack.push('"');continue;}
            int a=OPEN.indexOf(c),b=CLOSE.indexOf(c);
            if(a>=0)stack.push(CLOSE.charAt(a));
            else if(b>=0){if(stack.isEmpty()||stack.pop()!=c)return new String[0];}
        }
        if(!stack.isEmpty())return new String[0];
        if(start>=0)out.add(s.substring(start));
        return out.toArray(new String[0]);
    }
    static String[] split(String s,int after){
        String[] w=words(s);if(after<0||after>=w.length-1)return null;
        return new String[]{String.join(" ",Arrays.copyOfRange(w,0,after+1)),String.join(" ",Arrays.copyOfRange(w,after+1,w.length))};
    }
    static String[] transfer(String a,String b,int source,boolean[] chosen,boolean atStart){
        if(source<0||source>1||chosen==null)return null;
        String[] w=words(source==0?a:b),target=words(source==0?b:a);
        if(w.length!=chosen.length||target.length==0)return null;
        ArrayList<String> keep=new ArrayList<>(),move=new ArrayList<>();
        for(int i=0;i<w.length;i++)(chosen[i]?move:keep).add(w[i]);
        if(move.isEmpty()||keep.isEmpty())return null;
        String remain=String.join(" ",keep),moved=String.join(" ",move),dest=source==0?b:a;
        String joined=atStart?moved+" "+dest.trim():dest.trim()+" "+moved;
        if(remain.length()>400||joined.length()>400)return null;
        return source==0?new String[]{remain,joined}:new String[]{joined,remain};
    }
    static String balance(String s){
        if(s==null||s.matches("(?s).*[<>{}♪♫].*")||s.matches("(?s).*(?:^|\\n)\\s*[-–—].*")||s.split("\\n",-1).length>2)return s;
        String[] w=words(s);if(w.length<2)return s;
        int best=-1,score=Integer.MAX_VALUE;
        for(int i=0;i<w.length-1;i++){String[] p=split(s,i);int d=Math.abs(p[0].length()-p[1].length());if(d<score){score=d;best=i;}}
        String[] p=split(s,best);return p==null?s:p[0]+"\n"+p[1];
    }
    static String merge(String a,String b,boolean dialogue){
        if(a==null||b==null||a.trim().isEmpty()||b.trim().isEmpty())return null;
        String result=dialogue?dialoguePart(a)+"\n"+dialoguePart(b):a+" "+b;
        return result.length()<=400?result:null;
    }
    private static String dialoguePart(String s){String t=s.trim();return t.startsWith("-")||t.startsWith("–")||t.startsWith("—")?t:"- "+t;}
}
