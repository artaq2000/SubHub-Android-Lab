package com.artaq.subhublab;
import java.util.*;
public final class NamesLabModelTest {
    static int checks;static void check(boolean b){if(!b)throw new AssertionError("names "+(checks+1));checks++;}
    public static void main(String[] args){
        Map<String,Integer> c=NamesLabModel.counts(NamesLabModel.SAMPLE);
        check(c.get("(جوناثان)")==2);
        check(c.containsKey("\"جونثان\""));check(!c.containsKey("(ضحك جماعي)"));
        check(NamesLabModel.similar("جوناثان","جونثان"));
        check(!NamesLabModel.similar("جوناثان","مايكل"));
        Set<String> set=new HashSet<>(Arrays.asList("\"جونثان\"","(جوناثن)"));
        check(NamesLabModel.replace("قال \"جونثان\" مع (جون).",set,"جوناثان",1,false).equals("قال (جوناثان) مع (جون)."));
        check(NamesLabModel.replace("جوناثان مع (جوناثان).",set,"جوناثان",1,true).equals("(جوناثان) مع (جوناثان)."));
        check(NamesLabModel.replace("جوناثاني مع جوناثان",set,"جوناثان",1,true).equals("جوناثاني مع (جوناثان)"));
        check(NamesLabModel.replace("قال \"جونثان\".",set,"جوناثان",0,false).equals("قال \"جوناثان\"."));
        check(NamesLabModel.replace("قال (جونثان).",set,"جوناثان",1,false).equals("قال (جونثان)."));
        check(NamesLabModel.hits("<i title=\"John\">Hello</i>").isEmpty());
        Set<String> single=Collections.singleton("(جوناثن)");
        String mixed="أين (جوناثن) مع «جوان» ثم (جوناثن)؟";
        NamesLabModel.Review review=NamesLabModel.review(mixed,single,"جوناثان",1,false);
        check(review.text.equals("أين (جوناثان) مع «جوان» ثم (جوناثان)؟"));
        check(review.edits.size()==2);
        for(NamesLabModel.Edit e:review.edits){
            check(mixed.substring(e.start,e.end).equals("(جوناثن)"));
            check(review.text.substring(e.afterStart,e.afterEnd).equals("(جوناثان)"));
        }
        check(NamesLabModel.review("(جوناثان)",Collections.singleton("(جوناثان)"),"جوناثان",1,false).edits.isEmpty());
        String plain="جوناثان مع (جوناثان) ثم جوناثاني و<i title=\"جوناثان\">جوناثان</i>";
        NamesLabModel.Review p=NamesLabModel.review(plain,Collections.emptySet(),"جوناثان",1,true);
        check(p.text.equals("(جوناثان) مع (جوناثان) ثم جوناثاني و<i title=\"جوناثان\">(جوناثان)</i>"));
        check(p.edits.size()==2);
        check(NamesLabModel.review(plain,Collections.emptySet(),"جوناثان",4,true).edits.isEmpty());
        check(NamesLabModel.review(mixed,single,"",1,true).edits.isEmpty());
        for(int style=0;style<=4;style++){
            NamesLabModel.Review r=NamesLabModel.review("«جوناثن»",Collections.singleton("«جوناثن»"),"جوناثان",style,false);
            check(r.text.equals(NamesLabModel.format("«جوناثن»","جوناثان",style)));
            check(r.edits.size()==1);
        }
        for(String input:Arrays.asList("جوناثان","(جوناثان)","[جوناثان]","\"جوناثان\"","«جوناثان»","“جوناثان”","  ( جوناثان )  ")){
            check(NamesLabModel.targetName(input).equals("جوناثان"));
            check(NamesLabModel.replace("أين (جوناثن)؟",single,input,1,false).equals("أين (جوناثان)؟"));
            check(NamesLabModel.plainCount(NamesLabModel.SAMPLE,input)==1);
        }
        check(!NamesLabModel.candidate(NamesLabModel.targetName("(جوناثان")));
        check(!NamesLabModel.candidate(NamesLabModel.targetName("(جوناثان) مع (جون)")));
        check(!NamesLabModel.candidate(NamesLabModel.targetName("\"جوناثان»")));
        check(!NamesLabModel.candidate(NamesLabModel.targetName("(ضحك جماعي)")));
        check(NamesLabModel.plainCount(new String[]{plain},"(جوناثان)")==2);
        check(NamesLabModel.resultName("جوناثان","(جوناثان)",0).equals("جوناثان"));
        check(NamesLabModel.resultName("جوناثان","(جوناثان)",1).equals("(جوناثان)"));
        check(NamesLabModel.resultName("«جوناثن»","(جوناثان)",0).equals("«جوناثان»"));
        check(NamesLabModel.review("جوناثان و(جوناثن)",single,"(جوناثان)",1,false).text.equals("جوناثان و(جوناثان)"));
        // Production screenshot regression: a marked full name must never become nested or shortened.
        String compound="اسمي \"فيجاي سالغاونكار\".";
        String full="\"فيجاي سالغاونكار\"";
        check(NamesLabModel.related("فيجاي","فيجاي سالغاونكار"));
        check(!NamesLabModel.related("فيجاي","فيجاين سالغاونكار"));
        check(NamesLabModel.plainCount(new String[]{compound,"أهلاً فيجاي!"},"فيجاي")==1);
        check(NamesLabModel.replace(compound,Collections.emptySet(),"فيجاي",1,true).equals(compound));
        check(NamesLabModel.replace(compound,Collections.singleton(full),"فيجاي",1,false).equals("اسمي (فيجاي سالغاونكار)."));
        check(NamesLabModel.resultName(full,"فيجاي",1).equals("(فيجاي سالغاونكار)"));
        check(NamesLabModel.replace(compound,Collections.singleton(full),"فيجاي",4,false).equals("اسمي فيجاي سالغاونكار."));
        check(NamesLabModel.replace("قال \"احمد علي\".",Collections.singleton("\"احمد علي\""),"أحمد",1,false).equals("قال (أحمد علي)."));
        check(NamesLabModel.replace(compound,Collections.singleton(full),"فيجاي سالغونكار",1,false).equals("اسمي (فيجاي سالغونكار)."));
        check(NamesLabModel.replace("أهلاً فيجاي!",Collections.emptySet(),"فيجاي",1,true).equals("أهلاً (فيجاي)!"));
        check(NamesLabModel.counts(NamesLabModel.SAMPLE).get(full)==2);
        System.out.println("PASS names review: "+checks);
    }
}
