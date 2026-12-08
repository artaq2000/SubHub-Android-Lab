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
    static int[] safeRange(String s,int a,int b){
        if(a<0||b<a||b>s.length())return null;
        if(a>0&&a<s.length()&&Character.isLowSurrogate(s.charAt(a))&&Character.isHighSurrogate(s.charAt(a-1)))a--;
        if(b>0&&b<s.length()&&Character.isLowSurrogate(s.charAt(b))&&Character.isHighSurrogate(s.charAt(b-1)))b++;
        while(a>0&&a<s.length()&&ArabicLetterEdit.combining(s.codePointAt(a)))a-=Character.charCount(s.codePointBefore(a));
        while(b<s.length()&&ArabicLetterEdit.combining(s.codePointAt(b)))b+=Character.charCount(s.codePointAt(b));
        return new int[]{a,b};
    }
    private static boolean[] tags(String s){
        boolean[] mask=new boolean[s.length()];
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("<[^<>\\n]+>|\\{\\\\[^{}\\n]*\\}").matcher(s);
        while(m.find())java.util.Arrays.fill(mask,m.start(),m.end(),true);
        return mask;
    }
    private static boolean apostrophe(String s,int i){
        char c=s.charAt(i);
        return "'’‘".indexOf(c)>=0&&i>0&&i+1<s.length()&&Character.isLetterOrDigit(s.codePointBefore(i))&&Character.isLetterOrDigit(s.codePointAt(i+1));
    }
    private static final String OPENS="([（［«‹“‘❛❝〝";
    private static final String CLOSES=")]）］»›”’❜❞〞";
    private static final String SYMMETRIC="\"'＂＇♪♫♬♩";
    private static boolean mark(char c){return OPENS.indexOf(c)>=0||CLOSES.indexOf(c)>=0||SYMMETRIC.indexOf(c)>=0||"„‟‚‛〟".indexOf(c)>=0;}
    private static boolean pair(char a,char b){
        int i=OPENS.indexOf(a);return i>=0?CLOSES.charAt(i)==b||(a=='〝'&&b=='〟'):
            SYMMETRIC.indexOf(a)>=0&&a==b||(a=='„'||a=='‟')&&b=='”'||(a=='‚'||a=='‛')&&b=='’';
    }
    static String clearRange(String s,int a,int b){
        int[] r=safeRange(s,a,b);if(r==null||r[0]==r[1])return s;a=r[0];b=r[1];
        boolean[] protectedTag=tags(s),remove=new boolean[s.length()];
        // Extend to immediately adjacent marks for a word selected without its wrappers.
        while(a>0&&!protectedTag[a-1]&&mark(s.charAt(a-1))&&!apostrophe(s,a-1))a--;
        while(b<s.length()&&!protectedTag[b]&&mark(s.charAt(b))&&!apostrophe(s,b))b++;
        java.util.ArrayList<Integer> stack=new java.util.ArrayList<>();
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);if(protectedTag[i]||!mark(c)||apostrophe(s,i))continue;
            if(i>=a&&i<b)remove[i]=true;
            if(!stack.isEmpty()&&pair(s.charAt(stack.get(stack.size()-1)),c)){
                int j=stack.remove(stack.size()-1);
                if(remove[j]||remove[i])remove[j]=remove[i]=true;
            }else if(OPENS.indexOf(c)>=0||SYMMETRIC.indexOf(c)>=0||"„‟‚‛".indexOf(c)>=0)stack.add(i);
        }
        StringBuilder out=new StringBuilder();
        for(int i=0;i<s.length();i++)if(!remove[i])out.append(s.charAt(i));
        if(out.length()==s.length())return s;
        // Only trim/collapse spaces on lines changed by removing marks; never touch tags.
        String raw=out.toString();String[] old=s.split("\\n",-1),lines=raw.split("\\n",-1);
        for(int k=0;k<lines.length;k++)if(!old[k].equals(lines[k])&&!lines[k].contains("<")&&!lines[k].contains("{"))
            lines[k]=lines[k].replaceAll("[ \\t]{2,}"," ").replaceAll("^[ \\t]+|[ \\t]+$","");
        return String.join("\n",lines);
    }
    static String clearDiacritics(String s,int a,int b){
        int[] r=safeRange(s,a,b);if(r==null||r[0]==r[1])return s;
        boolean[] protectedTag=tags(s);StringBuilder out=new StringBuilder();
        for(int i=0;i<s.length();){int cp=s.codePointAt(i);if(i<r[0]||i>=r[1]||protectedTag[i]||!ArabicLetterEdit.managed(cp))out.appendCodePoint(cp);i+=Character.charCount(cp);}
        return out.toString();
    }
    static int[] deletionRange(String text,int a,int b){
        int[] r=safeRange(text,a,b);if(r==null||r[0]==r[1])return r;
        a=r[0];b=r[1];
        // Delete empty paired wrappers only when both directly surround the selected text.
        while(a>0&&b<text.length()&&pair(text.charAt(a-1),text.charAt(b))
                &&!apostrophe(text,a-1)&&!apostrophe(text,b)){a--;b++;}
        boolean whole=(a==0||!part(text.codePointBefore(a)))&&(b==text.length()||!part(text.codePointAt(b)));
        if(whole&&b<text.length()&&text.charAt(b)==' ')b++;
        else if(whole&&a>0&&text.charAt(a-1)==' '&&(b==text.length()||".،,؟?!؛:…".indexOf(text.charAt(b))>=0))a--;
        return new int[]{a,b};
    }
    static String clear(String value){return clearRange(value,0,value.length());}
}
