package com.artaq.subhublab;

import java.util.*;
import java.util.regex.*;

/** Candidate review, not automatic named entity recognition. */
final class NamesLabModel {
    static final String[] SAMPLE={
        "تحدثت إلى (جوناثان) أمس.","قال \"جونثان\" إنه سيعود.","أين (جوناثن)؟",
        "انتظر (جون) عند الباب.","هل وصلت «جوان»؟","عاد \"جون\" إلى المنزل.",
        "تحدثت مع (مايكل)، ثم مع «ميشيل».","قال جوناثان إنه يعرف جون.",
        "(ضحك جماعي) ثم صمت.","(صوت الباب)","قال [جوناثان] مرحباً.",
        "سافر (جوناثان) مع (مايكل).","\"John\" is here.","(Jon) will return."
    };
    private static final Pattern MARKED=Pattern.compile("\\(([^()\\n]+)\\)|\\[([^\\[\\]\\n]+)\\]|\"([^\"\\n]+)\"|«([^«»\\n]+)»|“([^“”\\n]+)”");
    private static final Pattern TAG=Pattern.compile("<[^<>\\n]+>|\\{\\\\[^{}\\n]*\\}");
    private static final Set<String> NON_NAMES=new HashSet<>(Arrays.asList("ضحك","ضحك جماعي","صوت الباب","موسيقى","تصفيق","صمت","أغنية","صراخ","هاتف يرن"));
    static final class Hit {
        final int start,end;final String name,raw;
        Hit(int a,int b,String n,String r){start=a;end=b;name=n;raw=r;}
    }
    static boolean candidate(String s){
        if(s.isEmpty()||s.length()>60||NON_NAMES.contains(s)||s.split("\\s+").length>4)return false;
        return s.matches("[\\p{L}\\p{M}]+(?:[ '\\-’][\\p{L}\\p{M}]+)*");
    }
    static List<Hit> hits(String s){
        List<Hit> out=new ArrayList<>();Matcher m=MARKED.matcher(s);
        while(m.find()){
            String n=null;for(int i=1;i<=m.groupCount();i++)if(m.group(i)!=null){n=m.group(i).trim();break;}
            if(n==null||!candidate(n))continue;
            Matcher t=TAG.matcher(s);boolean inside=false;while(t.find())if(t.start()<m.end()&&t.end()>m.start()){inside=true;break;}
            if(!inside)out.add(new Hit(m.start(),m.end(),n,m.group()));
        }
        return out;
    }
    static LinkedHashMap<String,Integer> counts(String[] cues){
        LinkedHashMap<String,Integer> out=new LinkedHashMap<>();
        for(String s:cues)for(Hit h:hits(s))out.put(h.raw,out.getOrDefault(h.raw,0)+1);
        return out;
    }
    static String name(String raw){List<Hit> h=hits(raw);return h.isEmpty()?raw.trim():h.get(0).name;}
    static String normalized(String s){
        return s.toLowerCase(Locale.ROOT).replaceAll("[\\u064b-\\u0652\\u0670\\u0640]","")
            .replaceAll("[أإآٱ]","ا").replace('ى','ي');
    }
    static boolean similar(String a,String b){
        a=normalized(a);b=normalized(b);if(a.equals(b))return true;
        int[] x=a.codePoints().toArray(),y=b.codePoints().toArray();
        if(Math.min(x.length,y.length)<3||Math.abs(x.length-y.length)>2)return false;
        int[] prev=new int[y.length+1];for(int j=0;j<=y.length;j++)prev[j]=j;
        for(int i=1;i<=x.length;i++){
            int[] row=new int[y.length+1];row[0]=i;
            for(int j=1;j<=y.length;j++)row[j]=Math.min(Math.min(prev[j]+1,row[j-1]+1),prev[j-1]+(x[i-1]==y[j-1]?0:1));
            prev=row;
        }
        return prev[y.length]<= (Math.max(x.length,y.length)>=6?2:1);
    }
    static String format(String raw,String n,int style){
        if(style==1)return "("+n+")";if(style==2)return "\""+n+"\"";if(style==3)return "«"+n+"»";if(style==4)return n;
        return raw.substring(0,1)+n+raw.substring(raw.length()-1);
    }
    static String replace(String s,Set<String> selected,String target,int style,boolean plain){
        if(!candidate(target))return s;
        List<Hit> all=hits(s);StringBuilder out=new StringBuilder();int at=0;
        // Only exact reviewed marked variants are eligible; no auto-merge of similar names.
        for(Hit h:all){out.append(s,at,h.start);out.append(selected.contains(h.raw)?format(h.raw,target,style):h.raw);at=h.end;}
        out.append(s,at,s.length());String result=out.toString();
        if(!plain||style==0||style==4)return result;
        // Plain search is deliberately limited to the exact adopted spelling, not fuzzy matches.
        Pattern word=Pattern.compile("(?<![\\p{L}\\p{M}\\p{N}_])"+Pattern.quote(target)+"(?![\\p{L}\\p{M}\\p{N}_])");
        Matcher matcher=word.matcher(result);
        // Protect every marked block and formatting tag, even non-name phrases.
        List<int[]> protectedRanges=new ArrayList<>();
        for(Pattern p:new Pattern[]{MARKED,TAG}){Matcher mm=p.matcher(result);while(mm.find())protectedRanges.add(new int[]{mm.start(),mm.end()});}
        out.setLength(0);at=0;
        while(matcher.find()){
            boolean protectedHit=false;for(int[] r:protectedRanges)if(r[0]<matcher.end()&&r[1]>matcher.start()){protectedHit=true;break;}
            if(protectedHit)continue;
            out.append(result,at,matcher.start()).append(format("("+target+")",target,style));at=matcher.end();
        }
        return out.append(result,at,result.length()).toString();
    }
}
