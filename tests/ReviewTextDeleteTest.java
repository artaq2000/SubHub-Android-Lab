package com.artaq.subhublab;

import static com.artaq.subhublab.ReviewTextDelete.Action.*;

public final class ReviewTextDeleteTest {
    private static int count;
    private static void check(boolean ok,String label) {
        if(!ok)throw new AssertionError(label);
        count++;
    }
    private static void edit(String before,String selection,ReviewTextDelete.Action action,String after,String selectedAfter){
        int a=before.indexOf(selection);
        ReviewTextDelete.Edit result=ReviewTextDelete.apply(before,a,a+selection.length(),action);
        if(before.equals(after)){check(result==null,before);return;}
        check(result!=null&&after.equals(result.text), before+" => "+(result==null?"null":result.text));
        check(selectedAfter.equals(result.text.substring(result.start,result.end)),"selection in "+after);
    }
    public static void main(String[] args){
        edit("مع (أحمد)!","أحمد",TEXT,"مع!","");
        edit("مع (أحمد علي)!","أحمد",TEXT,"مع (علي)!","");
        edit("«(أحمد)» عاد","أحمد",TEXT,"عاد","");
        edit("مع (أحمد)!","أحمد",MARKS,"مع أحمد!","أحمد");
        edit("«(أحمد)» عاد","أحمد",MARKS,"أحمد عاد","أحمد");
        edit("(أحمد علي)","أحمد",MARKS,"أحمد علي","أحمد");
        edit("♪ أحمد ♪","أحمد",MARKS,"أحمد","أحمد");
        edit("أحمد(علي)","أحمد",MARKS,"أحمد(علي)","");
        edit("(علي)أحمد","أحمد",MARKS,"(علي)أحمد","");
        edit("Don't (John)!","Don't",MARKS,"Don't (John)!","");
        edit("<i title=\"(X)\">(John)</i>","John",MARKS,"<i title=\"(X)\">John</i>","John");
        edit("<i> نص","<i>",TEXT,"<i> نص","");
        edit("أ<i>حم</i>د","أ<i>حم</i>د",TEXT,"<i></i>","");
        edit("(أَحْمَد)","أَحْمَد",DIACRITICS,"(أحمد)","أحمد");
        edit("هٰذا","ه",DIACRITICS,"هذا","ه");
        edit("هُنا بَعيداً","ُ",DIACRITICS,"هنا بَعيداً","ه");
        edit("Hello\nWorld","Hello",TEXT,"\nWorld","");
        check(ReviewTextDelete.apply("😀!",1,2,TEXT).text.equals("!"),"surrogate pair");
        check(ReviewTextDelete.apply("أحمد",3,3,TEXT)==null,"empty selection");
        check(ReviewTextDelete.apply("Hello",5,0,TEXT).text.isEmpty(),"reversed selection");
        String words="هُنا John";ArabicLetterEdit.Range r=ReviewTextDelete.wordAt(words,6);
        check(r!=null&&"John".equals(words.substring(r.start,r.end)),"English word tap");
        r=ReviewTextDelete.wordAt(words,1);check(r!=null&&"هُنا".equals(words.substring(r.start,r.end)),"Arabic word tap");
        edit("لا، أبداً!","أبداً!",TEXT,"لا،","");
        edit("مع (أحمد علي)!","(أحمد",TEXT,"مع (علي)!","");
        edit("مع (أحمد علي)!","علي)",TEXT,"مع (أحمد)!","");
        edit("قال \"فيجاي سالغاونكار\".","\"فيجاي",TEXT,"قال \"سالغاونكار\".","");
        edit("مع (أحمد)!","(أحمد)!",TEXT,"مع","");
        edit("أَحْمَد! عاد","أَحْمَد!",DIACRITICS,"أحمد! عاد","أحمد!");
        edit("مع (أحمد)!","(أحمد)!",MARKS,"مع أحمد!","أحمد!");
        edit("مع (أحمد علي)!","(أحمد علي",TEXT,"مع!","");
        edit("مع (أحمد علي)!","أحمد علي)",TEXT,"مع!","");
        edit("قال «أحمد علي» اليوم","«أحمد علي",TEXT,"قال اليوم","");
        edit("أول (أحمد علي) آخر","أول (أحمد",TEXT,"(علي) آخر","");
        edit("أول (أحمد علي) آخر","علي) آخر",TEXT,"أول (أحمد)","");
        edit("هذا كلام غير مفيد الآن","كلام غير مفيد",TEXT,"هذا الآن","");
        edit("<i>أحمد علي</i> عاد","أحمد علي",TEXT,"<i></i> عاد","");
        edit("أَحْمَد عَلِيّ عاد","أَحْمَد عَلِيّ",DIACRITICS,"أحمد علي عاد","أحمد علي");
        edit("♪ أحمد ♪","أحمد",TEXT,"","");
        edit("مع (أحمد )!","أحمد",TEXT,"مع!","");
        edit("أول « (أحمد) » آخر","أحمد",TEXT,"أول آخر","");
        edit("♪ أحمد علي ♪","♪ أحمد",TEXT,"♪ علي ♪","");
        edit("♪ أحمد علي ♪","علي ♪",TEXT,"♪ أحمد ♪","");
        System.out.println("ReviewTextDelete: "+count+" checks passed");
    }
}
