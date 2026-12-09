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
        "سافر (جوناثان) مع (مايكل).","\"John\" is here.","(Jon) will return.",
        "اسمي \"فيجاي سالغاونكار\".","احذر يا \"فيجاي سالغاونكار\".",
        "مرحباً يا \"فيجاي\"!","أستطيع الذهاب إلى أبعد مدى. فيجاي","(فيجاي سالغاونكار) عاد."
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
    // Accept exactly one complete wrapper; never strip unmatched marks or extract a name from a sentence.
    static String targetName(String input){
        String trimmed=input==null?"":input.trim();
        Matcher m=MARKED.matcher(trimmed);
        if(m.matches()){
            for(int i=1;i<=m.groupCount();i++)if(m.group(i)!=null)return m.group(i).trim();
        }
        return trimmed;
    }
    static int plainCount(String[] cues,String input){
        String name=targetName(input);
        if(!candidate(name))return 0;
        int count=0;
        for(String cue:cues)count+=review(cue,Collections.emptySet(),name,1,true).edits.size();
        return count;
    }
    static String resultName(String raw,String input,int style){
        String name=targetName(input);
        if(!candidate(name))return "";
        if(style==0&&candidate(raw))return name;
        return format(raw,wholeName(raw,name),style);
    }
    static String normalized(String s){
        return s.toLowerCase(Locale.ROOT).replaceAll("[\\u064b-\\u0652\\u0670\\u0640]","")
            .replaceAll("[أإآٱ]","ا").replace('ى','ي');
    }
    // A shorter exact name inside a marked compound is a separate candidate, never a bare occurrence.
    static boolean compoundContains(String full,String shortName){
        if(!candidate(full)||!candidate(shortName))return false;
        String a=normalized(full),b=normalized(shortName);
        if(a.equals(b))return false;
        return Pattern.compile("(?<![\\p{L}\\p{M}\\p{N}_])"+Pattern.quote(b)+"(?![\\p{L}\\p{M}\\p{N}_])").matcher(a).find();
    }
    static boolean related(String target,String candidate){
        return similar(target,candidate)||compoundContains(candidate,target);
    }
    // Keep every component of a selected marked name. A short target may correct its
    // matching component's spelling, but must never silently remove the surname.
    static String wholeName(String raw,String target){
        String full=name(raw);
        if(raw.equals(full)||!compoundContains(full,target))return target;
        String[] parts=full.split(" ",-1),wanted=target.split(" ",-1);
        for(int i=0;i+wanted.length<=parts.length;i++){
            boolean match=true;
            for(int j=0;j<wanted.length;j++)if(!normalized(parts[i+j]).equals(normalized(wanted[j]))){match=false;break;}
            if(match){
                for(int j=0;j<wanted.length;j++)parts[i+j]=wanted[j];
                return String.join(" ",parts);
            }
        }
        // Conservative fallback: never shorten the marked name.
        return full;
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
    static final class Edit {
        final int start,end,afterStart,afterEnd;
        Edit(int s,int e,int as,int ae){start=s;end=e;afterStart=as;afterEnd=ae;}
    }
    static final class Review {
        final String text;
        final List<Edit> edits;
        Review(String t,List<Edit> e){text=t;edits=Collections.unmodifiableList(e);}
    }
    private static final class Replacement {
        final int start,end;final String text;
        Replacement(int a,int b,String t){start=a;end=b;text=t;}
    }
    static Review review(String s,Set<String> selected,String target,int style,boolean plain){
        List<Replacement> pending=new ArrayList<>();
        target=targetName(target);
        if(!candidate(target))return new Review(s,new ArrayList<>());
        // Only explicitly reviewed marked variants may change.
        for(Hit h:hits(s)){
            if(!selected.contains(h.raw))continue;
            String replacement=format(h.raw,wholeName(h.raw,target),style);
            if(!h.raw.equals(replacement))pending.add(new Replacement(h.start,h.end,replacement));
        }
        // Plain matches are exact and cannot intersect any marked block or formatting tag.
        if(plain&&style>=1&&style<=3){
            Pattern word=Pattern.compile("(?<![\\p{L}\\p{M}\\p{N}_])"+Pattern.quote(target)+"(?![\\p{L}\\p{M}\\p{N}_])");
            List<int[]> protectedRanges=new ArrayList<>();
            for(Pattern p:new Pattern[]{MARKED,TAG}){
                Matcher mm=p.matcher(s);while(mm.find())protectedRanges.add(new int[]{mm.start(),mm.end()});
            }
            Matcher matcher=word.matcher(s);
            while(matcher.find()){
                boolean blocked=false;
                for(int[] r:protectedRanges)if(r[0]<matcher.end()&&r[1]>matcher.start()){blocked=true;break;}
                if(!blocked)pending.add(new Replacement(matcher.start(),matcher.end(),format("("+target+")",target,style)));
            }
        }
        pending.sort(Comparator.comparingInt(r->r.start));
        StringBuilder out=new StringBuilder();List<Edit> edits=new ArrayList<>();int at=0;
        for(Replacement r:pending){
            if(r.start<at)continue;
            out.append(s,at,r.start);int afterStart=out.length();out.append(r.text);
            edits.add(new Edit(r.start,r.end,afterStart,out.length()));at=r.end;
        }
        return new Review(out.append(s,at,s.length()).toString(),edits);
    }
    static String replace(String s,Set<String> selected,String target,int style,boolean plain){
        return review(s,selected,target,style,plain).text;
    }
}
