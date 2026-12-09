package com.artaq.subhublab;

import java.util.ArrayList;
import java.util.regex.Pattern;

/** Toggle or convert a complete paired expression, never split an existing pair. */
final class LabSmartPair {
    private LabSmartPair(){}
    private static final Pattern TAG=Pattern.compile("<[^<>\n]+>|\\{\\\\[^{}\n]*\\}");
    private static final String OPEN="(（«“\"", CLOSE=")）»”\"";
    static final class Range {
        final int a,b; final char open,close;
        Range(int a,int b,char o,char c){this.a=a;this.b=b;open=o;close=c;}
    }
    static Range enclosing(String s,int a,int b){
        if(s==null||a<0||b<=a||b>s.length()||TAG.matcher(s).find())return null;
        ArrayList<Integer> stack=new ArrayList<>();Range best=null;
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(!stack.isEmpty()){
                int j=stack.get(stack.size()-1);
                if(CLOSE.charAt(OPEN.indexOf(s.charAt(j)))==c){
                    stack.remove(stack.size()-1);
                    if(j<b&&i+1>a&&(best==null||i+1-j>best.b-best.a))best=new Range(j,i+1,s.charAt(j),c);
                    continue;
                }
            }
            if(OPEN.indexOf(c)>=0)stack.add(i);
        }
        return best;
    }
    static int[] bounds(String s,int a,int b){
        if(s==null||a<0||b<=a||b>s.length()||TAG.matcher(s).find())return null;
        // Preserve punctuation outside the wrapper; extend any touched existing pair.
        int[] safe=UnifiedLabText.safeRange(s,a,b);if(safe==null)return null;
        a=safe[0];b=safe[1];
        Range pair=enclosing(s,a,b);
        if(pair!=null){
            // If only one word inside a compound name is selected, toggle the whole name.
            if(a>=pair.a&&b<=pair.b)return new int[]{pair.a,pair.b};
            if(a+1==pair.a&&s.charAt(a)=='و'&&(b<=pair.b||s.substring(pair.b,b).matches("[،؛:,.!?؟…]+")))return new int[]{a,pair.b};
            if(a>=pair.a&&a<pair.b&&b>pair.b&&s.substring(pair.b,b).matches("[،؛:,.!?؟…]+"))return new int[]{pair.a,pair.b};
            if(a<pair.a||b>pair.b)return null;
        }
        while(b>a&&"،؛:,.!?؟…".indexOf(s.charAt(b-1))>=0)b--;
        if(b<=a||!LabDeleteChoice.meaningful(s.substring(a,b)))return null;
        // Refuse incomplete or conflicting wrappers instead of creating orphan marks.
        for(int i=a;i<b;i++)if((OPEN+CLOSE).indexOf(s.charAt(i))>=0)return null;
        return new int[]{a,b};
    }
    static String replacement(String raw,boolean quote,boolean wawOutside){
        if(raw==null||raw.isEmpty())return raw;
        char open=quote?'«':'(',close=quote?'»':')';
        if(raw.length()>2&&raw.charAt(0)=='و'&&OPEN.indexOf(raw.charAt(1))>=0)return "و"+replacement(raw.substring(1),quote,false);
        int existing=OPEN.indexOf(raw.charAt(0));
        if(existing>=0&&raw.length()>1&&raw.charAt(raw.length()-1)==CLOSE.charAt(existing)){
            String inner=raw.substring(1,raw.length()-1);
            boolean same=quote?existing>=2:existing<=1;
            return same?inner:open+inner+close;
        }
        if(wawOutside&&raw.startsWith("و")&&raw.length()>1)return "و"+open+raw.substring(1)+close;
        return open+raw+close;
    }
}
