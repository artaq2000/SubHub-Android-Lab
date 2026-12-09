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
    // The direct editor treats marked ranges as structure, not text to normalize.
    private static final String DIRECT_OPEN="([（［«‹“‘❛❝〝„‟‚‛\"'＂＇";
    private static final String DIRECT_CLOSE=")]）］»›”’❜❞〞””’’\"'＂＇";
    private static boolean apostrophe(String s,int i){
        return "'’‘＇".indexOf(s.charAt(i))>=0&&i>0&&i+1<s.length()
            &&Character.isLetterOrDigit(s.codePointBefore(i))&&Character.isLetterOrDigit(s.codePointAt(i+1));
    }
    private static boolean matches(char open,char close){
        int i=DIRECT_OPEN.indexOf(open);
        return i>=0&&(DIRECT_CLOSE.charAt(i)==close||open=='〝'&&close=='〟');
    }
    private static boolean mark(String s,int i){
        char c=s.charAt(i);return !apostrophe(s,i)&&(DIRECT_OPEN.indexOf(c)>=0||DIRECT_CLOSE.indexOf(c)>=0||c=='〟');
    }
    private static ArrayList<Range> directPairs(String s){
        ArrayList<Integer> stack=new ArrayList<>();ArrayList<Range> pairs=new ArrayList<>();
        for(int i=0;i<s.length();i++){
            if(!mark(s,i))continue;
            char c=s.charAt(i);
            if(!stack.isEmpty()&&matches(s.charAt(stack.get(stack.size()-1)),c)){
                int left=stack.remove(stack.size()-1);pairs.add(new Range(left,i+1,s.charAt(left),c));
            }else if(DIRECT_OPEN.indexOf(c)>=0)stack.add(i);
        }
        return pairs;
    }
    /** Delete exactly the chosen delimiter and its matching partner, never adjacent pairs. */
    static ReviewTextDelete.Edit deletePair(String s,int offset){
        if(s==null||offset<0||offset>=s.length()||TAG.matcher(s).find()||!mark(s,offset))return null;
        for(Range r:directPairs(s))if(offset==r.a||offset==r.b-1){
            String next=s.substring(0,r.a)+s.substring(r.a+1,r.b-1)+s.substring(r.b);
            return new ReviewTextDelete.Edit(next,r.a,r.b-2);
        }
        return null;
    }
    /** Wrap only the selected characters, preserving every internal pair.
     * An exactly selected pair (or its complete contents) toggles or converts just that pair.
     * If selection crosses an existing delimiter, refuse rather than silently expanding it. */
    static ReviewTextDelete.Edit direct(String s,int a,int b,boolean quote){
        if(s==null||a<0||b<=a||b>s.length()||TAG.matcher(s).find())return null;
        int[] safe=UnifiedLabText.safeRange(s,a,b);if(safe==null)return null;a=safe[0];b=safe[1];
        while(a<b&&Character.isWhitespace(s.charAt(a)))a++;
        while(b>a&&(Character.isWhitespace(s.charAt(b-1))||"،؛:,.!?؟…".indexOf(s.charAt(b-1))>=0))b--;
        if(a>=b||!LabDeleteChoice.meaningful(s.substring(a,b)))return null;
        ArrayList<Range> pairs=directPairs(s);
        Range exact=null;
        // Prefer an explicitly selected pair over an enclosing pair whose contents happen
        // to equal that selection (for example, «(أحمد)»).
        for(Range r:pairs)if(a==r.a&&b==r.b){exact=r;break;}
        if(exact==null)for(Range r:pairs)if(a==r.a+1&&b==r.b-1){exact=r;break;}
        char open=quote?'«':'(',close=quote?'»':')';
        String replacement;
        if(exact!=null){
            a=exact.a;b=exact.b;
            String inner=s.substring(a+1,b-1);
            boolean same=quote?DIRECT_OPEN.indexOf(exact.open)>=4:DIRECT_OPEN.indexOf(exact.open)<4;
            replacement=same?inner:open+inner+close;
        }else{
            boolean[] matched=new boolean[s.length()];
            for(Range r:pairs){
                matched[r.a]=matched[r.b-1]=true;
                boolean opening=a<=r.a&&r.a<b,closing=a<=r.b-1&&r.b-1<b;
                if(opening!=closing)return null;
            }
            for(int i=a;i<b;i++)if(mark(s,i)&&!matched[i])return null;
            replacement=open+s.substring(a,b)+close;
        }
        String next=s.substring(0,a)+replacement+s.substring(b);
        return next.equals(s)?null:new ReviewTextDelete.Edit(next,a,a+replacement.length());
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
