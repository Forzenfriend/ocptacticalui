// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import java.util.ArrayList;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.StringDecomposer;

/** Keep both § codes and JSON component colours when fitting the inspection title. */
final class InspectTitle {
    private final ArrayList<FormattedText> runs=new ArrayList<>();
    private final StringBuilder chars=new StringBuilder();
    private Style current;
    private void flush(){
        if(!chars.isEmpty()){
            runs.add(FormattedText.of(chars.toString(),current));
            chars.setLength(0);
        }
    }
    private boolean add(int offset,Style style,int cp){
        if(!style.equals(current)){flush();current=style;}
        chars.appendCodePoint(cp=='\n'||cp=='\r'?' ':cp);
        return true;
    }
    static FormattedText styled(FormattedText name,Style base){
        InspectTitle out=new InspectTitle();
        StringDecomposer.iterateFormatted(name,base,out::add);
        out.flush();
        return FormattedText.composite(out.runs);
    }
    static FormattedText fit(FormattedText name,Style base,Font font){
        FormattedText text=styled(name,base);
        int max=(int)(665/2.15f);
        if(font.width(text)<=max)return text;
        var suffix=FormattedText.of("…",base);
        var head=font.substrByWidth(text,Math.max(0,max-font.width(suffix)));
        return FormattedText.composite(head,suffix);
    }
}
