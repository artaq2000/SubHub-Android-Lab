package com.artaq.subhublab;

public final class VideoWordEditTest {
    private static int checks;
    private static void check(boolean condition){if(!condition)throw new AssertionError("case "+checks);checks++;}
    public static void main(String[] args){
        String name="(أحمد)";
        check(VideoWordEdit.letters(name,0,name.length()).size()==4);
        check(VideoWordEdit.changeLetter(name,0,name.length(),1,0).equals("(أحَمد)"));
        check(VideoWordEdit.changeLetter("شُكراً",0,6,3,-1).equals("شُكرا"));
        String tagged="<i title=\"ع\">أحمد</i>";
        check(VideoWordEdit.letters(tagged,0,tagged.length()).size()==4);
        check(VideoWordEdit.changeLetter(tagged,0,tagged.length(),0,1).equals("<i title=\"ع\">أُحمد</i>"));
        check(VideoWordEdit.insertSign("<i>أحمد</i>",0,11,"!",false).equals("<i>أحمد!</i>"));
        check(VideoWordEdit.insertSign("<i>أحمد</i>",0,11,"-",true).equals("<i>-أحمد</i>"));
        check(VideoWordEdit.insertSign(tagged,0,2,"!",false).equals(tagged));
        check(VideoWordEdit.insertSign("أحمد عاد",0,4,"،",false).equals("أحمد، عاد"));
        check(VideoWordEdit.insertSign("أحمد عاد",0,4,"( )",true).equals("أحمد عاد"));
        check(!VideoWordEdit.hasVisibleText("<i></i> \u200f"));
        check(VideoWordEdit.hasVisibleText("<i>أحمد</i>"));
        check(VideoWordEdit.insertSign("😀",1,2,"!",false).equals("😀"));
        check(VideoWordEdit.insertSign("<i></i>",0,7,"!",false).equals("<i></i>"));
        String marked="مُحَ";
        check(VideoWordEdit.toggleLetter(marked,0,marked.length(),1,0).equals("مُح"));
        check(VideoWordEdit.toggleLetter(marked,0,marked.length(),1,2).equals("مُحِ"));
        String shadda="حًّ";
        check(VideoWordEdit.toggleLetter(shadda,0,shadda.length(),0,0).equals("حَّ"));
        check(VideoWordEdit.toggleLetter(shadda,0,shadda.length(),0,4).equals("حً"));
        check(VideoWordEdit.toggleLetter(shadda,0,shadda.length(),0,3).equals("حْ"));
        check(VideoWordEdit.toggleLetter(shadda,0,shadda.length(),0,-1).equals("ح"));
        System.out.println("VideoWordEdit: "+checks+" checks passed");
    }
}
