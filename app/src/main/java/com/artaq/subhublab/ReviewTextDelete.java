package com.artaq.subhublab;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Edits the visible part of a draft selection. Offsets are Android UTF-16 offsets. */
final class ReviewTextDelete {
    enum Action { TEXT, MARKS, DIACRITICS }
    static final class Edit {
        final String text;
        final int start, end;
        Edit(String text, int start, int end) {
            this.text = text;
            this.start = start;
            this.end = end;
        }
    }

    private static final String OPENS = "([（［«‹“‘❛❝〝„‟‚‛";
    private static final String CLOSES = ")]）］»›”’❜❞〞””’’";
    private static final String SYMMETRIC = "\"'＂＇♪♫♬♩";
    private static final Pattern TAG = Pattern.compile("<[^<>\n]+>|\\{\\\\[^{}\n]*\\}");

    private static boolean wordPart(int cp) {
        return Character.isLetterOrDigit(cp) || ArabicLetterEdit.combining(cp)
                || cp == 0x200c || cp == 0x200d;
    }

    static ArabicLetterEdit.Range wordAt(String text, int offset) {
        if (offset < 0 || offset > text.length()) return null;
        int a = offset, b;
        if (a > 0 && a < text.length() && Character.isLowSurrogate(text.charAt(a))) a--;
        if (a == text.length() || !wordPart(text.codePointAt(a))) {
            if (a == 0 || !wordPart(text.codePointBefore(a))) return null;
            a -= Character.charCount(text.codePointBefore(a));
        }
        b = a;
        while (a > 0 && wordPart(text.codePointBefore(a))) a -= Character.charCount(text.codePointBefore(a));
        while (b < text.length() && wordPart(text.codePointAt(b))) b += Character.charCount(text.codePointAt(b));
        return new ArabicLetterEdit.Range(a,b);
    }

    private static boolean apostrophe(String s, int i) {
        return "'’‘".indexOf(s.charAt(i)) >= 0 && i > 0 && i+1 < s.length()
                && Character.isLetterOrDigit(s.codePointBefore(i)) && Character.isLetterOrDigit(s.codePointAt(i+1));
    }

    private static boolean pair(char open, char close) {
        int index = OPENS.indexOf(open);
        return index >= 0 && (CLOSES.charAt(index) == close || open == '〝' && close == '〟')
                || SYMMETRIC.indexOf(open) >= 0 && open == close;
    }

    private static void removeMarks(String s, int a, int b, boolean[] tags, boolean[] remove) {
        ArrayDeque<Integer> stack = new ArrayDeque<>();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (tags[i] || apostrophe(s,i)) continue;
            boolean open = OPENS.indexOf(c) >= 0 || SYMMETRIC.indexOf(c) >= 0;
            if (!open && CLOSES.indexOf(c) < 0 && c != '〟') continue;
            if (i >= a && i < b) remove[i] = true;
            if (!stack.isEmpty() && pair(s.charAt(stack.peek()), c)) {
                int left = stack.pop();
                boolean music = "♪♫♬♩".indexOf(c) >= 0;
                int innerStart = left+1, innerEnd = i;
                if (music && innerStart < i && s.charAt(innerStart) == ' ') innerStart++;
                if (music && innerEnd > left+1 && s.charAt(innerEnd-1) == ' ') innerEnd--;
                boolean touchesInside = innerStart == a && b <= i || innerEnd == b && a > left;
                if (remove[left] || remove[i] || touchesInside) {
                    remove[left] = remove[i] = true;
                    // Notes conventionally enclose a lyric with a single padding space on either side.
                    if (music) {
                        if (left+1 < i && s.charAt(left+1) == ' ') remove[left+1] = true;
                        if (i-1 > left && s.charAt(i-1) == ' ') remove[i-1] = true;
                    }
                    if (innerStart == a && innerEnd == b) { a = left; b = i+1; }
                }
            } else if (open) stack.push(i);
        }
    }

    private static void preserveCrossingPairs(String text, boolean[] tags, boolean[] remove) {
        ArrayDeque<Integer> stack = new ArrayDeque<>();
        for (int i=0; i<text.length(); i++) {
            char c=text.charAt(i);
            if (tags[i] || apostrophe(text,i)) continue;
            if (!stack.isEmpty() && pair(text.charAt(stack.peek()),c)) {
                int left=stack.pop();
                if (remove[left] != remove[i]) {
                    // The remaining part of the name/phrase keeps its balanced delimiters.
                    remove[left]=false;
                    remove[i]=false;
                    // Avoid leaving a space between an opening delimiter and the surviving word,
                    // or between that word and its closing delimiter.
                    if ("♪♫♬♩".indexOf(c)<0) {
                        int p=left+1;
                        while(p<i && remove[p])p++;
                        if(p>left+1 && p<i && text.charAt(p)==' ')remove[p]=true;
                        p=i-1;
                        while(p>left && remove[p])p--;
                        if(p<i-1 && p>left && text.charAt(p)==' ')remove[p]=true;
                    } else {
                        if(left+1<i && text.charAt(left+1)==' ')remove[left+1]=false;
                        if(i-1>left && text.charAt(i-1)==' ')remove[i-1]=false;
                    }
                }
            } else if (OPENS.indexOf(c)>=0 || SYMMETRIC.indexOf(c)>=0) stack.push(i);
        }
    }

    /** Include both delimiters when the selection covers their complete contents.
     * Resolve inner pairs first so nested delimiters expand as a unit. */
    private static int[] expandCoveredPairs(String text, int a, int b, boolean[] tags) {
        ArrayDeque<Integer> stack = new ArrayDeque<>();
        for (int i=0; i<text.length(); i++) {
            if (tags[i] || apostrophe(text,i)) continue;
            char c=text.charAt(i);
            if (!stack.isEmpty() && pair(text.charAt(stack.peek()),c)) {
                int left=stack.pop();
                int first=left+1,last=i;
                while(first<last && text.charAt(first)==' ')first++;
                while(last>first && text.charAt(last-1)==' ')last--;
                if (first<last && a<=first && b>=last && a<last && b>first) {
                    a=Math.min(a,left);b=Math.max(b,i+1);
                }
            } else if (OPENS.indexOf(c)>=0 || SYMMETRIC.indexOf(c)>=0) stack.push(i);
        }
        return new int[]{a,b};
    }

    static Edit apply(String text, int first, int last, Action action) {
        int a = Math.min(first,last), b = Math.max(first,last), len = text.length();
        if (a < 0 || b > len || a == b) return null;
        if (a > 0 && Character.isLowSurrogate(text.charAt(a)) && Character.isHighSurrogate(text.charAt(a-1))) a--;
        if (b < len && Character.isLowSurrogate(text.charAt(b)) && Character.isHighSurrogate(text.charAt(b-1))) b++;
        while (a > 0 && ArabicLetterEdit.combining(text.codePointAt(a))) a -= Character.charCount(text.codePointBefore(a));
        while (b < len && ArabicLetterEdit.combining(text.codePointAt(b))) b += Character.charCount(text.codePointAt(b));
        boolean[] tags = new boolean[len], remove = new boolean[len];
        Matcher tag = TAG.matcher(text);
        while (tag.find()) Arrays.fill(tags,tag.start(),tag.end(),true);
        if (action == Action.TEXT) {
            boolean visible = false;
            for (int i=a; i<b; i++) if (!tags[i]) { visible=true; break; }
            if (!visible) return null;
            while (a > 0 && b < len && !tags[a-1] && !tags[b] && pair(text.charAt(a-1),text.charAt(b))
                    && !apostrophe(text,a-1) && !apostrophe(text,b)) { a--; b++; }
            int[] expanded=expandCoveredPairs(text,a,b,tags);
            a=expanded[0];b=expanded[1];
            boolean whole = (a == 0 || !wordPart(text.codePointBefore(a))) && (b == len || !wordPart(text.codePointAt(b)));
            // Keep the space separating two surviving words. Never consume a line break.
            if (whole && b < len && text.charAt(b) == ' ') b++;
            else if (whole && a > 0 && text.charAt(a-1) == ' ' && (b == len || ".،,؟?!؛:…\n".indexOf(text.charAt(b)) >= 0)) a--;
            for (int i=a; i<b; i++) remove[i] = !tags[i];
            preserveCrossingPairs(text,tags,remove);
        } else if (action == Action.MARKS) {
            removeMarks(text,a,b,tags,remove);
        } else {
            for (int i=a; i<b; i++) remove[i] = !tags[i] && ArabicLetterEdit.managed(text.charAt(i));
        }
        StringBuilder out = new StringBuilder(len);
        int start = 0, end = 0;
        for (int i=0; i<len; i++) {
            if (remove[i]) continue;
            out.append(text.charAt(i));
            if (i < a) start++;
            if (i < b) end++;
        }
        if (out.length() == len) return null;
        return new Edit(out.toString(), start, action == Action.TEXT ? start : end);
    }
}
