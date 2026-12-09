package com.artaq.subhublab;

import java.util.regex.Pattern;
import java.util.regex.Matcher;

/** Direct selection operations in UTF-16, separate from Android view state. */
final class LabDirectEdit {
    private LabDirectEdit(){}
    private static final Pattern TAG=Pattern.compile("<[^<>\n]+>|\\{\\\\[^{}\n]*\\}");
    private static final String PAIRS="()[]（）［］«»‹›“”‘’❛❜❝❞〝〞〟„‟‚‛\"'＂＇♪♫♬♩";
    private static final String SIGNS="؟?!…،,.;؛:-";
    private static boolean part(int cp){return Character.isLetterOrDigit(cp)||ArabicLetterEdit.combining(cp)||cp==0x200c||cp==0x200d;}
    private static boolean apostrophe(String s,int i){return i>0&&i+1<s.length()&&"'’".indexOf(s.charAt(i))>=0&&Character.isLetterOrDigit(s.codePointBefore(i))&&Character.isLetterOrDigit(s.codePointAt(i+1));}
    private static boolean wordAt(String s,int i){return part(s.codePointAt(i))||apostrophe(s,i);}
    static int[] token(String s,int i){
        if(s==null||i<0||i>=s.length())return null;
        if(Character.isLowSurrogate(s.charAt(i))&&i>0&&Character.isHighSurrogate(s.charAt(i-1)))i--;
        int cp=s.codePointAt(i);if(Character.isWhitespace(cp)||Character.isSpaceChar(cp))return null;
        int a=i,b=i+Character.charCount(cp);
        if(wordAt(s,i)){
            while(a>0){int p=a-Character.charCount(s.codePointBefore(a));if(!wordAt(s,p))break;a=p;}
            while(b<s.length()&&wordAt(s,b))b+=Character.charCount(s.codePointAt(b));
        }
        Matcher m=TAG.matcher(s);while(m.find())if(a<m.end()&&b>m.start())return null;
        return new int[]{a,b};
    }
    /** A tap on the initial waw explicitly adjusts selection; normal word taps keep it intact. */
    static int[] wawSelection(String text,int offset,int a,int b,int first,int last){
        if(text==null||a<0||b<=a||b>text.length()||offset!=a||text.charAt(a)!='و')return new int[]{a,b};
        int next=a+1;while(next<b&&ArabicLetterEdit.combining(text.codePointAt(next)))next+=Character.charCount(text.codePointAt(next));
        if(next==b)return new int[]{a,b};
        if(first==a&&last==b)return new int[]{next,b};
        if(first==next&&last==b)return new int[]{a,b};
        return new int[]{a,next};
    }
    static ReviewTextDelete.Edit delete(String s,int a,int b){
        if(s==null||a<0||b<=a||b>s.length())return null;
        if(a>0&&Character.isLowSurrogate(s.charAt(a))||b<s.length()&&Character.isLowSurrogate(s.charAt(b)))return null;
        if(s.codePointCount(a,b)==1&&!part(s.codePointAt(a))){
            Matcher m=TAG.matcher(s);while(m.find())if(a<m.end()&&b>m.start())return null;
            if(PAIRS.indexOf(s.codePointAt(a))>=0){
                ReviewTextDelete.Edit pair=LabSmartPair.deletePair(s,a);
                if(pair==null&&("♪♫♬♩".indexOf(s.charAt(a))>=0||TAG.matcher(s).find()))pair=ReviewTextDelete.apply(s,a,b,ReviewTextDelete.Action.MARKS);
                if(pair!=null)return pair;
            }
            return new ReviewTextDelete.Edit(s.substring(0,a)+s.substring(b),a,a);
        }
        return ReviewTextDelete.apply(s,a,b,ReviewTextDelete.Action.TEXT);
    }
    static boolean empty(String s){return s!=null&&!VideoWordEdit.hasVisibleText(s);}
    static ReviewTextDelete.Edit sign(String s,int a,int b,String sign,boolean before){
        if(s==null||a<0||b<=a||b>s.length()||sign==null||sign.length()!=1||SIGNS.indexOf(sign.charAt(0))<0)return null;
        Matcher m=TAG.matcher(s);while(m.find())if(a<m.end()&&b>m.start())return null;
        // The selected word excludes punctuation. Only change adjacent punctuation at the chosen side.
        int left=before?a:b,right=left;
        if(before){while(left>0&&SIGNS.indexOf(s.charAt(left-1))>=0)left--;}
        else{while(right<s.length()&&SIGNS.indexOf(s.charAt(right))>=0)right++;}
        String replacement=s.substring(left,right).equals(sign)?"":sign;
        String result=s.substring(0,left)+replacement+s.substring(right);
        int shift=before?replacement.length()-(right-left):0;
        return new ReviewTextDelete.Edit(result,a+shift,b+shift);
    }
}
