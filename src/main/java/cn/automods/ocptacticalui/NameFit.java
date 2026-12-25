// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import java.util.function.ToIntFunction;

/** Font advances are measured on visible text. Preserve code points and whole words where possible. */
final class NameFit {
    record Lines(String first,String second,float scale){}
    static String clean(String raw){
        return net.minecraft.ChatFormatting.stripFormatting(raw).replace('\n',' ').replace('\r',' ').strip();
    }
    static int color(String raw,int fallback){
        int result=fallback;
        for(int i=0;i+1<raw.length() && raw.charAt(i)=='§';i+=2){
            var style=net.minecraft.ChatFormatting.getByCode(raw.charAt(i+1));
            if(style==null)continue;
            if(style.getColor()!=null)result=style.getColor()|0xff000000;
            else if(style==net.minecraft.ChatFormatting.RESET)result=fallback;
        }
        return result;
    }
    static String shorten(String text,int limit,ToIntFunction<String> width){
        if(width.applyAsInt(text)<=limit)return text;
        String suffix="…";
        if(width.applyAsInt(suffix)>limit)return "";
        int low=0,high=text.codePointCount(0,text.length());
        while(low<high){
            int middle=(low+high+1)/2;
            String cut=text.substring(0,text.offsetByCodePoints(0,middle)).stripTrailing()+suffix;
            if(width.applyAsInt(cut)<=limit)low=middle;
            else high=middle-1;
        }
        return text.substring(0,text.offsetByCodePoints(0,low)).stripTrailing()+suffix;
    }
    static Lines layout(String text,int limit,float normal,float minimum,ToIntFunction<String> width){
        int full=Math.max(1,width.applyAsInt(text));
        if(full*minimum<=limit)return new Lines(text,"",Math.min(normal,limit/(float)full));
        int lineLimit=(int)(limit/minimum);
        int best=0,last=0,score=Integer.MAX_VALUE;
        for(int i=0;i<text.length();){
            int cp=text.codePointAt(i);
            i+=Character.charCount(cp);
            String left=text.substring(0,i).stripTrailing();
            int a=width.applyAsInt(left);
            if(a>lineLimit)break;
            last=i;
            String right=text.substring(i).stripLeading();
            if(right.isEmpty())break;
            if(right.length()>lineLimit*3)continue;
            int b=width.applyAsInt(right);
            if(b>lineLimit)continue;
            int penalty=(Character.isWhitespace(cp)||cp=='-'||Character.isWhitespace(text.codePointAt(i))||
                    "“「【(".indexOf(right.codePointAt(0))>=0)?0:lineLimit;
            if("“「【(".indexOf(cp)>=0 || "”」】)".indexOf(right.codePointAt(0))>=0)penalty+=lineLimit;
            int value=Math.abs(a-b)+penalty;
            if(value<score){score=value;best=i;}
        }
        if(best==0)best=last;
        String first=text.substring(0,best).stripTrailing();
        String second=shorten(text.substring(best).stripLeading(),lineLimit,width);
        int wide=Math.max(1,Math.max(width.applyAsInt(first),width.applyAsInt(second)));
        return new Lines(first,second,Math.min(normal,limit/(float)wide));
    }
}
