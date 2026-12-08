package com.artaq.subhublab;

/** Standalone sample text operations. No production dependencies. */
final class UnifiedLabText {
    private UnifiedLabText() {}
    static boolean part(int cp) {
        return Character.isLetterOrDigit(cp) || ArabicLetterEdit.combining(cp)
                || cp == 0x0640 || cp == 0x200c || cp == 0x200d;
    }
    static ArabicLetterEdit.Range wordAt(String text, int offset) {
        int p=Math.max(0,Math.min(offset,text.length()));
        if(p>0&&p<text.length()&&Character.isLowSurrogate(text.charAt(p))&&Character.isHighSurrogate(text.charAt(p-1)))p--;
        if(p==text.length()||!part(text.codePointAt(p))){
            if(p==0||!part(text.codePointBefore(p)))return null;
            p-=Character.charCount(text.codePointBefore(p));
        }
        int a=p,b=p;
        while(a>0&&part(text.codePointBefore(a)))a-=Character.charCount(text.codePointBefore(a));
        while(b<text.length()&&part(text.codePointAt(b)))b+=Character.charCount(text.codePointAt(b));
        return new ArabicLetterEdit.Range(a,b);
    }
    static String wrap(String value,String open,String close){
        if(value.startsWith(open)&&value.endsWith(close)&&value.length()>=open.length()+close.length())
            return value.substring(open.length(),value.length()-close.length());
        return open+value+close;
    }
    static String music(String value){
        return value.startsWith("♪ ")&&value.endsWith(" ♪")&&value.length()>=4
            ?value.substring(2,value.length()-2):"♪ "+value+" ♪";
    }
    static String clear(String value){
        return value.replace("♪","").replace("(","").replace(")","").replace("\"","").replace("«","").replace("»","").trim();
    }
}
