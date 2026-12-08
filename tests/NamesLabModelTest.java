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
        System.out.println("PASS names review: "+checks);
    }
}
