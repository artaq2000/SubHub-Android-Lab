package com.artaq.subhublab;

/** Pure layout policy for the video word-tools panel; no Android dependencies. */
final class WordToolLayout {
    static final int DEFAULT_ROWS=2;
    private WordToolLayout(){}
    static int rows(int value){return Math.max(1,Math.min(4,value));}
    static int rows(int value,boolean landscape){return Math.min(landscape?2:4,rows(value));}
    static int defaultRows(boolean landscape){return landscape?1:2;}
    static int occupiedRows(int configured,int count){return Math.min(rows(configured),Math.max(1,count));}
    static int rowFor(int index,int count,int configured){
        if(index<0||index>=count)throw new IllegalArgumentException("tool index");
        return (int)((long)index*occupiedRows(configured,count)/count);
    }
    // Migrate existing order; all four remaining tools must be visible.
    static java.util.ArrayList<String> visibleOrder(String saved,String[] ids){
        java.util.LinkedHashSet<String> out=new java.util.LinkedHashSet<>();
        java.util.List<String> known=java.util.Arrays.asList(ids);
        for(String entry:(saved==null?"":saved).split(",")){
            String id=entry.startsWith("-")?entry.substring(1):entry;
            if(known.contains(id))out.add(id);
        }
        out.addAll(known);return new java.util.ArrayList<>(out);
    }
    static String key(String base,boolean landscape){return base+(landscape?"_landscape":"_portrait");}
}
